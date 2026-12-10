package br.malhaviva.tracking.live

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.util.UUID
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** Ultima posicao de um passageiro anonimo; nao carrega nenhum identificador. */
data class PassengerPosition(
    val alongM: Double,
    val speedMps: Double,
    val tsMs: Long,
)

/** Situacao do trem; o texto em portugues e montado pelo cliente. */
@Serializable
enum class Situation {
    @SerialName("moving")
    MOVING,

    @SerialName("at_station")
    AT_STATION,

    /** Alerta: parado fora de estacao por pelo menos [ClusterPolicy.STOP_ALERT_MS]. */
    @SerialName("stopped_between_stations")
    STOPPED_BETWEEN_STATIONS,

    /** Sem amostra recente (ate [ClusterPolicy.ESTIMATE_MAX_MS]): posicao extrapolada, confianca sempre baixa. */
    @SerialName("estimated")
    ESTIMATED,

    /** Chegou ao terminal do sentido e fica fixado nele por ate [ClusterPolicy.TERMINAL_HOLD_MS]. */
    @SerialName("at_terminal")
    AT_TERMINAL,
}

@Serializable
data class Eta(
    @SerialName("station_id") val stationId: String,
    @SerialName("eta_s") val etaS: Int,
)

@Serializable
data class TrainState(
    val id: String,
    @SerialName("along_m") val alongM: Double,
    @SerialName("speed_mps") val speedMps: Double,
    val confidence: ConfidenceBand,
    @SerialName("updated_at_ms") val updatedAtMs: Long,
    val situation: Situation,
    @SerialName("station_id") val stationId: String?,
    val etas: List<Eta>,
    /** Desde quando esta parado (so no servidor, serve ao alerta); nunca sai no JSON. */
    @Transient val stoppedSinceMs: Long? = null,
    /** Posicao (along) de onde a extrapolacao de um trem ESTIMATED parte; so no servidor. */
    @Transient val anchorAlongM: Double? = null,
)

/** Faixa grossa de confianca; o numero exato de contribuintes nunca sai do servidor. */
@Serializable
enum class ConfidenceBand {
    @SerialName("low")
    LOW,

    @SerialName("medium")
    MEDIUM,

    @SerialName("high")
    HIGH,
    ;

    companion object {
        /** 1..2 -> baixa, 3..6 -> media, 7 ou mais -> alta. */
        const val MEDIUM_FROM = 3
        const val HIGH_FROM = 7

        fun of(contributors: Int): ConfidenceBand =
            when {
                contributors >= HIGH_FROM -> HIGH
                contributors >= MEDIUM_FROM -> MEDIUM
                else -> LOW
            }
    }
}

object ClusterPolicy {
    // as posicoes ja chegam projetadas para "agora": o espalhamento que sobra e ruido de GPS, nao fase de envio
    const val GROUP_GAP_M = 250.0
    const val MATCH_RADIUS_M = 300.0

    // O app segura os ultimos 300 m da viagem (PrivacyPolicy.TRIM_M): a amostra mais nova tem de 25 a 40 s a 12 m/s.
    // A posicao e projetada para agora pela velocidade, dentro desta mesma janela.
    // Trem lento ou parado demora a sair dos 300 m retidos: 180 s evita sumir na parada (teste de campo 25/11).
    const val MAX_AGE_MS = 180_000L

    /** Projecao para "agora" limitada a esta idade, para amostra velha nao empurrar o trem para longe. */
    const val MAX_PROJECT_MS = 60_000L

    /** Trem sem sinal fica no mapa como ESTIMATED ate esta idade do ultimo sinal real (motor antigo: 20 min). */
    const val ESTIMATE_MAX_MS = 20 * 60_000L

    /** Trem no terminal fica fixado ate esta idade do ultimo sinal real (motor antigo: 90 min). */
    const val TERMINAL_HOLD_MS = 90 * 60_000L

    /** Amostra fresca a ate este raio do trem estimado reassume o id dele (piso; cresce com o silencio). */
    const val REACQUIRE_RADIUS_M = 1_500.0

    /** Deriva assumida do trem real frente ao estimado parado na estacao: m por s de silencio. */
    const val ESTIMATE_DRIFT_MPS = 15.0
    const val REACQUIRE_MAX_M = 6_000.0
    const val MIN_BAND_M = 100.0
    const val MAD_FACTOR = 3.0

