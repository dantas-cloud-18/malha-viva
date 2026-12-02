package br.malhaviva.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.malhaviva.core.data.net.ApiBaseUrlStore
import br.malhaviva.core.data.net.HealthProbe
import br.malhaviva.feature.auth.AuthEntry
import br.malhaviva.feature.auth.AuthFlows
import br.malhaviva.feature.auth.AuthIntent
import br.malhaviva.feature.auth.AuthScreen
import br.malhaviva.feature.auth.AuthViewModel
import br.malhaviva.feature.auth.SessionState
import br.malhaviva.feature.tracking.TrackingScreen
import br.malhaviva.feature.tracking.TrackingViewModel
import br.malhaviva.feature.trains.TrainsScreen
import br.malhaviva.feature.trains.TrainsViewModel
import kotlinx.coroutines.flow.StateFlow

private enum class Tab(
    val label: String,
) {
    Trains("Trens"),
    Trip("Viagem"),
    Account("Conta"),

    /** Catalogo do design system: so existe em builds de debug. */
    Catalog("Catálogo"),
}

private val TABS = Tab.entries.filter { it != Tab.Catalog || BuildConfig.DEBUG }

// Telas que so existem com sessao: se a sessao cair por outro caminho, o fluxo de conta volta ao login.
private val SESSION_SCREENS =
    setOf(AuthScreen.Devices, AuthScreen.Contacts, AuthScreen.Privacy, AuthScreen.Totp)

/** Raiz da navegacao: sem sessao, o fluxo de conta; com sessao, as abas Trens, Viagem e Conta. */
@Suppress("LongParameterList")
@Composable
fun AppRoot(
    sessionState: StateFlow<SessionState>,
    auth: AuthViewModel,
    flows: AuthFlows,
    tracking: TrackingViewModel,
    trains: TrainsViewModel,
    server: ApiBaseUrlStore,
    health: HealthProbe,
) {
    val session by sessionState.collectAsState()
    var showDiagnostics by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(Tab.Trains.ordinal) }
    LaunchedEffect(session) {
        if (session == SessionState.LoggedOut && auth.state.value.screen in SESSION_SCREENS) {
            auth.act(AuthIntent.SessionLost)
        }
    }
    // A tela de diagnostico ENTRA NO LUGAR do conteudo (nao por cima): a tela sensivel que estava por baixo sai da
    // composicao e solta o FLAG_SECURE, para o print e o "Copiar diagnostico" funcionarem.
    if (showDiagnostics) {
        DiagnosticsScreen(server, health) { showDiagnostics = false }
    } else if (session == SessionState.LoggedIn) {
        MainShell(auth, flows, tracking, trains, selectedTab, { selectedTab = it }) { showDiagnostics = true }
    } else {
        AuthEntry(auth, flows, Modifier.systemBarsPadding(), onTitleLongPress = { showDiagnostics = true })
    }
}

@Suppress("LongParameterList")
@Composable
private fun MainShell(
    auth: AuthViewModel,
    flows: AuthFlows,
    tracking: TrackingViewModel,
    trains: TrainsViewModel,
    selected: Int,
    onSelect: (Int) -> Unit,
    onDiagnostics: () -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar {
                TABS.forEach { tab ->
                    NavigationBarItem(
                        selected = selected == tab.ordinal,
                        onClick = { onSelect(tab.ordinal) },
                        icon = {},
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (Tab.entries[selected]) {
                Tab.Trains -> TrainsScreen(trains, Modifier.statusBarsPadding())
                Tab.Trip -> TrackingScreen(tracking, Modifier.statusBarsPadding())
                Tab.Account -> AccountTab(auth, flows, onDiagnostics)
                Tab.Catalog -> CatalogScreen()
            }
        }
    }
}

/** Conta, com a linha "Diagnostico" no fim so em builds de teste (debug); no release so o toque longo no titulo. */
@Composable
private fun AccountTab(
    auth: AuthViewModel,
    flows: AuthFlows,
    onDiagnostics: () -> Unit,
) {
    Column(Modifier.statusBarsPadding()) {
        Box(Modifier.weight(1f)) {
            AuthEntry(auth, flows, Modifier, onTitleLongPress = onDiagnostics)
        }
        if (BuildConfig.DEBUG) {
            TextButton(onDiagnostics, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.diag_entry))
            }
        }
    }
}
