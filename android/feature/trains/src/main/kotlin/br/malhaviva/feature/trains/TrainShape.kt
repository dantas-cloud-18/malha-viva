package br.malhaviva.feature.trains

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot

private const val M_PER_DEG = 111_320.0
private const val CAR_LENGTH_M = 22.0
private const val CAR_WIDTH_M = 3.0
private const val CAR_GAP_M = 0.8
private const val CARS = 4

/**
 * Contorno de cada vagao, em lat/lon, para extrudar no mapa. A composicao fica centrada em [alongM] (a posicao
 * do trem e a media de quem esta a bordo) e cada vagao segue a curva da linha. O primeiro e o da frente.
 */
fun trainCars(
    line: LineNetwork,
    alongM: Double,
    direction: Direction,
): List<List<LatLon>> = carEnds(line, alongM, direction).mapNotNull { (head, tail) -> carRing(head, tail) }

/** Centro de um vagao e para onde a frente aponta (graus, horario a partir do norte). */
internal data class CarPose(
    val center: LatLon,
    val bearingDeg: Double,
)

/** Os mesmos vagoes de [trainCars], como centro e rumo, para posicionar o modelo 3D. */
internal fun trainCarPoses(
    line: LineNetwork,
    alongM: Double,
    direction: Direction,
): List<CarPose> =
    carEnds(line, alongM, direction).map { (head, tail) ->
        val east = (head.lon - tail.lon) * M_PER_DEG * cos(Math.toRadians(head.lat))
        val north = (head.lat - tail.lat) * M_PER_DEG
        CarPose(LatLon((head.lat + tail.lat) / 2, (head.lon + tail.lon) / 2), Math.toDegrees(atan2(east, north)))
    }

/** Frente e traseira de cada vagao, do primeiro (o da frente) ao ultimo. */
private fun carEnds(
    line: LineNetwork,
    alongM: Double,
    direction: Direction,
): List<Pair<LatLon, LatLon>> {
    if (line.shape == null) return emptyList()
    val sign = direction.sign
    val length = CARS * CAR_LENGTH_M + (CARS - 1) * CAR_GAP_M
    val front = alongM + sign * length / 2
    return (0 until CARS).mapNotNull { i ->
        val nose = front - sign * i * (CAR_LENGTH_M + CAR_GAP_M)
        val head = alongToLatLon(line, nose) ?: return@mapNotNull null
        val tail = alongToLatLon(line, nose - sign * CAR_LENGTH_M) ?: return@mapNotNull null
        head to tail
    }
}

/** Retangulo de largura [CAR_WIDTH_M] entre a frente e a traseira do vagao; nulo se as pontas coincidem. */
private fun carRing(
    head: LatLon,
    tail: LatLon,
): List<LatLon>? {
    val cosLat = cos(Math.toRadians((head.lat + tail.lat) / 2))
    val east = (head.lon - tail.lon) * M_PER_DEG * cosLat
    val north = (head.lat - tail.lat) * M_PER_DEG
    val len = hypot(east, north)
    if (len <= 0.0) return null
    val half = CAR_WIDTH_M / 2
    val dLat = -east / len * half / M_PER_DEG
    val dLon = north / len * half / (M_PER_DEG * cosLat)
    val corners =
        listOf(
            LatLon(head.lat + dLat, head.lon + dLon),
            LatLon(head.lat - dLat, head.lon - dLon),
            LatLon(tail.lat - dLat, tail.lon - dLon),
            LatLon(tail.lat + dLat, tail.lon + dLon),
        )
    return corners + corners.first()
}
