package br.malhaviva.tracking.live

import org.slf4j.LoggerFactory
import java.sql.PreparedStatement
import java.sql.Timestamp
import java.util.UUID
import javax.sql.DataSource

/** Tipos gravados em `train_events` (V2__telemetry.sql). */
enum class TrainEventType { STATION_ARRIVAL, STATION_DEPARTURE, PAUSE_START, PAUSE_END }

data class TrainEvent(
    val key: LineKey,
    val trainId: String,
    val type: TrainEventType,
    val stationId: String?,
    val atMs: Long,
    val confidence: ConfidenceBand,
)

/** Destino dos eventos de trem. A gravacao nunca pode derrubar o tempo real: falha so e registrada. */
fun interface TrainEventSink {
    fun record(events: List<TrainEvent>)

    companion object {
        val None = TrainEventSink { }
    }
}

/**
 * Eventos entre duas fotos do mesmo corredor+sentido, por id de trem: parada fora de estacao (inicio e fim),
 * chegada e saida de estacao e passagem por estacao sem parar (ver [passEvents]). Trem que some nao gera evento
 * (nao se sabe o que houve). [prevMs] e o instante da foto anterior, usado para interpolar a passagem.
 */
@Suppress("LongParameterList")
internal fun diffTrainEvents(
    key: LineKey,
    before: List<TrainState>,
    after: List<TrainState>,
    nowMs: Long,
    prevMs: Long = nowMs,
    stations: List<StationRef> = emptyList(),
): List<TrainEvent> {
    val old = before.associateBy { it.id }
    return after.flatMap { t ->
        val prev = old[t.id]
        if (prev == null) {
            emptyList()
        } else {
            transition(
                prev.situation,
                t.situation,
            ).map { TrainEvent(key, t.id, it, t.stationId, nowMs, t.confidence) } +
                passEvents(key, prev, t, prevMs, nowMs, stations)
        }
    }
}

/** A saida de passagem fica 1 ms depois da chegada para a ordem ARRIVAL -> DEPARTURE sobreviver a empate de relogio. */
private const val PASS_GAP_MS = 1L

/**
 * Trem em movimento que cruza o along de uma estacao entre duas fotos: STATION_ARRIVAL e STATION_DEPARTURE dessa
 * estacao no instante interpolado (parada ~0 s, o calibrador descarta como parada e usa como par de viagem).
 * Nao repete a estacao que a transicao de situacao ja cobre (at_station real) e ignora trem estimado (posicao
 * extrapolada, nao observada).
 */
@Suppress("LongParameterList")
private fun passEvents(
    key: LineKey,
    prev: TrainState,
    t: TrainState,
    prevMs: Long,
    nowMs: Long,
    stations: List<StationRef>,
): List<TrainEvent> {
    if (Situation.ESTIMATED in setOf(prev.situation, t.situation) || t.alongM == prev.alongM) return emptyList()
    val sign = key.direction.sign()
    val inStation = setOf(Situation.AT_STATION, Situation.AT_TERMINAL)
    val covered =
        setOfNotNull(
            prev.stationId.takeIf { prev.situation in inStation },
            t.stationId.takeIf { t.situation in inStation },
        )
    // o terminal do sentido nao tem saida: so chegada (igual ao caminho normal de transition())
    val terminalId = stations.maxByOrNull { sign * it.alongM }?.id
    return stations
        .filter { it.id !in covered && sign * (it.alongM - prev.alongM) > 0 && sign * (it.alongM - t.alongM) <= 0 }
        .sortedBy { sign * it.alongM }
        .flatMap { st ->
            val at = prevMs + ((nowMs - prevMs) * ((st.alongM - prev.alongM) / (t.alongM - prev.alongM))).toLong()
            val arrival = TrainEvent(key, t.id, TrainEventType.STATION_ARRIVAL, st.id, at, t.confidence)
            if (st.id == terminalId) {
                listOf(arrival)
            } else {
                val departure =
                    TrainEvent(key, t.id, TrainEventType.STATION_DEPARTURE, st.id, at + PASS_GAP_MS, t.confidence)
                listOf(arrival, departure)
            }
        }
}

private fun transition(
    from: Situation,
    to: Situation,
): List<TrainEventType> =
    if (from == to) {
        emptyList()
    } else {
        // ESTIMATED e AT_TERMINAL nao geram PAUSE_* nem saida; chegar ao terminal e uma STATION_ARRIVAL
        val quiet = setOf(Situation.ESTIMATED, Situation.AT_TERMINAL)
        buildList {
            if (from == Situation.STOPPED_BETWEEN_STATIONS && to !in quiet) add(TrainEventType.PAUSE_END)
            if (from == Situation.AT_STATION && to !in quiet) add(TrainEventType.STATION_DEPARTURE)
            if (to == Situation.STOPPED_BETWEEN_STATIONS) add(TrainEventType.PAUSE_START)
            if (to == Situation.AT_STATION || to == Situation.AT_TERMINAL && from != Situation.AT_STATION) {
                add(TrainEventType.STATION_ARRIVAL)
            }
        }
    }

private val log = LoggerFactory.getLogger("TrainEvents")
private const val CONF_LOW = 0.33
private const val CONF_MEDIUM = 0.66
private const val CONF_HIGH = 1.0

private const val INSERT_SQL =
    """INSERT INTO train_events
       (event_id, train_id, corridor_id, direction, event_type, station_id, occurred_at, consensus_devices, confidence)
       VALUES (?, ?, ?, ?, ?, ?, ?, 0, ?)"""

/** Grava em `train_events`. `consensus_devices` fica 0: o numero de contribuintes nao sai do servidor (RIPD R1/R2). */
class JdbcTrainEventSink(
    private val dataSource: DataSource,
) : TrainEventSink {
    override fun record(events: List<TrainEvent>) {
        if (events.isEmpty()) return
        runCatching {
            dataSource.connection.use { c ->
                c.prepareStatement(INSERT_SQL).use { st ->
                    events.forEach { e ->
                        bind(st, e)
                        st.addBatch()
                    }
                    st.executeBatch()
                }
            }
        }.onFailure { log.warn("falha ao gravar {} evento(s) de trem", events.size, it) }
    }

    private fun bind(
        st: PreparedStatement,
        e: TrainEvent,
    ) {
        var i = 0
        st.setObject(++i, UUID.randomUUID())
        st.setString(++i, e.trainId)
        st.setString(++i, e.key.corridor)
        st.setString(++i, e.key.direction.name)
        st.setString(++i, e.type.name)
        st.setString(++i, e.stationId)
        st.setTimestamp(++i, Timestamp(e.atMs))
        st.setDouble(++i, confidence(e.confidence))
    }

    private fun confidence(band: ConfidenceBand) =
        when (band) {
            ConfidenceBand.LOW -> CONF_LOW
            ConfidenceBand.MEDIUM -> CONF_MEDIUM
            ConfidenceBand.HIGH -> CONF_HIGH
        }
}
