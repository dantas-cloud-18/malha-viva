package br.malhaviva.feature.trains

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private const val EARTH_R = 6_378_137.0
private const val TILE_PX = 512.0
private const val NEAR_FRACTION = 0.05
private const val FAR_FACTOR = 10.0

/** Campo de visao vertical fixo do MapLibre Native (0,6435 rad); o alvo fica a 1,5 altura de tela da camera. */
internal const val MAP_FOV_DEG = 36.86989764584402

/** Estado da camera do mapa: alvo, zoom (blocos de 512 px), inclinacao e rumo em graus. */
internal data class MapCam(
    val lat: Double,
    val lon: Double,
    val zoom: Double,
    val tiltDeg: Double,
    val bearingDeg: Double,
)

/** Ponto em metros ao redor do alvo do mapa: x = leste, y = altura, z = -norte (eixos do Filament). */
internal data class Vec3(
    val x: Double,
    val y: Double,
    val z: Double,
) {
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)

    fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z

    fun cross(o: Vec3) = Vec3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)

    fun unit(): Vec3 = sqrt(dot(this)).let { Vec3(x / it, y / it, z / it) }
}

/** Camera 3D equivalente a do mapa, olhando para a origem (o alvo). */
internal data class CamPose(
    val eye: Vec3,
    val up: Vec3,
    val near: Double,
    val far: Double,
)

internal fun metersPerPixel(
    lat: Double,
    zoom: Double,
): Double = cos(Math.toRadians(lat)) * 2 * PI * EARTH_R / (TILE_PX * 2.0.pow(zoom))

/** Posicao de [point] relativa ao alvo, na mesma Mercator do mapa (escala local do alvo). */
internal fun localMeters(
    cam: MapCam,
    point: LatLon,
    heightM: Double = 0.0,
): Vec3 {
    val scale = cos(Math.toRadians(cam.lat)) * EARTH_R
    val east = Math.toRadians(point.lon - cam.lon) * scale
    val north = (mercatorY(point.lat) - mercatorY(cam.lat)) * scale
    return Vec3(east, heightM, -north)
}

/** Camera que reproduz a do mapa para uma tela com [heightPx] de altura (na mesma unidade do zoom). */
internal fun camPose(
    cam: MapCam,
    heightPx: Double,
): CamPose {
    val distance = heightPx / 2 / tan(Math.toRadians(MAP_FOV_DEG) / 2) * metersPerPixel(cam.lat, cam.zoom)
    val tilt = Math.toRadians(cam.tiltDeg)
    val bearing = Math.toRadians(cam.bearingDeg)
    // direcao do "para cima" da tela, no chao
    val fx = sin(bearing)
    val fz = -cos(bearing)
    val eye = Vec3(-sin(tilt) * distance * fx, distance * cos(tilt), -sin(tilt) * distance * fz)
    val up = Vec3(cos(tilt) * fx, sin(tilt), cos(tilt) * fz)
    return CamPose(eye, up, distance * NEAR_FRACTION, distance * FAR_FACTOR)
}

/** Onde [point] cai na tela (px, origem no canto superior esquerdo); nulo se atras da camera. */
internal fun projectToScreen(
    pose: CamPose,
    point: Vec3,
    widthPx: Double,
    heightPx: Double,
): Pair<Double, Double>? {
    val forward = (Vec3(0.0, 0.0, 0.0) - pose.eye).unit()
    val right = forward.cross(pose.up).unit()
    val up = right.cross(forward)
    val rel = point - pose.eye
    val depth = rel.dot(forward)
    if (depth <= 0) return null
    val t = tan(Math.toRadians(MAP_FOV_DEG) / 2)
    val x = rel.dot(right) / (depth * t * widthPx / heightPx)
    val y = rel.dot(up) / (depth * t)
    return (x + 1) / 2 * widthPx to (1 - y) / 2 * heightPx
}

private fun mercatorY(lat: Double) = ln(tan((PI / 2 + Math.toRadians(lat)) / 2))
