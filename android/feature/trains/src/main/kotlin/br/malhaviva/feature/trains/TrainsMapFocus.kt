package br.malhaviva.feature.trains

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style

/** Troca de ramal sem reinicio: avisa [onFocus] para a camera ir ao ramal escolhido (null = o rastreado). */
@Composable
internal fun FocusRamal(
    map: MapLibreMap?,
    style: Style?,
    selected: String,
    branch: BranchLine?,
    onFocus: (MapLibreMap, BranchLine?) -> Unit,
) {
    LaunchedEffect(map, style, selected) {
        val m = map ?: return@LaunchedEffect
        if (style == null || (selected != RamalPalettes.TRACKED_CORRIDOR && branch == null)) return@LaunchedEffect
        onFocus(m, branch)
    }
}

/** Enquadra o ramal escolhido (null = o rastreado); devolve se a camera deve voltar a seguir o trem. */
internal fun focusCamera(
    map: MapLibreMap,
    branch: BranchLine?,
    path: List<LatLon>,
): Boolean {
    if (branch == null) fitLine(map, path) else fitBranch(map, branch)
    return branch == null
}
