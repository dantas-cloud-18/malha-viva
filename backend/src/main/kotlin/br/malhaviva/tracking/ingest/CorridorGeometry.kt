package br.malhaviva.tracking.ingest

import kotlin.math.cos
import kotlin.math.hypot

/**
 * Distancia lateral maxima ao tracado para a amostra contar como dentro do corredor. 150 m = o limite do Motor.gs;
 * cobre a precisao aceita (ate 50 m) mais o desvio do traçado OSM (p95 11 m, max 18 m) com folga.
 */
const val MAX_LATERAL_M = 150.0

private const val METERS_PER_DEGREE = 111_320.0

interface CorridorGeometry {
    /**
     * (metros ao longo do tracado, metros laterais), ou null se nao houver tracado. O along esta na escala do
     * `km` das estacoes (km x 1000) quando o tracado tem trechos com `km_start`/`km_end`; ver [PolylineCorridor].
     */
    fun alongTrack(
        lat: Double,
        lon: Double,
    ): Pair<Double, Double>?

    /** Sem tracado conta como fora do corredor. */
    fun offCorridor(
        lat: Double,
        lon: Double,
    ): Boolean = (alongTrack(lat, lon)?.second ?: Double.MAX_VALUE) > MAX_LATERAL_M
}

private const val METERS_PER_KM = 1_000.0

/**
 * Trecho do tracado na escala do `km` das estacoes: comeca no ponto [firstPoint] da lista de pontos
 * e vai ate o ponto anterior ao inicio do trecho seguinte (ou ate o fim).
 */
data class KmSpan(
    val firstPoint: Int,
    val kmStart: Double,
    val kmEnd: Double,
)

/**
 * Tracado em memoria. [points] sao pares (lat, lon) do inicio (Central, along 0) ao fim.
 * Projecao equirretangular, igual ao Route.kt do app.
 *
 * Com [spans], o along devolvido fica na escala do `km` das estacoes: dentro de cada trecho, a distancia medida
 * sobre o tracado e interpolada linearmente entre `km_start` e `km_end` (metros = km x 1000). O comprimento do
 * `line` e o `km` gravado divergem (ate ~3 km no fim do Santa Cruz), e ETA, situacao, chegada e check-in comparam
 * o along das posicoes com o km das estacoes. Sem [spans], o along e a distancia bruta sobre o tracado.
 */
class PolylineCorridor(
    private val points: List<Pair<Double, Double>>,
    spans: List<KmSpan> = emptyList(),
) : CorridorGeometry {
    init {
        require(points.size >= 2) { "tracado precisa de 2 pontos" }
        require(spans.isEmpty() || spans.first().firstPoint == 0) { "primeiro trecho comeca no ponto 0" }
        require(spans.zipWithNext().all { (a, b) -> b.firstPoint > a.firstPoint }) { "trechos em ordem" }
        require(spans.all { it.firstPoint < points.size }) { "trecho fora do tracado" }
    }

    private val cumulative =
        DoubleArray(points.size).also { c ->
            for (i in 1 until points.size) c[i] = c[i - 1] + lengthM(points[i - 1], points[i])
        }

    /** Along de cada vertice: [cumulative] sem trechos, ou convertido para a escala do km de cada trecho. */
    private val scaled = if (spans.isEmpty()) cumulative else scaleToKm(spans)

    private fun scaleToKm(spans: List<KmSpan>): DoubleArray {
        val out = DoubleArray(points.size)
        spans.forEachIndexed { j, s ->
            val last = (spans.getOrNull(j + 1)?.firstPoint ?: points.size) - 1
            val length = cumulative[last] - cumulative[s.firstPoint]
            for (v in s.firstPoint..last) {
                val fraction = if (length == 0.0) 0.0 else (cumulative[v] - cumulative[s.firstPoint]) / length
                out[v] = (s.kmStart + fraction * (s.kmEnd - s.kmStart)) * METERS_PER_KM
            }
        }
        return out
    }

    override fun alongTrack(
        lat: Double,
        lon: Double,
    ): Pair<Double, Double> =
        (0 until points.size - 1)
            .map { projectOnSegment(it, lat, lon) }
            .minBy { it.second }

    private fun projectOnSegment(
        i: Int,
        lat: Double,
        lon: Double,
    ): Pair<Double, Double> {
        val (ax, ay) = relativeXy(points[i], lat, lon)
        val (bx, by) = relativeXy(points[i + 1], lat, lon)
        val dx = bx - ax
        val dy = by - ay
        val len2 = dx * dx + dy * dy
        val t = if (len2 == 0.0) 0.0 else ((-ax * dx - ay * dy) / len2).coerceIn(0.0, 1.0)
        val lateral = hypot(ax + t * dx, ay + t * dy)
        return scaled[i] + t * (scaled[i + 1] - scaled[i]) to lateral
    }

    private fun relativeXy(
        p: Pair<Double, Double>,
        lat: Double,
        lon: Double,
    ): Pair<Double, Double> {
        val k = cos(Math.toRadians(lat))
        return (p.second - lon) * METERS_PER_DEGREE * k to (p.first - lat) * METERS_PER_DEGREE
    }

    private fun lengthM(
        a: Pair<Double, Double>,
        b: Pair<Double, Double>,
    ): Double {
        val k = cos(Math.toRadians((a.first + b.first) / 2))
        return hypot((b.second - a.second) * k, b.first - a.first) * METERS_PER_DEGREE
    }
}
