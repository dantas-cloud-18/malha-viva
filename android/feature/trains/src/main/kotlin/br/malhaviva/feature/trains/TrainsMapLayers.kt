package br.malhaviva.feature.trains

import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos

// Estilo vetorial do OpenFreeMap (OSM, ODbL): sem chave; a atribuicao fica no botao "i" do mapa.
internal const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private const val SRC_LINE = "mv-line"
private const val SRC_STATIONS = "mv-stations"
private const val SRC_CARS = "mv-cars"
private const val SRC_DOTS = "mv-dots"
internal const val CARS_LAYER = "mv-train-cars"
private const val ON_TIME_COLOR = "#2E7D32"
private const val DOUBTFUL_COLOR = "#EF6C00"

// estimada pelo servidor: laranja mais claro (fill-extrusion nao aceita opacidade por trem)
private const val ESTIMATED_COLOR = "#F5B27A"
private const val NO_SIGNAL_COLOR = "#757575"
private const val WHITE = "#FFFFFF"
private const val STATION_RADIUS = 5f
private const val STROKE = 2f
private const val DOT_RADIUS = 7f
private const val LABEL_MIN_ZOOM = 12f
private const val LABEL_OFFSET_EM = 1.2f
private const val DOT_MAX_ZOOM = 15f
private const val TEXT_SIZE = 12f
private const val CAR_BASE_M = 0.6f
private const val CAR_TOP_M = 4.2f
private const val FIT_PADDING_PX = 64
private const val FOLLOW_ZOOM = 16.5
private const val FOLLOW_TILT = 60.0
private const val CAMERA_EASE_MS = 900
private const val REDRAW_M = 0.05
private const val BEARING_PROBE_M = 30.0
private const val M_PER_DEG = 111_320.0
private const val DEG_PER_RAD = 180.0 / Math.PI
private val LABEL_FONT = arrayOf("Noto Sans Regular")

private fun point(p: LatLon): Point = Point.fromLngLat(p.lon, p.lat)

private fun colored(
    feature: Feature,
    color: String,
): Feature = feature.also { it.addStringProperty("color", color) }

/** Algum trem andou o bastante (ou entrou/saiu) para valer redesenhar a fonte. */
internal fun moved(
    drawn: Map<String, Double>,
    shown: Map<String, Double>,
): Boolean = drawn.keys != shown.keys || shown.any { (id, along) -> abs(along - (drawn[id] ?: along)) > REDRAW_M }

/** Linha, estacoes com nome e as fontes vazias dos trens, por cima do estilo base. */
internal fun addLineLayers(
    style: Style,
    line: LineNetwork,
    path: List<LatLon>,
) {
    style.addSource(GeoJsonSource(SRC_LINE, Feature.fromGeometry(LineString.fromLngLats(path.map(::point)))))
    val stations =
        line.stations.mapNotNull { st ->
            line.shape?.stationPos?.get(st.id)?.let { at ->
                Feature.fromGeometry(point(at)).also { it.addStringProperty("name", st.name) }
            }
        }
    style.addSource(GeoJsonSource(SRC_STATIONS, FeatureCollection.fromFeatures(stations)))
    style.addSource(GeoJsonSource(SRC_CARS, FeatureCollection.fromFeatures(emptyList())))
    style.addSource(GeoJsonSource(SRC_DOTS, FeatureCollection.fromFeatures(emptyList())))
    addBranchLayers(style)
    addTrackedLine(style)
    style.addLayer(
        CircleLayer("mv-stations", SRC_STATIONS).withProperties(
            PropertyFactory.circleRadius(STATION_RADIUS),
            PropertyFactory.circleColor(WHITE),
            PropertyFactory.circleStrokeColor(RamalPalettes.tracked.neon),
            PropertyFactory.circleStrokeWidth(STROKE),
        ),
    )
    style.addLayer(
        SymbolLayer("mv-station-names", SRC_STATIONS)
            .withProperties(
                PropertyFactory.textField(Expression.get("name")),
                PropertyFactory.textFont(LABEL_FONT),
                PropertyFactory.textSize(TEXT_SIZE),
                PropertyFactory.textOffset(arrayOf(0f, LABEL_OFFSET_EM)),
                PropertyFactory.textHaloColor(WHITE),
                PropertyFactory.textHaloWidth(1f),
            ).also { it.minZoom = LABEL_MIN_ZOOM },
    )
    style.addLayer(
        CircleLayer("mv-train-dots", SRC_DOTS)
            .withProperties(
                PropertyFactory.circleRadius(DOT_RADIUS),
                PropertyFactory.circleColor(Expression.get("color")),
                PropertyFactory.circleStrokeColor(WHITE),
                PropertyFactory.circleStrokeWidth(STROKE),
            ).also { it.maxZoom = DOT_MAX_ZOOM },
    )
    style.addLayer(
        FillExtrusionLayer(CARS_LAYER, SRC_CARS).withProperties(
            PropertyFactory.fillExtrusionColor(Expression.get("color")),
            PropertyFactory.fillExtrusionBase(CAR_BASE_M),
            PropertyFactory.fillExtrusionHeight(CAR_TOP_M),
        ),
    )
}

