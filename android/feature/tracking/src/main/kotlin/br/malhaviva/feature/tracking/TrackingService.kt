package br.malhaviva.feature.tracking

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import br.malhaviva.core.domain.checkin.GeoPoint
import br.malhaviva.core.domain.checkin.Reading
import br.malhaviva.core.domain.sampling.SampleBatch
import br.malhaviva.core.domain.sampling.SamplingPolicy
import br.malhaviva.core.domain.tracking.Route
import br.malhaviva.core.domain.tracking.TrackPolicy
import br.malhaviva.feature.tracking.net.RetryQueue
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Servico em primeiro plano (tipo location) que coleta posicoes durante a viagem.
 * START_NOT_STICKY: se o sistema matar o processo, nada reinicia sozinho (o usuario precisa ativar de novo).
 */
class TrackingService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var client: FusedLocationProviderClient
    private var pipeline: TripPipeline? = null
    private var intervalMs = SamplingPolicy.NEAR_INTERVAL_MS
    private var lastStatus = TripStatus.Waiting
    private var consentWatch: Job? = null
    private var liveUpload: Job? = null
    private var gpsWatchdog: Job? = null

    @Volatile private var lastFixMs = 0L

    // lotes saem na ordem em que foram montados (o seq so cresce; o servidor descarta seq repetido ou menor)
    private val uploadLock = Mutex()
    private val retry by lazy {
        RetryQueue(
            TrackingEnvironment.uploader,
            diagnostics = TrackingEnvironment.diagnostics,
        )
    }

    /** Envia na ordem do lock; falha fica na fila de reenvio (so em memoria, ate 9 min). */
    private val sendQueued: suspend (List<SampleBatch>) -> Unit = { batches ->
        uploadLock.withLock { retry.send(batches) }
        TrackingBridge.updateDiagnostics { it.copy(queuedBatches = retry.size) }
    }

    private val wakeLock by lazy { TripWakeLock(this) }

    private val mainHandler = Handler(Looper.getMainLooper())

    private val callback =
        object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                lastFixMs = System.currentTimeMillis()
                result.locations.forEach(::onLocation)
            }
        }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        client = LocationServices.getFusedLocationProviderClient(this)
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        when {
            intent?.action == ACTION_STOP -> finish(StopCause.UserStopped)
            pipeline == null -> begin()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        if (pipeline != null) client.removeLocationUpdates(callback)
        wakeLock.release()
        pipeline = null
        gpsWatchdog?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun begin() {
        startForegroundWithNotification()
        val route = TrackingEnvironment.routeProvider.current()
        when {
            !TrackingEnvironment.consent.granted.value -> abort(StopCause.ConsentRevoked)
            route == null -> abort(StopCause.NoRoute)
            !hasFineLocation() -> abort(StopCause.PermissionDenied)
            else -> startTrip(route)
        }
    }

    private fun startTrip(route: Route) {
        val now = System.currentTimeMillis()
        pipeline = TripPipeline(route, now)
        intervalMs = SamplingPolicy.NEAR_INTERVAL_MS
        lastFixMs = now
        lastStatus = TripStatus.Waiting
        wakeLock.acquire()
        if (requestUpdates()) {
            TrackingBridge.publish(ServiceEvent.Started(now))
            // Consentimento revogado no meio da viagem: encerra e descarta o que ainda nao foi enviado.
            consentWatch =
                scope.launch {
                    TrackingEnvironment.consent.granted.first { !it }
                    mainHandler.post { finish(StopCause.ConsentRevoked) }
                }
            liveUpload =
                scope.launch {
                    while (isActive) {
                        delay(SamplingPolicy.LIVE_UPLOAD_INTERVAL_MS)
                        mainHandler.post {
                            val batches = pipeline?.drain().orEmpty()
                            // lote pendente de falha anterior tambem tenta de novo, mesmo sem lote novo
                            if (batches.isNotEmpty() || retry.size > 0) scope.launch { sendQueued(batches) }
                        }
                    }
                }
            gpsWatchdog =
                scope.launchGpsWatchdog(lastFixAt = { lastFixMs }) {
                    mainHandler.post { if (pipeline != null) requestUpdates() }
                }
        } else {
            abort(StopCause.PermissionDenied)
        }
    }

    private fun abort(cause: StopCause) {
        pipeline = null
        wakeLock.release()
        consentWatch?.cancel()
        liveUpload?.cancel()
        gpsWatchdog?.cancel()
        TrackingBridge.publish(ServiceEvent.Stopped(cause))
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun onLocation(location: Location) {
        val current = pipeline
        if (current == null || location.isMockLocation()) return
        val reading = location.toReading()
        val step = current.onReading(reading, batteryLow())
        val nowMs = System.currentTimeMillis()
        val good = reading.accuracyM <= TrackPolicy.MAX_ACCURACY_M
        TrackingBridge.updateDiagnostics {
            it.copy(lastGoodAtMs = if (good) nowMs else it.lastGoodAtMs, lastAccuracyM = reading.accuracyM)
        }
        val status = if (step.paused) TripStatus.Paused else TripStatus.Sending
        if (status != lastStatus) {
            lastStatus = status
            TrackingBridge.publish(ServiceEvent.Status(status))
        }
        if (step.stop != null) {
            finish(step.stop.toCause())
        } else if (step.nextIntervalMs != intervalMs) {
            intervalMs = step.nextIntervalMs
            requestUpdates()
        }
    }

    private fun finish(cause: StopCause) {
        val current = pipeline
        if (current == null) {
            stopSelf()
            return
        }
        pipeline = null
        wakeLock.release()
        consentWatch?.cancel()
        liveUpload?.cancel()
        gpsWatchdog?.cancel()
        client.removeLocationUpdates(callback)
        TrackingBridge.publish(ServiceEvent.Stopped(cause))
        // Sem consentimento nada sai do aparelho: o lote pendente e descartado.
        if (cause == StopCause.ConsentRevoked) retry.clear()
        val batches = if (cause == StopCause.ConsentRevoked) emptyList() else current.finish()
        // o servico fica em primeiro plano ate o envio terminar; sobra de falha tenta de novo algumas vezes
        scope.launch {
            sendQueued(batches)
            repeat(FINAL_RETRIES) {
                if (retry.size == 0) return@repeat
                delay(FINAL_RETRY_DELAY_MS)
                sendQueued(emptyList())
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestUpdates(): Boolean {
        val request = locationRequestParams(intervalMs).toLocationRequest()
        return try {
            client.requestLocationUpdates(request, callback, Looper.getMainLooper())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    companion object {
        private const val FINAL_RETRIES = 3
        private const val FINAL_RETRY_DELAY_MS = 5_000L

        fun start(context: Context) {
            context.startForegroundService(Intent(context, TrackingService::class.java))
        }

        fun stop(context: Context) {
            context.startService(Intent(context, TrackingService::class.java).setAction(ACTION_STOP))
        }
    }
}

/** Amostra de localizacao simulada nao entra: API 31+ usa isMock; antes, isFromMockProvider. */
internal fun Location.isMockLocation(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        isMock
    } else {
        @Suppress("DEPRECATION")
        isFromMockProvider
    }

internal fun Location.toReading(): Reading =
    Reading(
        point = GeoPoint(latitude, longitude),
        accuracyM = if (hasAccuracy()) accuracy else Float.MAX_VALUE,
        speedKmh = if (hasSpeed()) speed * TrackPolicy.KMH_TO_MS.toFloat() else 0f,
        timeMs = time,
        bearingDeg = if (hasBearing()) bearing else null,
    )
