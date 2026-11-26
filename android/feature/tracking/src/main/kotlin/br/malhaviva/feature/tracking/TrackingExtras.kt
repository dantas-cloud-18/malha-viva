package br.malhaviva.feature.tracking

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import br.malhaviva.core.designsystem.MalhaVivaSpacing
import kotlinx.coroutines.delay

private const val TICK_MS = 1_000L

/** Diagnostico honesto da viagem: o que o aparelho recebeu de fato, sem esconder sinal ruim. */
@Composable
internal fun TripDiagnosticsPanel(modifier: Modifier = Modifier) {
    val diagnostics by TrackingBridge.diagnostics.collectAsState()
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(TICK_MS)
        }
    }
    val view = diagnostics.toView(nowMs)
    Column(modifier.padding(horizontal = MalhaVivaSpacing.l, vertical = MalhaVivaSpacing.s)) {
        Text(
            text =
                view.goodAgeSec?.let { stringResource(R.string.tracking_diag_good_age, it) }
                    ?: stringResource(R.string.tracking_diag_no_good),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text =
                view.accuracyM?.let { stringResource(R.string.tracking_diag_accuracy, it) }
                    ?: stringResource(R.string.tracking_diag_no_accuracy),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = stringResource(R.string.tracking_diag_queue, view.queuedBatches),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/**
 * Aviso de economia de bateria. Abre a lista de ajustes (nao o dialogo direto, por politica do Play) e
 * nunca bloqueia a viagem.
 */
@Composable
internal fun BatteryOptimizationOffer(
    state: TrackingState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh++ }
    val ignoring = remember(state, refresh) { context.isIgnoringBatteryOptimizations() }
    if (!shouldOfferBatteryExemption(state, ignoring)) return
    Column(modifier.padding(horizontal = MalhaVivaSpacing.l, vertical = MalhaVivaSpacing.s)) {
        Text(stringResource(R.string.tracking_battery_message), style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(
            onClick = { launcher.launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) },
        ) { Text(stringResource(R.string.tracking_battery_action)) }
    }
}
