@file:Suppress("TooManyFunctions")

package br.malhaviva.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import br.malhaviva.core.data.net.ApiBaseUrlStore
import br.malhaviva.core.data.net.HealthProbe
import br.malhaviva.core.data.net.describe
import br.malhaviva.core.designsystem.MalhaVivaSpacing
import br.malhaviva.core.designsystem.MalhaVivaTheme
import br.malhaviva.feature.tracking.TrackingBridge
import br.malhaviva.feature.tracking.TrackingEnvironment
import br.malhaviva.feature.tracking.net.UploadDiagnosticsSnapshot
import br.malhaviva.feature.tracking.net.UploadOutcome
import br.malhaviva.feature.tracking.net.Verdict
import br.malhaviva.feature.tracking.net.VerdictKind
import br.malhaviva.feature.tracking.net.verdictOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault())

private fun clockText(epochMs: Long): String = CLOCK.format(Instant.ofEpochMilli(epochMs))

private const val TICK_MS = 1_000L
private const val MS_PER_S = 1_000L
private val ACTION_HEIGHT = 56.dp

/**
 * Tela unica de diagnostico (E8, S-037), em tela cheia. Entra no lugar do conteudo (nao por cima), para que uma tela
 * sensivel que estava por baixo saia da composicao e solte o FLAG_SECURE: o print e o "Copiar diagnostico" servem
 * para mandar o estado ao suporte. So mostra idade e precisao, nunca coordenada.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    store: ApiBaseUrlStore,
    health: HealthProbe,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf(health.last) }
    val nowMs by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(TICK_MS)
        }
    }
    LaunchedEffect(Unit) { status = health.check() }
    val snapshot = TrackingEnvironment.diagnostics.snapshot().also { nowMs }
    val trip by TrackingBridge.diagnostics.collectAsState()
    val header =
        diagnosticsHeader(
            BuildConfig.VERSION_NAME,
            BuildConfig.VERSION_CODE,
            store.origin(),
            status.describe(::clockText),
        )
    Scaffold(
        modifier = Modifier.statusBarsPadding(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.diag_title)) },
                navigationIcon = { TextButton(onClose) { Text(stringResource(R.string.diag_back)) } },
            )
        },
        bottomBar = {
            Footer(
                onTest = { scope.launch { status = health.check() } },
                onCopy = { copyReport(context, diagnosticsReport(header, snapshot, nowMs)) },
                onShare = { shareReport(context, diagnosticsReport(header, snapshot, nowMs)) },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(MalhaVivaSpacing.l),
            verticalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.m),
        ) {
            VerdictCard(verdictOf(snapshot, nowMs))
            UploadsCard(snapshot, nowMs)
            QueueCard(snapshot)
            TripCard(trip, nowMs)
            ServerCard(store, status.describe(::clockText))
            DeviceCard(context)
            VersionCard()
            AdvancedSection(store, onClose)
        }
    }
}

@Composable
private fun Card(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = MalhaVivaTheme.colors
    Surface(
        color = colors.surfaceRaised,
        border = BorderStroke(1.dp, colors.outlineSoft),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(MalhaVivaSpacing.l), verticalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.s)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}

@Composable
private fun Line(
    text: String,
    muted: Boolean = false,
    attention: Boolean = false,
) {
    val colors = MalhaVivaTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.s)) {
        if (attention) Text(Tone.WARN.glyph, color = colors.status.delayed, fontWeight = FontWeight.Bold)
        Text(
            text,
            color = if (muted) colors.textMuted else colors.text,
            fontWeight = if (attention) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun VerdictCard(verdict: Verdict) {
    val colors = MalhaVivaTheme.colors
    val tone = verdictTone(verdict.kind)
    val toneColor =
        when (tone) {
            Tone.OK -> colors.status.onTime
            Tone.WARN -> colors.status.delayed
            Tone.ERROR -> colors.status.interrupted
            Tone.MUTED -> colors.status.noSignal
        }
    Card(stringResource(R.string.diag_card_verdict)) {
        Row(horizontalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.s)) {
            // estado por glifo + texto; a cor so reforca (texto sempre na cor de texto)
            Text(
                tone.glyph,
                color = toneColor,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(verdictText(verdict), color = colors.text, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun verdictText(v: Verdict): String =
    when (v.kind) {
        VerdictKind.UNAUTHORIZED -> stringResource(R.string.diag_verdict_unauthorized)
        VerdictKind.OFFLINE -> stringResource(R.string.diag_verdict_offline)
        VerdictKind.RATE_LIMITED -> stringResource(R.string.diag_verdict_rate_limited)
        VerdictKind.QUEUE_WAITING ->
            pluralStringResource(
                R.plurals.diag_verdict_queue,
                v.count.toInt(),
                v.count.toInt(),
            )
        VerdictKind.SENDING_OK -> stringResource(R.string.diag_verdict_ok)
        VerdictKind.NO_ATTEMPT -> stringResource(R.string.diag_verdict_no_attempt)
        VerdictKind.NONE_ACCEPTED -> stringResource(R.string.diag_verdict_none_accepted)
        VerdictKind.STALE -> stringResource(R.string.diag_verdict_stale, v.count)
    }

@Composable
private fun UploadsCard(
    s: UploadDiagnosticsSnapshot,
    nowMs: Long,
) {
    Card(stringResource(R.string.diag_card_uploads)) {
        Line(stringResource(R.string.diag_accepted, s.accepted), muted = s.accepted == 0)
        Line(
            stringResource(R.string.diag_rate_limited, s.rateLimited),
            muted = s.rateLimited == 0,
            attention =
                s.rateLimited > 0,
        )
        Line(
            stringResource(R.string.diag_unauthorized, s.unauthorized),
            muted = s.unauthorized == 0,
            attention =
                s.unauthorized > 0,
        )
        Line(
            stringResource(R.string.diag_server_error, s.serverError),
            muted = s.serverError == 0,
            attention =
                s.serverError > 0,
        )
        Line(
            stringResource(R.string.diag_rejected_other, s.rejectedOther),
            muted = s.rejectedOther == 0,
            attention =
                s.rejectedOther > 0,
        )
        Line(stringResource(R.string.diag_network, s.network), muted = s.network == 0, attention = s.network > 0)
        Line(
            stringResource(R.string.diag_no_session, s.noSession),
            muted = s.noSession == 0,
            attention =
                s.noSession > 0,
        )
        val accepted = s.lastAcceptedAtMs
        Line(
            if (accepted != null) {
                stringResource(R.string.diag_last_accepted, maxOf(0L, (nowMs - accepted) / MS_PER_S))
            } else {
                stringResource(R.string.diag_last_accepted_none)
            },
        )
        val outcome = s.lastOutcome
        Line(
            if (outcome != null) {
                stringResource(R.string.diag_last_outcome, stringResource(outcomeLabelRes(outcome)))
            } else {
                stringResource(R.string.diag_last_outcome_none)
            },
        )
    }
}

/** Rotulo do resultado por `when` (nada de getIdentifier: com shrinkResources o recurso poderia ser removido). */
private fun outcomeLabelRes(outcome: UploadOutcome): Int =
    when (outcome) {
        UploadOutcome.ACCEPTED -> R.string.outcome_accepted
        UploadOutcome.RATE_LIMITED -> R.string.outcome_rate_limited
        UploadOutcome.UNAUTHORIZED -> R.string.outcome_unauthorized
        UploadOutcome.SERVER_ERROR -> R.string.outcome_server_error
        UploadOutcome.REJECTED_OTHER -> R.string.outcome_rejected_other
        UploadOutcome.NETWORK -> R.string.outcome_network
        UploadOutcome.NO_SESSION -> R.string.outcome_no_session
    }

