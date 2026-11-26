package br.malhaviva.core.domain.tracking

import br.malhaviva.core.domain.checkin.GeoPoint
import br.malhaviva.core.domain.checkin.Station
import br.malhaviva.core.domain.checkin.distanceM
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot

data class Projection(
    /** Metros desde o inicio do tracado. */
    val alongM: Double,
    /** Distancia perpendicular ao tracado. */
    val lateralM: Double,
)

/** Tracado do ramal (polilinha) com estacoes posicionadas ao longo dele. */
class Route(
    val path: List<GeoPoint>,
    stations: List<Station>,
) {
    private val cumulative: DoubleArray =
        DoubleArray(path.size).also { c ->
            for (i in 1 until path.size) c[i] = c[i - 1] + distanceM(path[i - 1], path[i])
        }

    val lengthM: Double = cumulative.last()

    /** Estacoes ordenadas pela posicao no tracado. */
    val stationsAlong: List<Pair<Station, Double>> =
        stations.map { it to project(it.point).alongM }.sortedBy { it.second }

    /** Alguma estacao a [radiusM] ou menos de [p]. */
    fun isNearStation(
        p: GeoPoint,
        radiusM: Double,
    ): Boolean = stationsAlong.any { distanceM(p, it.first.point) <= radiusM }

    /**
     * Projeta [p] no tracado. Com [nearAlongM] (km anterior) so olha os trechos a [windowM] dele: perto de curvas
     * fechadas (volta de Deodoro) o ponto mais perto da linha toda pode estar do outro lado da volta. Se a busca
     * local nao achar nada a menos de [MEMORY_MAX_LATERAL_M], cai na busca completa (sinal que sumiu, pulo real).
     */
    fun project(
        p: GeoPoint,
        nearAlongM: Double? = null,
        windowM: Double = MEMORY_WINDOW_M,
    ): Projection {
        require(path.size >= 2) { "tracado precisa de 2 pontos" }
        if (nearAlongM != null) {
            val local = search(p, nearAlongM - windowM, nearAlongM + windowM)
            if (local.lateralM <= MEMORY_MAX_LATERAL_M) return local
        }
        return search(p, -Double.MAX_VALUE, Double.MAX_VALUE)
    }

    private fun search(
        p: GeoPoint,
        fromM: Double,
        toM: Double,
    ): Projection {
        val k = cos(p.lat * PI / HALF_TURN)

        fun xy(g: GeoPoint) = (g.lon - p.lon) * EARTH_M * k to (g.lat - p.lat) * EARTH_M
        var best = Projection(0.0, Double.MAX_VALUE)
        for (i in 0 until path.size - 1) {
            if (cumulative[i + 1] < fromM || cumulative[i] > toM) continue
            val (ax, ay) = xy(path[i])
            val (bx, by) = xy(path[i + 1])
            val dx = bx - ax
            val dy = by - ay
            val len2 = dx * dx + dy * dy
            val t = if (len2 == 0.0) 0.0 else ((-ax * dx - ay * dy) / len2).coerceIn(0.0, 1.0)
            val lateral = hypot(ax + t * dx, ay + t * dy)
            if (lateral < best.lateralM) {
                best = Projection(cumulative[i] + t * (cumulative[i + 1] - cumulative[i]), lateral)
            }
        }
        return best
    }

    companion object {
        /** Janela de busca em torno do km anterior (+-2 km, como o PWA) e lateral que ainda vale a busca local. */
        const val MEMORY_WINDOW_M = 2_000.0
        const val MEMORY_MAX_LATERAL_M = 150.0
        private const val EARTH_M = 111_320.0
        private const val HALF_TURN = 180.0
    }
}
