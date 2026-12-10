package br.malhaviva.feature.trains

import br.malhaviva.core.designsystem.TrainStatus
import kotlin.math.abs

/** Estado da conexao ao vivo. Reconnecting inclui as tentativas com polling de reserva. */
enum class Link { Idle, Connecting, Live, Reconnecting }

/** Check-in anonimo ativo: o id aleatorio so existe aqui (memoria) e no servidor por 10 min. */
data class StationCheckIn(
    val stationId: String,
    val direction: Direction,
    val id: String,
    val expiresAtMs: Long,
)

data class TrainsState(
    val direction: Direction = Direction.CentralToSantaCruz,
    val line: LineNetwork? = null,
    val networkError: Boolean = false,
    val trains: Map<String, TrackedTrain> = emptyMap(),
    val link: Link = Link.Idle,
    val nowMs: Long = 0L,
    val reconnectAttempt: Int = 0,
    val lastUpdateMs: Long? = null,
    /** Lotacao por estacao; estacao ausente ou nula = "sem dados" (k-anonimato no servidor). */
    val crowding: Map<String, CrowdingLevel?> = emptyMap(),
    val checkIn: StationCheckIn? = null,
    /** Demais ramais (so malha), ao fundo do mapa; vazio enquanto nao chegam ou se o servidor nao os tiver. */
    val branches: List<BranchLine> = emptyList(),
    /** Ramal em foco (S-053). So o [RamalPalettes.TRACKED_CORRIDOR] tem rastreio; trocar nao reinicia a sessao. */
    val selectedCorridor: String = RamalPalettes.TRACKED_CORRIDOR,
)

sealed interface TrainsIntent {
    data class DirectionSelected(
        val direction: Direction,
    ) : TrainsIntent

    data class NetworkLoaded(
        val line: LineNetwork,
    ) : TrainsIntent

    data object NetworkFailed : TrainsIntent

    /** Troca de ramal; ignorada sem o tracado do ramal (ainda carregando ou erro de rede). */
    data class RamalSelected(
        val corridor: String,
    ) : TrainsIntent

    data class BranchesLoaded(
        val branches: List<BranchLine>,
    ) : TrainsIntent

    /** Tela fora de vista (ou app em segundo plano): sem conexao nem tick. */
    data object Paused : TrainsIntent

    data object Connecting : TrainsIntent

    data object StreamOpened : TrainsIntent

    data class TrainReceived(
        val train: LiveTrain,
        val atMs: Long,
    ) : TrainsIntent

    data class SnapshotReceived(
        val trains: List<LiveTrain>,
        val atMs: Long,
    ) : TrainsIntent

    data class StreamLost(
        val attempt: Int,
    ) : TrainsIntent

    /** Lista inteira de lotacao; vazia quando a busca falha (some o nivel antigo em vez de ficar velho). */
    data class CrowdingLoaded(
        val crowding: Map<String, CrowdingLevel?>,
    ) : TrainsIntent

    /** Check-in novo ou, com null, cancelado. */
    data class CheckInChanged(
        val checkIn: StationCheckIn?,
    ) : TrainsIntent

    data class Tick(
        val nowMs: Long,
    ) : TrainsIntent
}

/** Reducer puro. A posicao exibida nao entra no estado: sai de [projectTrain] a partir de [TrainsState.nowMs]. */
fun reduceTrains(
    state: TrainsState,
    intent: TrainsIntent,
): TrainsState =
    when (intent) {
        is TrainsIntent.DirectionSelected -> selectDirection(state, intent.direction)
        is TrainsIntent.RamalSelected -> selectRamal(state, intent.corridor)
        is TrainsIntent.NetworkLoaded, TrainsIntent.NetworkFailed, is TrainsIntent.BranchesLoaded ->
            reduceNetwork(state, intent)
        TrainsIntent.Paused -> state.copy(link = Link.Idle)
        TrainsIntent.Connecting ->
            state.copy(link = if (state.reconnectAttempt > 0) Link.Reconnecting else Link.Connecting)
        TrainsIntent.StreamOpened -> state.copy(link = Link.Live)
        is TrainsIntent.TrainReceived -> receive(state, intent.train, intent.atMs)
        is TrainsIntent.SnapshotReceived ->
            state.copy(
                trains = intent.trains.associate { it.id to TrackedTrain(it, intent.atMs) },
                nowMs = maxOf(state.nowMs, intent.atMs),
                lastUpdateMs = intent.atMs,
            )
        is TrainsIntent.CrowdingLoaded -> state.copy(crowding = intent.crowding)
        is TrainsIntent.CheckInChanged -> state.copy(checkIn = intent.checkIn)
        is TrainsIntent.StreamLost -> state.copy(link = Link.Reconnecting, reconnectAttempt = intent.attempt)
        is TrainsIntent.Tick ->
            state.copy(
                nowMs = intent.nowMs,
                checkIn = state.checkIn?.takeIf { intent.nowMs < it.expiresAtMs },
                trains = state.trains.filterValues { intent.nowMs - it.receivedAtMs <= TrainsPolicy.DROP_MS },
            )
    }

