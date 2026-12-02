package br.malhaviva.feature.trains

import android.content.Context
import android.graphics.Color
import android.util.Log
import android.view.Choreographer
import android.view.Surface
import android.view.TextureView
import com.google.android.filament.Camera
import com.google.android.filament.Colors
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.MaterialInstance
import com.google.android.filament.SwapChain
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.DisplayHelper
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.Gltfio
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import org.maplibre.android.maps.MapLibreMap
import java.nio.ByteBuffer
import kotlin.math.cos
import kotlin.math.sin

private const val MODEL = "models/vagao_provisorio.glb"
private const val BODY_MATERIAL = "body"
private const val SUN_LUX = 50_000f
private const val AMBIENT = 22_000f
private const val TAG = "MV3D"
private val SUN_DIR = floatArrayOf(0.4f, -1f, -0.3f)
private val SKY = floatArrayOf(0.9f, 0.95f, 1f)

/**
 * Prototipo da etapa 3: cada vagao e um modelo glTF desenhado pelo Filament numa TextureView transparente sobre o
 * MapView. A camera 3D e refeita a cada quadro a partir da camera do mapa ([camPose]); o mapa nao sabe do overlay.
 */
internal class TrainModelOverlay(
    context: Context,
) : Choreographer.FrameCallback {
    val view = TextureView(context)
    var map: MapLibreMap? = null

    private val engine = Gltfio.init().let { Engine.create() }
    private val renderer = engine.createRenderer()
    private val scene = engine.createScene()
    private val camera = engine.createCamera(EntityManager.get().create())
    private val filamentView = engine.createView()
    private val uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK)
    private val displayHelper = DisplayHelper(context)
    private val loader = AssetLoader(engine, UbershaderProvider(engine), EntityManager.get())
    private val resources = ResourceLoader(engine)
    private val glb =
        context.assets
            .open(MODEL)
            .use { it.readBytes() }
            .toDirectBuffer()
    private val sun = EntityManager.get().create()
    private val cars = ArrayList<Car>()
    private var wanted: List<Pair<CarPose, String>> = emptyList()
    private var swapChain: SwapChain? = null

    /** A tela converte linear para sRGB; sem isso a cor do vagao vai crua (ja em sRGB). */
    private var srgbOut = false

    init {
        filamentView.scene = scene
        filamentView.camera = camera
        filamentView.blendMode = View.BlendMode.TRANSLUCENT
        // com pos-processamento a TextureView sai opaca (cobre o mapa) e, no SwiftShader, os shaders nem compilam;
        // sem ele nao ha tonemapping nem gama: a luz e calibrada para a saida crua e a cor vai em sRGB ([paint])
        filamentView.isPostProcessingEnabled = false
        renderer.clearOptions = renderer.clearOptions.apply { clear = true }
        LightManager
            .Builder(LightManager.Type.SUN)
            .intensity(SUN_LUX)
            .direction(SUN_DIR[0], SUN_DIR[1], SUN_DIR[2])
            .castShadows(false)
            .build(engine, sun)
        scene.addEntity(sun)
        scene.indirectLight =
            IndirectLight
                .Builder()
                .irradiance(1, SKY)
                .intensity(AMBIENT)
                .build(engine)
        uiHelper.isOpaque = false
        uiHelper.renderCallback = SurfaceCallback()
        uiHelper.attachTo(view)
    }

    /** Vagoes a desenhar (pose e cor de cada um); vale a partir do proximo quadro. */
    fun show(cars: List<Pair<CarPose, String>>) {
        wanted = cars
    }

    fun start() = Choreographer.getInstance().postFrameCallback(this)

    fun stop() = Choreographer.getInstance().removeFrameCallback(this)

    fun destroy() {
        stop()
        uiHelper.detach()
        cars.forEach { loader.destroyAsset(it.asset) }
        loader.destroy()
        resources.destroy()
        scene.indirectLight?.let(engine::destroyIndirectLight)
        engine.destroyEntity(sun)
        engine.destroyRenderer(renderer)
        engine.destroyView(filamentView)
        engine.destroyScene(scene)
        engine.destroyCameraComponent(camera.entity)
        engine.destroy()
    }

    override fun doFrame(frameTimeNanos: Long) {
        Choreographer.getInstance().postFrameCallback(this)
        val m = map
        val chain = swapChain?.takeIf { view.width > 0 && view.height > 0 }
        val cp = m?.cameraPosition
        val target = cp?.target
        if (m == null || chain == null || target == null) return
        val cam = MapCam(target.latitude, target.longitude, cp.zoom, cp.tilt, cp.bearing)
        // zoom do MapLibre conta em px logicos (dp); o resto da conta so usa proporcoes
        val pose =
            camPose(
                cam,
                view.height /
                    view.resources.displayMetrics.density
                        .toDouble(),
            )
        val aspect = view.width.toDouble() / view.height
        camera.setProjection(MAP_FOV_DEG, aspect, pose.near, pose.far, Camera.Fov.VERTICAL)
        camera.lookAt(pose.eye.x, pose.eye.y, pose.eye.z, 0.0, 0.0, 0.0, pose.up.x, pose.up.y, pose.up.z)
        place(cam)
        if (renderer.beginFrame(chain, frameTimeNanos)) {
            renderer.render(filamentView)
            renderer.endFrame()
        }
    }

    private fun place(cam: MapCam) {
        while (cars.size < wanted.size) cars += loadCar()
        val tm = engine.transformManager
        cars.forEachIndexed { i, car ->
            val want = wanted.getOrNull(i)
            if (want == null) {
                if (car.inScene) scene.removeEntities(car.asset.entities)
                car.inScene = false
                return@forEachIndexed
            }
            if (!car.inScene) scene.addEntities(car.asset.entities)
            car.inScene = true
            if (car.color != want.second) paint(car, want.second)
            val at = localMeters(cam, want.first.center)
            tm.setTransform(tm.getInstance(car.asset.root), carMatrix(at, want.first.bearingDeg))
        }
    }

    private fun loadCar(): Car {
        val asset = requireNotNull(loader.createAsset(glb.rewind() as ByteBuffer)) { "modelo $MODEL invalido" }
        resources.loadResources(asset)
        asset.releaseSourceData()
        return Car(asset, asset.instance.materialInstances.filter { it.name == BODY_MATERIAL })
    }

    private fun paint(
        car: Car,
        hex: String,
    ) {
        val c = Color.valueOf(Color.parseColor(hex))
        val srgb = floatArrayOf(c.red(), c.green(), c.blue())
        val rgb = if (srgbOut) Colors.toLinear(Colors.RgbType.SRGB, srgb, null) else srgb
        car.body.forEach { it.setParameter("baseColorFactor", rgb[0], rgb[1], rgb[2], 1f) }
        car.color = hex
    }

    private inner class SurfaceCallback : UiHelper.RendererCallback {
        override fun onNativeWindowChanged(surface: Surface) {
            swapChain?.let(engine::destroySwapChain)
            srgbOut = SwapChain.isSRGBSwapChainSupported(engine)
            val flags = uiHelper.swapChainFlags or if (srgbOut) SwapChain.CONFIG_SRGB_COLORSPACE else 0
            swapChain = engine.createSwapChain(surface, flags)
            cars.forEach { it.color = null }
            view.display?.let { displayHelper.attach(renderer, it) }
        }

        override fun onDetachedFromSurface() {
            displayHelper.detach()
            swapChain?.let {
                engine.destroySwapChain(it)
                engine.flushAndWait()
            }
            swapChain = null
        }

        override fun onResized(
            width: Int,
            height: Int,
        ) {
            filamentView.viewport = Viewport(0, 0, width, height)
        }
    }

    private class Car(
        val asset: FilamentAsset,
        val body: List<MaterialInstance>,
    ) {
        var color: String? = null
        var inScene = false
    }
}

/** Vagao no ponto [at], girado no eixo vertical para a frente (-Z do modelo) apontar para [bearingDeg]. */
private fun carMatrix(
    at: Vec3,
    bearingDeg: Double,
): FloatArray {
    val t = Math.toRadians(-bearingDeg)
    val c = cos(t).toFloat()
    val s = sin(t).toFloat()
    return floatArrayOf(c, 0f, -s, 0f, 0f, 1f, 0f, 0f, s, 0f, c, 0f, at.x.toFloat(), at.y.toFloat(), at.z.toFloat(), 1f)
}

private fun ByteArray.toDirectBuffer(): ByteBuffer = ByteBuffer.allocateDirect(size).put(this).also { it.flip() }

/** Overlay 3D, ou nulo se o aparelho nao roda o Filament (o mapa volta para os vagoes extrudados). */
internal fun createTrainOverlay(context: Context): TrainModelOverlay? =
    runCatching { TrainModelOverlay(context) }
        .onFailure { Log.w(TAG, "overlay 3D indisponivel, usando extrusao", it) }
        .getOrNull()
