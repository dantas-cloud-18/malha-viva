package br.malhaviva.core.designsystem

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val CHIP_BORDER = 1.dp
private val CHIP_BORDER_SELECTED = 1.5.dp

/** Marca do chip selecionado: o estado nunca vai so por cor (a spec S-028 exige borda de 1,5 dp e marca). */
const val CHIP_SELECTED_MARK = "✓"

/**
 * Chip de filtro do design system (E1/S-028): selecionado = fundo `selected` opaco, borda `outline` de 1,5 dp e
 * marca ✓ antes do texto; nao selecionado = fundo `surfaceRaised` opaco e borda `outlineSoft` de 1 dp. Fundos opacos
 * deixam o chip legivel mesmo sobre o mapa. [selectedDescription] e lido pelo leitor de tela no chip selecionado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MalhaVivaChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    selectedDescription: String? = null,
) {
    val colors = MalhaVivaTheme.colors
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = if (selected) ({ Text(CHIP_SELECTED_MARK, fontWeight = FontWeight.Bold) }) else null,
        colors =
            FilterChipDefaults.filterChipColors(
                containerColor = colors.surfaceRaised,
                labelColor = colors.text,
                selectedContainerColor = colors.selected,
                selectedLabelColor = colors.onSelected,
                selectedLeadingIconColor = colors.onSelected,
            ),
        border =
            FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = colors.outlineSoft,
                selectedBorderColor = colors.outline,
                borderWidth = CHIP_BORDER,
                selectedBorderWidth = CHIP_BORDER_SELECTED,
            ),
        modifier =
            if (selected && selectedDescription != null) {
                modifier.semantics { contentDescription = selectedDescription }
            } else {
                modifier
            },
    )
}
