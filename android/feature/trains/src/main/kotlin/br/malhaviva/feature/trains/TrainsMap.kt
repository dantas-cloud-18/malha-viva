package br.malhaviva.feature.trains

import android.content.Context
import android.provider.Settings
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.isActive
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.visibility

private const val CAMERA_EVERY_NS = 1_000_000_000L
private const val SOURCE_EVERY_NS = 66_000_000L
private const val NS_PER_MS = 1_000_000L

/** Mapa vetorial inclinado com a linha, as estacoes e cada trem em volume, deslizando entre as amostras. */
@Composable
internal fun TrainsMap(
    line: LineNetwork,
    views: List<TrainView>,
    direction: Direction,
    modifier: Modifier = Modifier,
) {
    val path = remember(line) { line.path() }
    if (path.size < 2) {
        Text(stringResource(R.string.trains_map_unavailable), modifier)
        return
    }
    val context = LocalContext.current
    val mapView = rememberMapView(context)
    val overlay = rememberTrainOverlay(context)
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var follow by remember { mutableStateOf(true) }
    LaunchedEffect(mapView, line) {
        mapView.getMapAsync { m ->
            m.addOnCameraMoveStartedListener { reason ->
                // gesto do usuario solta a camera; "Seguir trem" volta a prender
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) follow = false
            }
            m.setStyle(Style.Builder().fromUri(STYLE_URL)) { s ->
                addLineLayers(s, line, path)
                hideBuildings3d(s)
                // com o modelo 3D, a extrusao fica so como plano B
                if (overlay != null) s.getLayer(CARS_LAYER)?.setProperties(visibility(Property.NONE))
                overlay?.map = m
                fitLine(m, path)
                map = m
                style = s
            }
        }
    }
    val m = map
    val s = style
    if (m != null && s != null) AnimateTrains(LoadedMap(m, s, overlay), line, views, direction, follow)
    Box(modifier) {
        // o overlay nao trata toque: o FrameLayout entrega os gestos ao mapa embaixo
        AndroidView(factory = {
            FrameLayout(it).apply { addView(mapView) }.also { f ->
                overlay?.let { o -> f.addView(o.view) }
            }
        })
        CameraToggle(
            follow = follow,
            onFollow = { follow = true },
            onOverview = {
                follow = false
                map?.let { fitLine(it, path) }
            },
            // canto esquerdo: o direito e da bussola do MapLibre quando o mapa gira
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
        )
    }
}

/** Mapa com o estilo ja carregado (camadas da linha prontas) e, se houver, o overlay dos vagoes 3D. */
private class LoadedMap(
    val map: MapLibreMap,
    val style: Style,
    val overlay: TrainModelOverlay?,
)

/** Laco por quadro: suaviza as posicoes ([smoothTrains]), redesenha quando algo andou e move a camera a cada 1 s. */
@Composable
private fun AnimateTrains(
    loaded: LoadedMap,
    line: LineNetwork,
    views: List<TrainView>,
    direction: Direction,
    follow: Boolean,
) {
    val context = LocalContext.current
    val reduced = remember(context) { reducedMotion(context) }
    val latest by rememberUpdatedState(views)
    val following by rememberUpdatedState(follow)
    val (map, style) = loaded.map to loaded.style
    LaunchedEffect(style, direction) {
        var shown = emptyMap<String, Double>()
        var drawn = emptyMap<String, Double>()
        var lastNs = 0L
        var lastCameraNs = 0L
        var lastSourceNs = 0L
        while (isActive) {
            withFrameNanos { now ->
                val dtMs = if (lastNs == 0L) 0L else (now - lastNs) / NS_PER_MS
                lastNs = now
                shown = smoothTrains(shown, latest, direction, dtMs, reduced)
                if (moved(drawn, shown)) {
                    // a fonte GeoJSON custa reprocessar no MapLibre: ate ~15 Hz; o overlay 3D segue a cada quadro
                    if (drawn.keys != shown.keys || now - lastSourceNs >= SOURCE_EVERY_NS) {
                        drawTrains(style, line, latest, shown, direction)
                        lastSourceNs = now
                        drawn = shown
                    }
                    loaded.overlay?.show(
                        latest.flatMap { v ->
                            shown[v.id]
                                ?.let { a ->
                                    trainCarPoses(line, a, direction).map { it to trainColor(v) }
                                }.orEmpty()
                        },
                    )
                }
                val first = shown.values.firstOrNull()
                if (following && first != null && now - lastCameraNs >= CAMERA_EVERY_NS) {
                    lastCameraNs = now
                    followTrain(map, line, first, direction, reduced)
                }
            }
        }
    }
}

@Composable
private fun CameraToggle(
    follow: Boolean,
    onFollow: () -> Unit,
    onOverview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier) {
        FilterChip(selected = follow, onClick = onFollow, label = { Text(stringResource(R.string.trains_map_follow)) })
        FilterChip(
            selected = !follow,
            onClick = onOverview,
            label = { Text(stringResource(R.string.trains_map_overview)) },
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/** MapView preso ao ciclo de vida da tela; destruido quando o mapa sai da composicao. */
@Composable
private fun rememberMapView(context: Context): MapView {
    val mapView =
        remember(context) {
            MapLibre.getInstance(context)
            MapView(context).also { it.onCreate(null) }
        }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, mapView) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> mapView.onStart()
                    Lifecycle.Event.ON_RESUME -> mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                    Lifecycle.Event.ON_STOP -> mapView.onStop()
                    else -> Unit
                }
            }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }
    return mapView
}

/** Overlay 3D preso ao ciclo de vida da tela (desenha so com a tela visivel); nulo se o Filament nao rodar. */
@Composable
private fun rememberTrainOverlay(context: Context): TrainModelOverlay? {
    val overlay = remember(context) { createTrainOverlay(context) } ?: return null
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, overlay) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) overlay.start()
                if (event == Lifecycle.Event.ON_PAUSE) overlay.stop()
            }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            overlay.destroy()
        }
    }
    return overlay
}

/**
 * Esconde os predios 3D do estilo: eram o maior custo do mapa (num Snapdragon 625, de 6-10 para 22-30 fps no
 * trecho denso) e, sem profundidade compartilhada, nao escondiam o trem do overlay. O trem segue em 3D.
 */
private fun hideBuildings3d(style: Style) {
    style.layers
        .filter { it is FillExtrusionLayer && it.id != CARS_LAYER }
        .forEach { it.setProperties(visibility(Property.NONE)) }
}

private fun reducedMotion(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