    /** Parado fora de estacao por tanto tempo vira alerta; ETA so ate este horizonte (99 min, igual ao app). */
    const val STOP_ALERT_MS = 60_000L
    const val ETA_MAX_S = 99 * 60
    const val MIN_ETA_SPEED_MPS = 1.0

    /** Pedestre: viagem isolada abaixo disto (7,2 km/h) fora de estacao nao e trem. Proposto, calibrar. */
    const val PEDESTRIAN_MAX_SPEED_MPS = 2.0

    /**
     * Limiar de publicacao (RIPD R1/R2): ids efemeros distintos por trem. Decisao de produto: 1, para o trem
     * aparecer com um unico celular; sobe-se pela variavel de ambiente. Nunca abaixo do piso 1.
     */
    const val DEFAULT_MIN_CONTRIBUTORS = 1
    const val MIN_CONTRIBUTORS_FLOOR = 1
    const val MIN_CONTRIBUTORS_ENV = "MALHAVIVA_TRAIN_MIN_CONTRIBUTORS"

    /** Invalido ou abaixo do piso (1) cai no piso; ausente usa o padrao. */
    fun minContributorsFromEnv(env: (String) -> String?): Int =
        (env(MIN_CONTRIBUTORS_ENV)?.toIntOrNull() ?: DEFAULT_MIN_CONTRIBUTORS).coerceAtLeast(MIN_CONTRIBUTORS_FLOOR)
}

private const val MS_PER_S = 1000.0

private fun median(sorted: List<Double>): Double {
    val n = sorted.size
    return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2
}

internal fun Direction.sign(): Int = if (this == Direction.CENTRAL_TO_SANTA_CRUZ) 1 else -1

/** Agrupa posicoes ordenadas: um novo trem comeca quando o salto passa de GROUP_GAP_M. */
private fun groupByGap(sorted: List<PassengerPosition>): List<List<PassengerPosition>> {
    val groups = mutableListOf<MutableList<PassengerPosition>>()
    for (p in sorted) {
        val last = groups.lastOrNull()
        if (last != null && p.alongM - last.last().alongM <= ClusterPolicy.GROUP_GAP_M) {
            last += p
        } else {
            groups += mutableListOf(p)
        }
    }
    return groups
}

/** Mediana dos inliers (banda em torno da mediana, igual ao consenso do app). */
private fun inliersOf(group: List<PassengerPosition>): List<PassengerPosition> {
    val sorted = group.sortedBy { it.alongM }
    val med = median(sorted.map { it.alongM })
    val mad = median(sorted.map { abs(it.alongM - med) }.sorted())
    val band = max(ClusterPolicy.MIN_BAND_M, ClusterPolicy.MAD_FACTOR * mad)
    return sorted.filter { abs(it.alongM - med) <= band }
}

/** Terminal do sentido: a estacao de maior along para CENTRAL_TO_SANTA_CRUZ, a de menor along no outro. */
private fun terminalOf(
    refs: List<StationRef>,
    direction: Direction,
): StationRef? = refs.maxByOrNull { direction.sign() * it.alongM }

private fun atTerminal(
    t: TrainState,
    terminal: StationRef,
) = t.copy(
    alongM = terminal.alongM,
    speedMps = 0.0,
    confidence = ConfidenceBand.LOW,
    situation = Situation.AT_TERMINAL,
    stationId = terminal.id,
    etas = emptyList(),
    stoppedSinceMs = null,
    anchorAlongM = null,
)

/**
 * Raio de casamento de um trem anterior: o trem andou velocidade x tempo desde o ultimo sinal (a foto anterior e
 * mais nova que o sinal, entao essa folga cobre qualquer intervalo entre fotos). Estimado cresce com o silencio.
 */
private fun matchRadius(
    prev: TrainState,
    nowMs: Long,
): Double {
    val ageS = max(0L, nowMs - prev.updatedAtMs) / MS_PER_S
    return if (prev.situation == Situation.ESTIMATED) {
        (ClusterPolicy.ESTIMATE_DRIFT_MPS * ageS).coerceIn(
            ClusterPolicy.REACQUIRE_RADIUS_M,
            ClusterPolicy.REACQUIRE_MAX_M,
        )
    } else {
        (ClusterPolicy.MATCH_RADIUS_M + prev.speedMps * ageS).coerceAtMost(ClusterPolicy.REACQUIRE_RADIUS_M)
    }
}

