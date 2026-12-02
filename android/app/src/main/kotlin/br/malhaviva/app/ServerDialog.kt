package br.malhaviva.app

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import br.malhaviva.core.data.net.ApiBaseUrlStore
import br.malhaviva.core.data.net.HealthProbe
import br.malhaviva.core.data.net.describe
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault())

private fun clockText(epochMs: Long): String = CLOCK.format(Instant.ofEpochMilli(epochMs))

/**
 * Entrada oculta do piloto (pressionar e segurar o titulo das telas Entrar, Cadastro ou Conta): troca o servidor
 * da API sem recompilar (vale na proxima requisicao) e mostra o diagnostico: versao, endereco em uso, de onde ele
 * veio e o ultimo /v1/health.
 */
@Composable
fun ServerDialog(
    store: ApiBaseUrlStore,
    health: HealthProbe,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(store.current()) }
    var invalid by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(health.last) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { status = health.check() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Servidor e diagnóstico") },
        text = {
            Column {
                Text("Versão: ${BuildConfig.VERSION_NAME} (código ${BuildConfig.VERSION_CODE})")
                Text("URL em uso: ${store.current()}")
                Text("Origem da URL: ${store.origin().name}")
                Text("Último /v1/health: ${status.describe(::clockText)}")
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        invalid = false
                    },
                    label = { Text("Endereço da API") },
                    singleLine = true,
                    isError = invalid,
                )
                if (invalid) {
                    val rule = if (BuildConfig.DEBUG) "https:// ou http://" else "https://"
                    Text("Endereço inválido: use $rule.", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton({
                if (store.save(text)) onDismiss() else invalid = true
            }) { Text("Salvar") }
        },
        dismissButton = {
            Column {
                TextButton({ scope.launch { status = health.check() } }) { Text("Testar agora") }
                TextButton({
                    store.reset()
                    onDismiss()
                }) { Text("Restaurar padrão") }
                TextButton(onDismiss) { Text("Cancelar") }
            }
        },
    )
}