@Composable
private fun QueueCard(s: UploadDiagnosticsSnapshot) {
    Card(stringResource(R.string.diag_card_queue)) {
        Line(
            stringResource(R.string.diag_queue_now, s.queueSize),
            muted = s.queueSize == 0,
            attention = s.queueSize > 0,
        )
        Line(stringResource(R.string.diag_queue_max, s.maxQueueSize), muted = s.maxQueueSize == 0)
        Line(stringResource(R.string.diag_queue_burst, s.lastBurst), muted = s.lastBurst == 0)
        Line(
            stringResource(R.string.diag_queue_expired, s.expiredDropped),
            muted = s.expiredDropped == 0,
            attention =
                s.expiredDropped > 0,
        )
    }
}

@Composable
private fun TripCard(
    trip: br.malhaviva.feature.tracking.TripDiagnostics,
    nowMs: Long,
) {
    Card(stringResource(R.string.diag_card_trip)) {
        val good = trip.lastGoodAtMs
        Line(
            if (good != null) {
                stringResource(R.string.diag_trip_good, maxOf(0L, (nowMs - good) / MS_PER_S))
            } else {
                stringResource(R.string.diag_trip_good_none)
            },
        )
        val accuracy = trip.lastAccuracyM?.takeIf { it.isFinite() && it < Float.MAX_VALUE }
        Line(
            if (accuracy != null) {
                stringResource(R.string.diag_trip_accuracy, Math.round(accuracy))
            } else {
                stringResource(R.string.diag_trip_accuracy_none)
            },
        )
    }
}

