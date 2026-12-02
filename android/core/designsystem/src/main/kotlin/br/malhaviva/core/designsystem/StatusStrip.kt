package br.malhaviva.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val STRIP_MIN_HEIGHT = 40.dp
private val STRIP_BORDER = 1.5.dp

/**
 * Faixa de status (E3): fundo `surfaceRaised`, borda `outline`, glifo na cor do estado e texto sempre em `text`.
 * Estado = glifo + texto, nunca so cor. Anuncia mudancas ao leitor de tela.
 */
@Composable
fun StatusStrip(
    text: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MalhaVivaTheme.colors
    Surface(
        color = colors.surfaceRaised,
        border = BorderStroke(STRIP_BORDER, colors.outline),
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            Modifier.heightIn(min = STRIP_MIN_HEIGHT).padding(horizontal = MalhaVivaSpacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.s),
        ) {
            StripBody(text, colors.status.noSignal)
            TextButton(onAction, Modifier.heightIn(min = 48.dp)) { Text(actionLabel) }
        }
    }
}

@Composable
private fun RowScope.StripBody(
    text: String,
    glyphColor: androidx.compose.ui.graphics.Color,
) {
    Text("!", color = glyphColor, fontWeight = FontWeight.Bold)
    Text(
        text,
        color = MalhaVivaTheme.colors.text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.weight(1f),
    )
}