/**
 * Apaga tudo o que o ciclo anterior deixou desenhado (trem fantasma). Esvazia as duas fontes mesmo com a camada
 * oculta, o que [drawTrains] nao faz com `mv-cars`.
 */
internal fun clearTrains(
    clearSource: (String) -> Unit,
    clearOverlay: () -> Unit,
) {
    listOf(SRC_DOTS, SRC_CARS).forEach(clearSource)
    clearOverlay()
}

/** Vagoes em volume (perto) e um ponto por trem (de longe), na posicao suavizada [shown]. */
internal fun drawTrains(
    style: Style,
    line: LineNetwork,
    views: List<TrainView>,
    shown: Map<String, Double>,
    direction: Direction,
) {
    // com o overlay 3D a extrusao fica escondida: reenviar a fonte so gastaria o mapa
    val withCars = style.getLayer(CARS_LAYER)?.visibility?.value != Property.NONE
    val cars = ArrayList<Feature>()
    val dots = ArrayList<Feature>()
    views.forEach { view ->
        val along = shown[view.id] ?: return@forEach
        val color = trainColor(view)
        if (withCars) {
            trainCars(line, along, direction).forEach { ring ->
                cars += colored(Feature.fromGeometry(Polygon.fromLngLats(listOf(ring.map(::point)))), color)
            }
        }
        alongToLatLon(line, along)?.let { at -> dots += colored(Feature.fromGeometry(point(at)), color) }
    }
    if (withCars) style.getSourceAs<GeoJsonSource>(SRC_CARS)?.setGeoJson(FeatureCollection.fromFeatures(cars))
    style.getSourceAs<GeoJsonSource>(SRC_DOTS)?.setGeoJson(FeatureCollection.fromFeatures(dots))
}

/** Vagoes do overlay 3D: vazio fora do ramal rastreado, para nao deixar trens congelados sobre outra linha. */
internal fun overlayCars(
    selected: String,
    line: LineNetwork,
    views: List<TrainView>,
    shown: Map<String, Double>,
    direction: Direction,
): List<Pair<CarPose, String>> =
    if (!trackedActive(selected)) {
        emptyList()
    } else {
        views.flatMap { v ->
            shown[v.id]?.let { a -> trainCarPoses(line, a, direction).map { it to trainColor(v) } }.orEmpty()
        }
    }

internal fun emptySource(
    style: Style,
    source: String,
) {
    style.getSourceAs<GeoJsonSource>(source)?.setGeoJson(FeatureCollection.fromFeatures(emptyList<Feature>()))
}

internal fun trainColor(view: TrainView): String {
    if (view.situation == Situation.AtTerminal) return NO_SIGNAL_COLOR
    val doubtful = view.freshness == Freshness.Estimated || view.confidence < TrainsPolicy.LOW_CONFIDENCE
    return when {
        view.freshness == Freshness.NoSignal -> NO_SIGNAL_COLOR
        view.situation == Situation.EstimatedPosition -> ESTIMATED_COLOR
        doubtful -> DOUBTFUL_COLOR
        else -> ON_TIME_COLOR
    }
}

internal fun fitLine(
    map: MapLibreMap,
    path: List<LatLon>,
) {
    val bounds = LatLngBounds.Builder().includes(path.map { LatLng(it.lat, it.lon) }).build()
    map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, FIT_PADDING_PX))
}

/** Camera atras do trem, inclinada e virada para o sentido da viagem. */
internal fun followTrain(
    map: MapLibreMap,
    line: LineNetwork,
    along: Double,
    direction: Direction,
    reduced: Boolean,
) {
    val at = alongToLatLon(line, along)
    val ahead = alongToLatLon(line, along + direction.sign * BEARING_PROBE_M)
    if (at == null || ahead == null) return
    val camera =
        CameraPosition
            .Builder()
            .target(LatLng(at.lat, at.lon))
            .zoom(FOLLOW_ZOOM)
            .tilt(FOLLOW_TILT)
            .bearing(bearingDeg(at, ahead))
            .build()
    val update = CameraUpdateFactory.newCameraPosition(camera)
    if (reduced) map.moveCamera(update) else map.easeCamera(update, CAMERA_EASE_MS)
}

private fun bearingDeg(
    from: LatLon,
    to: LatLon,
): Double {
    val east = (to.lon - from.lon) * M_PER_DEG * cos(Math.toRadians(from.lat))
    val north = (to.lat - from.lat) * M_PER_DEG
    return atan2(east, north) * DEG_PER_RAD
}