@Composable
private fun ServerCard(
    store: ApiBaseUrlStore,
    health: String,
) {
    Card(stringResource(R.string.diag_card_server)) {
        // a URL completa so aparece em build de debug; no release, so se e o padrao ou um endereco salvo a mao
        if (BuildConfig.DEBUG) {
            Line(stringResource(R.string.diag_server_url, store.current()))
        } else {
            Line(stringResource(R.string.diag_server_address, addressKind(store.origin())))
        }
        Line(stringResource(R.string.diag_server_origin, store.origin().name))
        Line(stringResource(R.string.diag_server_health, health))
    }
}

@Composable
private fun DeviceCard(context: Context) {
    val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val batteryFree = power.isIgnoringBatteryOptimizations(context.packageName)
    val background =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    Card(stringResource(R.string.diag_card_device)) {
        Line(stringResource(R.string.diag_device_android, Build.VERSION.RELEASE, Build.MODEL))
        Line(
            stringResource(
                if (batteryFree) R.string.diag_device_battery_free else R.string.diag_device_battery_limited,
            ),
            attention = !batteryFree,
        )
        Line(
            stringResource(if (background) R.string.diag_device_background_yes else R.string.diag_device_background_no),
            attention = !background,
        )
    }
}

@Composable
private fun VersionCard() {
    Card(stringResource(R.string.diag_card_version)) {
        Line(stringResource(R.string.diag_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
    }
}

@Composable
private fun AdvancedSection(
    store: ApiBaseUrlStore,
    onClose: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.s)) {
        TextButton({ open = !open }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.diag_advanced)) }
        if (open) {
            if (BuildConfig.DEBUG) ApiAddressEditor(store, onClose)
            OutlinedButton({ confirmReset = true }, Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.diag_counters_reset))
            }
        }
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.diag_counters_reset_title)) },
            text = { Text(stringResource(R.string.diag_counters_reset_message)) },
            confirmButton = {
                TextButton({
                    TrackingEnvironment.diagnostics.reset()
                    confirmReset = false
                }) { Text(stringResource(R.string.diag_confirm)) }
            },
            dismissButton = { TextButton({ confirmReset = false }) { Text(stringResource(R.string.diag_cancel)) } },
        )
    }
}

/** Troca do endereco da API: so em builds de debug (no release a URL e a origem aparecem sem edicao). */
@Composable
private fun ApiAddressEditor(
    store: ApiBaseUrlStore,
    onClose: () -> Unit,
) {
    var text by remember { mutableStateOf(store.current()) }
    var invalid by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.s)) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                invalid = false
            },
            label = { Text(stringResource(R.string.diag_api_label)) },
            singleLine = true,
            isError = invalid,
            modifier = Modifier.fillMaxWidth(),
        )
        if (invalid) {
            Text(
                stringResource(R.string.diag_api_invalid, "https:// ou http://"),
                color = MaterialTheme.colorScheme.error,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.s)) {
            Button({ if (store.save(text)) onClose() else invalid = true }, Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.diag_api_save))
            }
            OutlinedButton({
                store.reset()
                onClose()
            }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.diag_api_reset)) }
        }
    }
}

@Composable
private fun Footer(
    onTest: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    Surface(
        color = MalhaVivaTheme.colors.surfaceRaised,
        border = BorderStroke(1.dp, MalhaVivaTheme.colors.outlineSoft),
    ) {
        Column(Modifier.padding(MalhaVivaSpacing.l), verticalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.s)) {
            Button(onTest, Modifier.fillMaxWidth().heightIn(min = ACTION_HEIGHT)) {
                Text(stringResource(R.string.diag_action_test))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.s)) {
                OutlinedButton(onCopy, Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.diag_action_copy), textAlign = TextAlign.Center)
                }
                OutlinedButton(onShare, Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.diag_action_share), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

private fun copyReport(
    context: Context,
    text: String,
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.diag_title), text))
    Toast.makeText(context, context.getString(R.string.diag_copied), Toast.LENGTH_SHORT).show()
}

private fun shareReport(
    context: Context,
    text: String,
) {
    val send =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
    context.startActivity(Intent.createChooser(send, context.getString(R.string.diag_share_title)))
}
