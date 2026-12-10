package br.malhaviva.feature.trains

import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

// Demais ramais (so malha): cor APAGADA de cada ramal (RamalPalettes), abaixo da linha rastreada; o mapa e claro.
internal const val STATION_FILL = "#FFFFFF"
private const val BRANCH_STATIONS_SRC = "mv-branch-stations"
private const val BRANCH_STATIONS_LAYER = "mv-branch-stations"
private const val BRANCH_NAMES_LAYER = "mv-branch-station-names"
private const val BRANCH_WIDTH = 2.5f
private const val BRANCH_WIDTH_SELECTED = 5f
private const val SRC_LINE = "mv-line"
private const val LINE_CASING = "mv-line-casing"
private const val FIT_PADDING_PX = 64
private const val TRACKED_CASING_WIDTH = 9f
private const val TRACKED_LINE_WIDTH = 4f
private const val BRANCH_STATION_RADIUS = 3.5f
private const val STATION_STROKE_WIDTH = 1.5f
private const val BRANCH_LABEL_MIN_ZOOM = 14f
private const val TEXT_SIZE = 12f
private const val LABEL_OFFSET_EM = 1.2f
internal const val STATION_STROKE = RamalPalettes.DARK_MAP
internal const val STATION_TEXT = RamalPalettes.DARK_MAP
private val LABEL_FONT = arrayOf("Noto Sans Regular")

/** Linha rastreada: neon so rende sobre fundo escuro e o mapa e claro, entao leva um contorno #03221C por baixo. */
internal fun addTrackedLine(style: Style) {
    style.addLayer(
        LineLayer(LINE_CASING, SRC_LINE).withProperties(
            PropertyFactory.lineColor(RamalPalettes.DARK_MAP),
            PropertyFactory.lineWidth(TRACKED_CASING_WIDTH),
        ),
    )
    style.addLayer(
        LineLayer("mv-line", SRC_LINE).withProperties(
            PropertyFactory.lineColor(RamalPalettes.tracked.neon),
            PropertyFactory.lineWidth(TRACKED_LINE_WIDTH),
        ),
    )
}

/** O ramal selecionado e o rastreado: so nele ha trens para mostrar. */
internal fun trackedActive(selected: String): Boolean = selected == RamalPalettes.TRACKED_CORRIDOR

/** Vagoes extrudados do mapa: so no ramal rastreado e quando nao ha overlay 3D ([extrudedCars]). */
internal fun carsLayerVisible(
    selected: String,
    extrudedCars: Boolean,
): Boolean = extrudedCars && trackedActive(selected)

/**
 * Ramal rastreado ativo = neon sobre contorno escuro e trens visiveis. Outro ramal selecionado = o rastreado volta
 * para a cor apagada, sem contorno e sem trens (nao ha rastreio nele), para nao misturar sinais.
 */
internal fun applySelection(
    style: Style,
    selected: String,
    extrudedCars: Boolean = false,
) {
    val active = trackedActive(selected)
    val palette = RamalPalettes.tracked
    val shown = if (active) Property.VISIBLE else Property.NONE
    style.getLayer(LINE_CASING)?.setProperties(PropertyFactory.visibility(shown))
    style.getLayer("mv-train-dots")?.setProperties(PropertyFactory.visibility(shown))
    // com o overlay 3D a extrusao fica sempre escondida; sem ele, acompanha o ramal rastreado
    val carsShown = if (carsLayerVisible(selected, extrudedCars)) Property.VISIBLE else Property.NONE
    style.getLayer(CARS_LAYER)?.setProperties(PropertyFactory.visibility(carsShown))
    style.getLayer("mv-line")?.setProperties(PropertyFactory.lineColor(if (active) palette.neon else palette.muted))
    style.getLayer("mv-stations")?.setProperties(
        PropertyFactory.circleStrokeColor(palette.neon),
        PropertyFactory.visibility(shown),
    )
    // sem rastreio no ramal selecionado, as estacoes do rastreado (e seus nomes) somem em vez de ficarem apagadas
    style.getLayer("mv-station-names")?.setProperties(PropertyFactory.visibility(shown))
}

/** Enquadra o tracado de um ramal só de malha. */
internal fun fitBranch(
    map: MapLibreMap,
    branch: BranchLine,
) {
    val points = branch.paths.flatten().map { LatLng(it.lat, it.lon) }
    if (points.size >= 2) {
        map.moveCamera(
            CameraUpdateFactory.newLatLngBounds(LatLngBounds.Builder().includes(points).build(), FIT_PADDING_PX),
        )
    }
}

private fun lngLat(p: LatLon): Point = Point.fromLngLat(p.lon, p.lat)

