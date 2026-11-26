package br.malhaviva.feature.tracking

import android.content.Context
import android.os.PowerManager
import br.malhaviva.core.domain.sampling.AutoStopPolicy
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val MIN_UPDATE_FLOOR_MS = 1_000L
private const val MS_PER_SECOND = 1_000L
private const val WAKE_LOCK_TAG = "malhaviva:trip"
internal const val GPS_SILENCE_MS = 20_000L
private const val GPS_WATCH_STEP_MS = 5_000L

/** Parametros do pedido de localizacao, separados do tipo do Play Services para poderem ser testados. */
internal data class LocationRequestParams(
    val intervalMs: Long,
    val minUpdateIntervalMs: Long,
    val maxUpdateDelayMs: Long,
    val waitForAccurateLocation: Boolean,
    val minUpdateDistanceM: Float,
)

/** Entrega imediata (sem batching do sistema), sem esperar fix preciso e sem filtro de distancia. */
internal fun locationRequestParams(intervalMs: Long): LocationRequestParams =
    LocationRequestParams(
        intervalMs = intervalMs,
        minUpdateIntervalMs = minOf(intervalMs, maxOf(MIN_UPDATE_FLOOR_MS, intervalMs / 2)),
        maxUpdateDelayMs = 0L,
        waitForAccurateLocation = false,
        minUpdateDistanceM = 0f,
    )

internal fun LocationRequestParams.toLocationRequest(): LocationRequest =
    LocationRequest
        .Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
        .setMinUpdateIntervalMillis(minUpdateIntervalMs)
        .setMaxUpdateDelayMillis(maxUpdateDelayMs)
        .setWaitForAccurateLocation(waitForAccurateLocation)
        .setMinUpdateDistanceMeters(minUpdateDistanceM)
        .build()

/** Aviso de economia de bateria: so antes/durante a viagem e enquanto o app nao esta isento. Nunca bloqueia. */
internal fun shouldOfferBatteryExemption(
    state: TrackingState,
    ignoringOptimizations: Boolean,
): Boolean = !ignoringOptimizations && (state == TrackingState.Off || state is TrackingState.Active)

internal fun Context.isIgnoringBatteryOptimizations(): Boolean =
    getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)

/** Diagnostico da viagem, so em memoria: [lastGoodAtMs] e do ultimo aceito, [lastAccuracyM] do ultimo recebido. */
data class TripDiagnostics(
    val lastGoodAtMs: Long? = null,
    val lastAccuracyM: Float? = null,
    val queuedBatches: Int = 0,
)

internal data class DiagnosticsView(
    val goodAgeSec: Long?,
    val accuracyM: Int?,
    val queuedBatches: Int,
)

internal fun TripDiagnostics.toView(nowMs: Long): DiagnosticsView =
    DiagnosticsView(
        goodAgeSec = lastGoodAtMs?.let { maxOf(0L, (nowMs - it) / MS_PER_SECOND) },
        accuracyM = lastAccuracyM?.takeIf { it.isFinite() && it < Float.MAX_VALUE }?.roundToInt(),
        queuedBatches = queuedBatches,
    )

/** Wake lock parcial da viagem: expira sozinho na duracao maxima, entao nunca fica preso. */
internal class TripWakeLock(
    context: Context,
) {
    private val lock =
        context
            .getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
            .apply { setReferenceCounted(false) }

    fun acquire() = lock.acquire(AutoStopPolicy.MAX_DURATION_MS)

    fun release() {
        if (lock.isHeld) lock.release()
    }
}

/**
 * Vigia de GPS: sem nenhum callback ha [silenceMs] religa o pedido de localizacao ([restart]) e conta o silencio
 * de novo a partir dai. [lastFixAt] devolve o relogio do ultimo callback; [now] e injetavel para teste.
 */
internal fun CoroutineScope.launchGpsWatchdog(
    silenceMs: Long = GPS_SILENCE_MS,
    now: () -> Long = System::currentTimeMillis,
    lastFixAt: () -> Long,
    restart: () -> Unit,
): Job =
    launch {
        var restartedAt = now()
        while (isActive) {
            delay(GPS_WATCH_STEP_MS)
            val t = now()
            if (t - maxOf(lastFixAt(), restartedAt) >= silenceMs) {
                restartedAt = t
                restart()
            }
        }
    }