class TrainClusterer(
    private val minContributors: Int = ClusterPolicy.DEFAULT_MIN_CONTRIBUTORS,
    private val newId: () -> String = { UUID.randomUUID().toString() },
    private val stations: () -> List<StationRef> = { emptyList() },
    private val segmentTimes: SegmentTimes = SegmentTimes.EMPTY,
) {
    /**
     * Estima os trens de um corredor+sentido. Cada posicao e projetada para [nowMs] (velocidade x idade, no
     * [direction]) antes de agrupar. [previous] serve para manter ids estaveis (cada grupo herda o id do trem anterior
     * mais proximo, dentro de matchRadius) e o tempo parado. Grupos com menos de [minContributors] posicoes
     * (cada uma de
     * um id efemero distinto) nao sao trens publicaveis e saem aqui.
     */
    fun cluster(
        positions: Collection<PassengerPosition>,
        nowMs: Long,
        previous: List<TrainState> = emptyList(),
        direction: Direction = Direction.CENTRAL_TO_SANTA_CRUZ,
    ): List<TrainState> {
        val fresh =
            positions
                .filter { nowMs - it.tsMs <= ClusterPolicy.MAX_AGE_MS }
                .map { projected(it, nowMs, direction) }
                .sortedBy { it.alongM }
        val refs = stations()
        val drafts =
            groupByGap(fresh)
                .filter { it.size >= minContributors && !isPedestrian(it, refs, previous, nowMs) }
                .map { draft(it) }
        val ids = assignIds(drafts.map { it.alongM }, previous, nowMs)
        val live =
            drafts.mapIndexed { i, d ->
                describe(d.copy(id = ids[i]), refs, direction, nowMs, previous.firstOrNull { it.id == ids[i] })
            }
        val liveIds = live.mapTo(HashSet()) { it.id }
        // fantasma ESTIMATED nunca coexiste com trem vivo ao alcance (o mesmo aparelho reaparece com outro id)
        val carried =
            previous
                .filter { it.id !in liveIds }
                .mapNotNull { carry(it, refs, direction, nowMs) }
                .filterNot { c ->
                    c.situation == Situation.ESTIMATED &&
                        live.any { abs(it.alongM - c.alongM) <= matchRadius(c, nowMs) }
                }
        return (live + carried).sortedBy { it.alongM }
    }

    /**
     * Destino de um trem anterior sem amostra fresca: terminal segue fixado por TERMINAL_HOLD_MS; trem que perdeu o
     * sinal (mais de MAX_AGE_MS) vira/segue ESTIMATED ate ESTIMATE_MAX_MS. Trem ainda fresco que so nao casou com
     * nenhum grupo some, como antes.
     */
    private fun carry(
        prev: TrainState,
        refs: List<StationRef>,
        direction: Direction,
        nowMs: Long,
    ): TrainState? {
        val age = nowMs - prev.updatedAtMs
        return when {
            prev.situation == Situation.AT_TERMINAL -> prev.takeIf { age <= ClusterPolicy.TERMINAL_HOLD_MS }
            age <= ClusterPolicy.MAX_AGE_MS || age > ClusterPolicy.ESTIMATE_MAX_MS -> null
            else -> estimate(prev, refs, direction, nowMs)
        }
    }

    /**
     * Extrapola o trem pela ultima velocidade conhecida, sem passar da proxima estacao a frente do ponto de partida
     * (tempo do trecho = mediana historica se houver, senao distancia / velocidade). Velocidade abaixo de
     * MIN_ETA_SPEED_MPS nao move. Chegando ao terminal vira AT_TERMINAL. Sem ETA: estimativa nao e confiavel.
     * A posicao da ultima foto vale para (ultimo sinal + MAX_PROJECT_MS), o limite da projecao do agrupamento.
     */
    private fun estimate(
        prev: TrainState,
        refs: List<StationRef>,
        direction: Direction,
        nowMs: Long,
    ): TrainState {
        val sign = direction.sign()
        val anchor = prev.anchorAlongM ?: prev.alongM
        val elapsedS = max(0L, nowMs - prev.updatedAtMs - ClusterPolicy.MAX_PROJECT_MS) / MS_PER_S
        val next = refs.filter { sign * (it.alongM - anchor) > 0 }.minByOrNull { sign * it.alongM }
        var along = anchor
        var speed = prev.speedMps
        if (next != null && speed >= ClusterPolicy.MIN_ETA_SPEED_MPS) {
            val dist = sign * (next.alongM - anchor)
            val origin = refs.filter { sign * (it.alongM - anchor) <= 0 }.maxByOrNull { sign * it.alongM }
            val tripS = origin?.let { segmentTimes.tripS(direction, it.id, next.id) }
            val legS = if (tripS != null) tripS * dist / (sign * (next.alongM - origin.alongM)) else dist / speed
            val fraction = min(1.0, elapsedS / legS)
            along = anchor + sign * dist * fraction
            if (fraction >= 1.0) speed = 0.0
        }
        val moved = prev.copy(alongM = along, speedMps = speed, anchorAlongM = if (speed == 0.0) null else anchor)
        val terminal = terminalOf(refs, direction)
        if (terminal != null && abs(terminal.alongM - along) <= CrowdingPolicy.STATION_RADIUS_M) {
            return atTerminal(moved, terminal)
        }
        val ahead = refs.filter { sign * (it.alongM - along) > 0 }.minByOrNull { sign * it.alongM }
        return moved.copy(
            confidence = ConfidenceBand.LOW,
            situation = Situation.ESTIMATED,
            stationId = ahead?.id,
            etas = emptyList(),
            stoppedSinceMs = null,
        )
    }

    /**
     * Viagem isolada e lenta fora do raio de estacao: gente a pe, nao um trem. Excecao: perto de um trem ja
     * publicado e o trem que parou entre estacoes (teste de campo 25/11), nao um pedestre.
     */
    private fun isPedestrian(
        group: List<PassengerPosition>,
        refs: List<StationRef>,
        previous: List<TrainState>,
        nowMs: Long,
    ): Boolean {
        val p = group.singleOrNull() ?: return false
        val atStation = refs.any { abs(it.alongM - p.alongM) <= CrowdingPolicy.STATION_RADIUS_M }
        val knownTrain = previous.any { abs(it.alongM - p.alongM) <= matchRadius(it, nowMs) }
        return p.speedMps < ClusterPolicy.PEDESTRIAN_MAX_SPEED_MPS && !atStation && !knownTrain
    }

    private fun projected(
        p: PassengerPosition,
        nowMs: Long,
        direction: Direction,
    ): PassengerPosition {
        val ahead = p.speedMps * min(nowMs - p.tsMs, ClusterPolicy.MAX_PROJECT_MS) / MS_PER_S
        return p.copy(alongM = (p.alongM + direction.sign() * ahead).coerceAtLeast(0.0))
    }

    private fun draft(group: List<PassengerPosition>): TrainState {
        val inliers = inliersOf(group)
        return TrainState(
            id = "",
            alongM = median(inliers.map { it.alongM }),
            speedMps = median(inliers.map { it.speedMps }.sorted()),
            confidence = ConfidenceBand.of(group.size),
            updatedAtMs = group.maxOf { it.tsMs },
            situation = Situation.MOVING,
            stationId = null,
            etas = emptyList(),
        )
    }

    /** Situacao, estacao de referencia e ETA por estacao a frente (marcha constante: estimativa). */
    private fun describe(
        t: TrainState,
        refs: List<StationRef>,
        direction: Direction,
        nowMs: Long,
        prev: TrainState?,
    ): TrainState {
        val sign = direction.sign()
        val stopped = t.speedMps <= CrowdingPolicy.DWELL_MAX_SPEED_MPS
        val terminal = terminalOf(refs, direction)
        if (stopped && terminal != null && abs(terminal.alongM - t.alongM) <= CrowdingPolicy.STATION_RADIUS_M) {
            return atTerminal(t, terminal)
        }
        val nearest = refs.minByOrNull { abs(it.alongM - t.alongM) }
        val at = nearest?.takeIf { abs(it.alongM - t.alongM) <= CrowdingPolicy.STATION_RADIUS_M }
        val since = if (stopped) prev?.stoppedSinceMs ?: nowMs else null
        val situation =
            when {
                stopped && at != null -> Situation.AT_STATION
                since != null && nowMs - since >= ClusterPolicy.STOP_ALERT_MS -> Situation.STOPPED_BETWEEN_STATIONS
                else -> Situation.MOVING
            }
        val ahead = refs.filter { sign * (it.alongM - t.alongM) > 0 }.sortedBy { sign * it.alongM }
        val etas =
            if (segmentTimes.isEmpty()) {
                constantSpeedEtas(t, ahead, sign)
            } else {
                historicalEtas(t, refs, direction, if (situation == Situation.AT_STATION) at else null)
            }
        val reference = if (situation == Situation.AT_STATION) at?.id else ahead.firstOrNull()?.id
        return t.copy(situation = situation, stationId = reference, etas = etas, stoppedSinceMs = since)
    }

    /** ETA antigo: distancia / velocidade atual; sem ETA abaixo de MIN_ETA_SPEED_MPS. */
    private fun constantSpeedEtas(
        t: TrainState,
        ahead: List<StationRef>,
        sign: Int,
    ): List<Eta> =
        if (t.speedMps < ClusterPolicy.MIN_ETA_SPEED_MPS) {
            emptyList()
        } else {
            ahead
                .map { Eta(it.id, ceil(sign * (it.alongM - t.alongM) / t.speedMps).toInt()) }
                .takeWhile { it.etaS <= ClusterPolicy.ETA_MAX_S }
        }

    /**
     * ETA com tempos medianos: fracao restante do trecho atual x mediana, mais os trechos seguintes e o tempo parado
     * das estacoes intermediarias. Trecho sem dado usa a velocidade atual so naquele trecho; sem velocidade util
     * (e sem dado) a lista termina ali. Parado fora de estacao nao tem ETA.
     * [origin] e a estacao onde o trem esta parado.
     */
    private fun historicalEtas(
        t: TrainState,
        refs: List<StationRef>,
        direction: Direction,
        origin: StationRef?,
    ): List<Eta> {
        val sign = direction.sign()
        val speedOk = t.speedMps >= ClusterPolicy.MIN_ETA_SPEED_MPS
        if (origin == null && !speedOk) return emptyList()
        val ordered = refs.sortedBy { sign * it.alongM }
        val startPos = origin?.alongM ?: t.alongM
        val ahead = ordered.filter { sign * (it.alongM - startPos) > 0 }
        var prev: StationRef? = origin ?: ordered.lastOrNull { sign * (it.alongM - t.alongM) <= 0 }
        var from = startPos
        var elapsed = 0.0
        val etas = mutableListOf<Eta>()
        for ((i, st) in ahead.withIndex()) {
            val legM = sign * (st.alongM - from)
            val tripS = prev?.let { segmentTimes.tripS(direction, it.id, st.id) }
            val legS =
                when {
                    tripS != null -> tripS * (legM / (sign * (st.alongM - prev!!.alongM)))
                    speedOk -> legM / t.speedMps
                    else -> break
                }
            elapsed += legS + (if (i > 0) segmentTimes.dwellS(prev!!.id) else 0.0)
            val eta = ceil(elapsed).toInt()
            etas += Eta(st.id, eta)
            prev = st
            from = st.alongM
        }
        return etas.takeWhile { it.etaS <= ClusterPolicy.ETA_MAX_S }
    }

    /**
     * Casamento guloso por distancia crescente, em duas passadas: primeiro dentro de matchRadius; depois, para
     * trem anterior que estava PARADO e ficou sem grupo, ate REACQUIRE_RADIUS_M. Sem a segunda, sair da estacao
     * (raio de 300 m, posicao saltando mais que isso) criava um trem novo e descartava o anterior (campo 09/12).
     */
    private fun assignIds(
        alongs: List<Double>,
        previous: List<TrainState>,
        nowMs: Long,
    ): List<String> {
        val ids = arrayOfNulls<String>(alongs.size)
        val usedPrev = mutableSetOf<String>()
        val pairs =
            alongs.indices
                .flatMap { i -> previous.map { Triple(i, it, abs(it.alongM - alongs[i])) } }
                .sortedBy { it.third }

        fun match(radius: (TrainState) -> Double) {
            for ((i, prev, dist) in pairs) {
                if (ids[i] == null && dist <= radius(prev) && usedPrev.add(prev.id)) ids[i] = prev.id
            }
        }
        match { matchRadius(it, nowMs) }
        match {
            val stopped = it.speedMps <= CrowdingPolicy.DWELL_MAX_SPEED_MPS
            if (stopped) max(matchRadius(it, nowMs), ClusterPolicy.REACQUIRE_RADIUS_M) else matchRadius(it, nowMs)
        }
        return ids.map { it ?: newId() }
    }
}