/**
 * Fontes vazias e camadas dos demais ramais; ficam por baixo da linha rastreada (adicionadas antes dela).
 * Uma fonte e uma camada de LINHA por ramal, cada uma com cor e largura FIXAS: aparelhos antigos (Android 8.1) nao
 * pintavam quando a cor vinha de uma expressao por feicao (Expression.get). Estacoes e nomes dividem UMA fonte e DUAS
 * camadas (circulo e simbolo), sem cor por ramal, e so carregam as estacoes do ramal selecionado: menos camadas por
 * quadro no pan e no zoom.
 */
internal fun addBranchLayers(style: Style) {
    val groups = branchGroups()
    groups.forEach { g ->
        style.addSource(GeoJsonSource(linesId(g), FeatureCollection.fromFeatures(emptyList())))
    }
    style.addSource(GeoJsonSource(BRANCH_STATIONS_SRC, FeatureCollection.fromFeatures(emptyList())))
    groups.forEach { g ->
        style.addLayer(
            LineLayer(linesId(g), linesId(g)).withProperties(
                PropertyFactory.lineColor(groupColor(g)),
                PropertyFactory.lineWidth(BRANCH_WIDTH),
            ),
        )
    }
    style.addLayer(
        CircleLayer(BRANCH_STATIONS_LAYER, BRANCH_STATIONS_SRC).withProperties(
            PropertyFactory.circleRadius(BRANCH_STATION_RADIUS),
            PropertyFactory.circleColor(STATION_FILL),
            PropertyFactory.circleStrokeColor(STATION_STROKE),
            PropertyFactory.circleStrokeWidth(STATION_STROKE_WIDTH),
        ),
    )
    style.addLayer(
        SymbolLayer(BRANCH_NAMES_LAYER, BRANCH_STATIONS_SRC)
            .withProperties(
                PropertyFactory.textField(Expression.get("name")),
                PropertyFactory.textFont(LABEL_FONT),
                PropertyFactory.textSize(TEXT_SIZE),
                PropertyFactory.textColor(STATION_TEXT),
                PropertyFactory.textOffset(arrayOf(0f, LABEL_OFFSET_EM)),
                PropertyFactory.textHaloColor(STATION_FILL),
                PropertyFactory.textHaloWidth(1f),
            ).also { it.minZoom = BRANCH_LABEL_MIN_ZOOM },
    )
}

/**
 * Preenche as fontes: uma de linhas por ramal (cor apagada fixa; o ramal [selected] ganha traco mais grosso) e a fonte
 * unica de estacoes, so com as do ramal [selected]. Estacoes ja desenhadas pela linha rastreada ([skip]) nao repetem.
 * Roda uma vez por troca de selecao ou de dados, nunca por quadro.
 */
internal fun drawBranches(
    style: Style,
    branches: List<BranchLine>,
    skip: Set<String>,
    selected: String = RamalPalettes.TRACKED_CORRIDOR,
) {
    val linesByGroup = branches.groupBy { groupOf(it.corridor) }
    branchGroups().forEach { g ->
        val lines =
            linesByGroup[g].orEmpty().flatMap { b ->
                b.paths.map { path -> Feature.fromGeometry(LineString.fromLngLats(path.map(::lngLat))) }
            }
        style.getSourceAs<GeoJsonSource>(linesId(g))?.setGeoJson(FeatureCollection.fromFeatures(lines))
        style
            .getLayer(linesId(g))
            ?.setProperties(PropertyFactory.lineWidth(if (g == selected) BRANCH_WIDTH_SELECTED else BRANCH_WIDTH))
    }
    val stations =
        selectedStationMarks(branches, skip, selected).map { mark ->
            Feature.fromGeometry(lngLat(mark.station.at)).also { it.addStringProperty("name", mark.station.name) }
        }
    style.getSourceAs<GeoJsonSource>(BRANCH_STATIONS_SRC)?.setGeoJson(FeatureCollection.fromFeatures(stations))
}

/** Marcadores de estacao a mostrar: so os do ramal selecionado (visao geral e ramal rastreado ficam sem nenhum). */
internal fun selectedStationMarks(
    branches: List<BranchLine>,
    skip: Set<String>,
    selected: String,
): List<BranchMark> = branchStationMarks(branches, skip).filter { it.corridor == selected }

/** Estacao fisica a desenhar e o ramal dono do marcador (define a cor). */
internal data class BranchMark(
    val station: BranchStation,
    val corridor: String,
)

/** Um marcador por estacao fisica (`station_id`): a primeira ocorrencia vale e as de [skip] ficam de fora. */
internal fun branchStationMarks(
    branches: List<BranchLine>,
    skip: Set<String>,
): List<BranchMark> =
    branches
        .flatMap { b -> b.stations.map { BranchMark(it, b.corridor) } }
        .distinctBy { it.station.id }
        .filterNot { it.station.id in skip }
