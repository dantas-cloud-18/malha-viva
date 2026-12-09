package br.malhaviva.feature.trains

import android.content.Context
import android.provider.Settings
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import br.malhaviva.core.designsystem.CheckInButton
import br.malhaviva.core.designsystem.EmptyState
import br.malhaviva.core.designsystem.MalhaVivaChip
import kotlinx.coroutines.delay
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
@Suppress("LongMethod", "LongParameterList")
@Composable
internal fun TrainsMap(
    line: LineNetwork,
    views: List<TrainView>,
    direction: Direction,
    modifier: Modifier = Modifier,
    branches: List<BranchLine> = emptyList(),
    selected: String = RamalPalettes.TRACKED_CORRIDOR,
    onMapUnavailable: () -> Unit = {},
) {
    val path = remember(line) { line.path() }
    if (path.size < 2) {
        Text(stringResource(R.string.trains_map_unavailable), modifier)
        return
    }
    val context = LocalContext.current
    val mapView = rememberMapView(context)
    val overlay = rememberTrainOverlay(context)
    var rawMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var follow by remember { mutableStateOf(true) }
    var listenerFailed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    val retryGate = remember { RetryGate() }
    val loadStyle: (MapLibreMap) -> Unit = { m ->
        listenerFailed = false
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
    DisposableEffect(mapView) {
        // falha de carga do estilo (sem rede, servidor fora): nunca deixar o quadro vazio
        val listener = MapView.OnDidFailLoadingMapListener { listenerFailed = true }
        mapView.addOnDidFailLoadingMapListener(listener)
        onDispose { mapView.removeOnDidFailLoadingMapListener(listener) }
    }
    LaunchedEffect(mapView, line) {
        mapView.getMapAsync { m ->
            m.addOnCameraMoveStartedListener { reason ->
                // gesto do usuario solta a camera; "Seguir trem" volta a prender
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) follow = false
            }
            rawMap = m
            loadStyle(m)
        }
    }
    // tempo limite: se o estilo nao carregar em MAP_LOAD_TIMEOUT_MS, conta como falha (reinicia a cada "Tentar agora")
    var timedOut by remember { mutableStateOf(false) }
    LaunchedEffect(line, attempt) {
        timedOut = false
        delay(MAP_LOAD_TIMEOUT_MS)
        timedOut = true
    }
    val failed = mapFailed(style != null, listenerFailed, if (timedOut) MAP_LOAD_TIMEOUT_MS else 0L)
    DrawBranches(style, line, branches, selected, extrudedCars = overlay == null)
    val selectedBranch = branches.firstOrNull { it.corridor == selected }
    FocusRamal(map, style, selected, selectedBranch) { m, branch ->
        follow = focusCamera(m, branch, path)
    }
    val m = map
    val s = style
    if (m != null && s != null) AnimateTrains(LoadedMap(m, s, overlay), line, views, direction, follow, selected)
    Box(modifier) {
        // o overlay nao trata toque: o FrameLayout entrega os gestos ao mapa embaixo
        AndroidView(factory = {
            FrameLayout(it).apply { addView(mapView) }.also { f ->
                overlay?.let { o -> f.addView(o.view) }
            }
        })
        if (failed) {
            // o MapView segue composto por tras do erro: o "Tentar agora" recarrega o estilo numa view ainda anexada
            MapOffline(
                onList = onMapUnavailable,
                onRetry = {
                    if (retryGate.tryAcquire()) {
                        attempt++
                        rawMap?.let(loadStyle)
                    }
                },
                modifier = Modifier.matchParentSize().background(MaterialTheme.colorScheme.surface),
            )
        }
        if (!failed) {
            CameraToggle(
                follow = follow,
                showFollow = trackedActive(selected),
                onFollow = { follow = true },
                onOverview = {
                    follow = false
                    map?.let { focusCamera(it, selectedBranch, path) }
                },
                // canto esquerdo: o direito e da bussola do MapLibre quando o mapa gira
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            )
        }
    }
}

/** Erro do mapa (E3): no lugar do quadro vazio, com saida para a lista e "Tentar agora" (1 clique por 3 s). */
@Composable
private fun MapOffline(
    onList: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        title = stringResource(R.string.trains_map_offline_title),
        message = stringResource(R.string.trains_map_offline_message),
        modifier = modifier,
        action = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CheckInButton(stringResource(R.string.trains_map_offline_action), onList)
                TextButton(onRetry, Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.trains_map_offline_retry))
                }
            }
        },
    )
}

/** Mapa com o estilo ja carregado (camadas da linha prontas) e, se houver, o overlay dos vagoes 3D. */
private class LoadedMap(
    val map: MapLibreMap,
    val style: Style,
    val overlay: TrainModelOverlay?,
)

/** Demais ramais chegam depois da linha rastreada e de forma independente; as camadas ja existem no estilo. */
@Composable
private fun DrawBranches(
    style: Style?,
    line: LineNetwork,
    branches: List<BranchLine>,
    selected: String,
    extrudedCars: Boolean,
) {
    LaunchedEffect(style, branches, selected, extrudedCars) {
        style?.let {
            drawBranches(it, branches, line.stations.mapTo(HashSet()) { st -> st.id }, selected)
            applySelection(it, selected, extrudedCars)
        }
    }
}

/** Laco por quadro: suaviza as posicoes ([smoothTrains]), redesenha quando algo andou e move a camera a cada 1 s. */
@Suppress("LongParameterList")
@Composable
private fun AnimateTrains(
    loaded: LoadedMap,
    line: LineNetwork,
    views: List<TrainView>,
    direction: Direction,
    follow: Boolean,
    selected: String,
) {
    val context = LocalContext.current
    val reduced = remember(context) { reducedMotion(context) }
    val latest by rememberUpdatedState(views)
    val following by rememberUpdatedState(follow)
    val (map, style) = loaded.map to loaded.style
    // ao trocar de ramal a suavizacao recomeca do zero: sinais anteriores nao vazam para o novo tracado
    LaunchedEffect(style, direction, selected) {
        // reinicio do zero: sem isto, um trem ja expirado continuaria desenhado ate chegar outro
        clearTrains({ emptySource(style, it) }, { loaded.overlay?.show(emptyList()) })
        // sem rastreio no ramal selecionado nao ha o que animar
        if (!trackedActive(selected)) return@LaunchedEffect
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
                    loaded.overlay?.show(overlayCars(selected, line, latest, shown, direction))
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
    showFollow: Boolean,
    onFollow: () -> Unit,
    onOverview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier) {
        // fundos opacos: o rotulo do mapa (ex.: BR-493) nao passa por baixo do botao
        if (showFollow) {
            MalhaVivaChip(selected = follow, onClick = onFollow, label = stringResource(R.string.trains_map_follow))
        }
        MalhaVivaChip(
            selected = !follow,
            onClick = onOverview,
            label = stringResource(R.string.trains_map_overview),
            modifier = Modifier.padding(start = if (showFollow) 8.dp else 0.dp),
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
