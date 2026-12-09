package br.malhaviva.tracking.live

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class Direction { SANTA_CRUZ_TO_CENTRAL, CENTRAL_TO_SANTA_CRUZ }

data class LineKey(
    val corridor: String,
    val direction: Direction,
)

/** Mudanca publicada no SharedFlow: o trem novo ou atualizado de um corredor+sentido. */
data class TrainChange(
    val key: LineKey,
    val train: TrainState,
)

private const val CHANGE_BUFFER = 256
private const val SNAPSHOT_TTL_MS = 1_000L

/**
 * Estado em memoria dos trens. As chaves de passageiro (ids efemeros) ficam so aqui dentro
 * e nunca saem em TrainState. Sem persistencia: reinicio zera tudo.
 *
 * [snapshot] reaproveita o ultimo agrupamento por [snapshotTtlMs] (1 s): polling nao roda o clustering sob o
 * lock global a cada requisicao. Toda atualizacao recalcula e renova o instante, entao dado novo nunca fica escondido.
 */
class LiveHub(
    private val clock: () -> Long = System::currentTimeMillis,
    private val clusterer: TrainClusterer = TrainClusterer(),
    private val snapshotTtlMs: Long = SNAPSHOT_TTL_MS,
    private val events: TrainEventSink = TrainEventSink.None,
    private val stations: () -> List<StationRef> = { emptyList() },
) {
    /** Eventos calculados dentro do lock; gravados fora dele para o JDBC nao segurar o tempo real. */
    private val pending = ArrayList<TrainEvent>()

    private val positions = HashMap<LineKey, MutableMap<String, PassengerPosition>>()
    private val trains = HashMap<LineKey, List<TrainState>>()
    private val computedAt = HashMap<LineKey, Long>()
    private val flow =
        MutableSharedFlow<TrainChange>(
            extraBufferCapacity = CHANGE_BUFFER,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    val changes: SharedFlow<TrainChange> = flow.asSharedFlow()

    fun update(
        key: LineKey,
        ephemeralId: String,
        position: PassengerPosition,
    ) {
        val changed =
            synchronized(this) {
                // 1 token = 1 trem por vez: o id efemero sai de qualquer outro corredor/sentido antes de entrar neste
                val moved = positions.keys.filter { it != key && positions[it]?.remove(ephemeralId) != null }
                positions.getOrPut(key) { HashMap() }[ephemeralId] = position
                (moved + key).flatMap { k ->
                    val before = trains[k].orEmpty()
                    recompute(k).filter { it !in before }.map { TrainChange(k, it) }
                }
            }
        changed.forEach { flow.tryEmit(it) }
        flushEvents()
    }

    fun snapshot(key: LineKey): List<TrainState> {
        val result =
            synchronized(this) {
                val last = computedAt[key]
                if (last != null && clock() - last < snapshotTtlMs) trains[key].orEmpty() else recompute(key)
            }
        flushEvents()
        return result
    }

    private fun flushEvents() {
        val out = synchronized(this) { pending.toList().also { pending.clear() } }
        if (out.isNotEmpty()) events.record(out)
    }

    /** Ultima posicao fresca de cada id efemero (uma por viagem), sem os ids. Para a lotacao de estacao. */
    fun freshPositions(key: LineKey): List<PassengerPosition> =
        synchronized(this) {
            val now = clock()
            positions[key].orEmpty().values.filter { now - it.tsMs <= CrowdingPolicy.WINDOW_MS }
        }

    /** Remove posicoes velhas, reagrupa e guarda o resultado. Chamar dentro do lock. */
    private fun recompute(key: LineKey): List<TrainState> {
        val now = clock()
        val current = positions[key].orEmpty().filterValues { now - it.tsMs <= ClusterPolicy.MAX_AGE_MS }
        positions[key] = current.toMutableMap()
        val before = trains[key].orEmpty()
        val result = clusterer.cluster(current.values, now, before, key.direction)
        pending += diffTrainEvents(key, before, result, now, computedAt[key] ?: now, stations())
        trains[key] = result
        computedAt[key] = now
        return result
    }
}