/** Malha: linha rastreada (ou falha ao buscar) e demais ramais, que nunca mexem na linha nem no erro. */
private fun reduceNetwork(
    state: TrainsState,
    intent: TrainsIntent,
): TrainsState =
    when (intent) {
        is TrainsIntent.NetworkLoaded -> state.copy(line = intent.line, networkError = false)
        TrainsIntent.NetworkFailed -> state.copy(networkError = true)
        is TrainsIntent.BranchesLoaded -> state.copy(branches = intent.branches)
        else -> state
    }

/**
 * Troca o ramal em foco sem mexer no rastreio: trens, ligacao e check-in seguem como estao (o trem mantem o ultimo
 * estado conhecido ate chegar sinal novo); so a tela troca de tracado, estacoes e camera.
 */
private fun selectRamal(
    state: TrainsState,
    corridor: String,
): TrainsState =
    if (corridor == state.selectedCorridor ||
        !state.hasGeometry(corridor)
    ) {
        state
    } else {
        state.copy(selectedCorridor = corridor)
    }

private fun selectDirection(
    state: TrainsState,
    direction: Direction,
): TrainsState =
    if (direction == state.direction) {
        state
    } else {
        state.copy(
            direction = direction,
            trains = emptyMap(),
            crowding = emptyMap(),
            checkIn = null,
            lastUpdateMs = null,
            reconnectAttempt = 0,
            link = if (state.link == Link.Idle) Link.Idle else Link.Connecting,
        )
    }

private fun receive(
    state: TrainsState,
    train: LiveTrain,
    atMs: Long,
): TrainsState {
    val known = state.trains[train.id]
    // Evento atrasado nao desfaz um mais novo.
    if (known != null && known.train.updatedAtMs > train.updatedAtMs) return state
    // O servidor nao avisa quando um trem troca de id: sem isto o antigo ficaria desenhado ate DROP_MS.
    val others = state.trains.filterValues { !it.train.isReplacedBy(train) }
    return state.copy(
        trains = others + (train.id to TrackedTrain(train, atMs)),
        nowMs = maxOf(state.nowMs, atMs),
        lastUpdateMs = atMs,
        reconnectAttempt = 0,
    )
}

private fun LiveTrain.isReplacedBy(newer: LiveTrain): Boolean =
    id != newer.id &&
        newer.updatedAtMs - updatedAtMs > TrainsPolicy.REPLACED_AFTER_MS &&
        abs(newer.alongM - alongM) <= TrainsPolicy.REPLACED_RADIUS_M

/** Saude da linha para o cabecalho. */
enum class LineHealth(
    val status: TrainStatus,
) {
    Connecting(TrainStatus.NoSignal),
    Live(TrainStatus.OnTime),
    Estimated(TrainStatus.LowConfidence),
    NoSignal(TrainStatus.NoSignal),
}

fun lineHealth(
    state: TrainsState,
    views: List<TrainView>,
): LineHealth =
    when {
        views.any { it.freshness == Freshness.Live } -> LineHealth.Live
        views.any { it.freshness == Freshness.Estimated } -> LineHealth.Estimated
        views.isNotEmpty() || state.link == Link.Reconnecting -> LineHealth.NoSignal
        state.link == Link.Live -> LineHealth.Live
        else -> LineHealth.Connecting
    }

/** Trens projetados em [TrainsState.nowMs], na ordem de viagem. Vazio enquanto a malha nao chegou. */
fun TrainsState.views(): List<TrainView> {
    val network = line ?: return emptyList()
    return trains.values
        .map { projectTrain(it, network, direction, nowMs) }
        .sortedBy { direction.sign * it.alongM }
}
