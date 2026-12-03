package br.malhaviva.feature.trains

import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val SRC_BRANCH_LINES = "mv-branch-lines"
private const val SRC_BRANCH_STATIONS = "mv-branch-stations"

// Demais ramais (so malha): cinza neutro e fino, abaixo da linha rastreada. Cor por ramal = decisao pendente
// (docs/design/2026-12-03-modelo-multi-ramal.md).
private const val BRANCH_COLOR = "#9E9E9E"
private const val WHITE = "#FFFFFF"
private const val BRANCH_WIDTH = 2.5f
private const val BRANCH_STATION_RADIUS = 3f
private const val BRANCH_LABEL_MIN_ZOOM = 13f
private const val TEXT_SIZE = 12f
private const val LABEL_OFFSET_EM = 1.2f
private val LABEL_FONT = arrayOf("Noto Sans Regular")

private fun lngLat(p: LatLon): Point = Point.fromLngLat(p.lon, p.lat)

/** Fontes vazias e camadas dos demais ramais; ficam por baixo da linha rastreada (adicionadas antes dela). */
internal fun addBranchLayers(style: Style) {
    style.addSource(GeoJsonSource(SRC_BRANCH_LINES, FeatureCollection.fromFeatures(emptyList())))
    style.addSource(GeoJsonSource(SRC_BRANCH_STATIONS, FeatureCollection.fromFeatures(emptyList())))
    style.addLayer(
        LineLayer("mv-branch-lines", SRC_BRANCH_LINES).withProperties(
            PropertyFactory.lineColor(BRANCH_COLOR),
            PropertyFactory.lineWidth(BRANCH_WIDTH),
        ),
    )
    style.addLayer(
        CircleLayer("mv-branch-stations", SRC_BRANCH_STATIONS).withProperties(
            PropertyFactory.circleRadius(BRANCH_STATION_RADIUS),
            PropertyFactory.circleColor(WHITE),
            PropertyFactory.circleStrokeColor(BRANCH_COLOR),
            PropertyFactory.circleStrokeWidth(1f),
        ),
    )
    style.addLayer(
        SymbolLayer("mv-branch-station-names", SRC_BRANCH_STATIONS)
            .withProperties(
                PropertyFactory.textField(Expression.get("name")),
                PropertyFactory.textFont(LABEL_FONT),
                PropertyFactory.textSize(TEXT_SIZE),
                PropertyFactory.textColor(BRANCH_COLOR),
                PropertyFactory.textOffset(arrayOf(0f, LABEL_OFFSET_EM)),
                PropertyFactory.textHaloColor(WHITE),
                PropertyFactory.textHaloWidth(1f),
            ).also { it.minZoom = BRANCH_LABEL_MIN_ZOOM },
    )
}

/** Preenche as fontes dos demais ramais. Estacoes ja desenhadas pela linha rastreada ([skip]) nao repetem. */
internal fun drawBranches(
    style: Style,
    branches: List<BranchLine>,
    skip: Set<String>,
) {
    val lines = branches.flatMap { b -> b.paths.map { Feature.fromGeometry(LineString.fromLngLats(it.map(::lngLat))) } }
    val stations =
        branchStationMarks(branches, skip).map { st ->
            Feature.fromGeometry(lngLat(st.at)).also { it.addStringProperty("name", st.name) }
        }
    style.getSourceAs<GeoJsonSource>(SRC_BRANCH_LINES)?.setGeoJson(FeatureCollection.fromFeatures(lines))
    style.getSourceAs<GeoJsonSource>(SRC_BRANCH_STATIONS)?.setGeoJson(FeatureCollection.fromFeatures(stations))
}

/** Um marcador por estacao fisica (`station_id`): a primeira ocorrencia vale e as de [skip] ficam de fora. */
internal fun branchStationMarks(
    branches: List<BranchLine>,
    skip: Set<String>,
): List<BranchStation> =
    branches
        .flatMap { it.stations }
        .distinctBy { it.id }
        .filterNot { it.id in skip }
