package br.malhaviva.feature.trains

import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection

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

internal fun emptySource(
    style: Style,
    source: String,
) {
    style.getSourceAs<GeoJsonSource>(source)?.setGeoJson(FeatureCollection.fromFeatures(emptyList<Feature>()))
}
