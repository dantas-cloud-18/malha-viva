package br.malhaviva.feature.trains

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.malhaviva.core.designsystem.MalhaVivaSpacing
import br.malhaviva.core.designsystem.MalhaVivaTheme

/** Alvo de toque minimo (acessibilidade). */
private val MIN_TOUCH = 48.dp
private val SWATCH = 12.dp
private val SWATCH_DISC = 20.dp
private val ITEM_RADIUS = 12.dp
private val SKELETON_WIDTH = 160.dp

/** Teto da lista vertical: o resto rola, para o mapa abaixo do cartao nao sumir. */
private val VERTICAL_MAX_HEIGHT = 200.dp

/** A partir daqui o texto em fonte grande nao cabe em fila: o seletor vira lista vertical. */
internal const val LARGE_FONT_SCALE = 1.3f

/** Seletor de ramal do cartao do topo (S-053): no lugar do titulo fixo; estado sempre por texto, nao so por cor. */
@Composable
internal fun RamalSelector(
    state: RamalSelectorState,
    onSelect: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        RamalSelectorState.Loading -> RamalSkeleton(modifier)
        RamalSelectorState.Error -> RamalError(onRetry, modifier)
        is RamalSelectorState.Ready -> RamalOptions(state.options, onSelect, modifier)
    }
}

@Composable
private fun RamalOptions(
    options: List<RamalOption>,
    onSelect: (String) -> Unit,
    modifier: Modifier,
) {
    val vertical = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
    val gap = Arrangement.spacedBy(MalhaVivaSpacing.s)
    if (vertical) {
        Column(
            modifier
                .fillMaxWidth()
                .heightIn(max = VERTICAL_MAX_HEIGHT)
                .verticalScroll(rememberScrollState())
                .padding(MalhaVivaSpacing.l),
            verticalArrangement = gap,
        ) {
            options.forEach { RamalItem(it, { onSelect(it.corridor) }, Modifier.fillMaxWidth()) }
        }
    } else {
        Row(
            modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(MalhaVivaSpacing.l),
            horizontalArrangement = gap,
        ) {
            options.forEach { RamalItem(it, { onSelect(it.corridor) }) }
        }
    }
}

@Composable
private fun RamalItem(
    option: RamalOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MalhaVivaTheme.colors
    val active = option.state == RamalItemState.Active || option.state == RamalItemState.SelectedUntracked
    val stateLabel = ramalStateLabel(option.state)
    val description = stringResource(R.string.trains_ramal_option_description, option.name, stateLabel)
    Row(
        modifier
            .heightIn(min = MIN_TOUCH)
            .background(if (active) colors.selected else colors.surfaceRaised, RoundedCornerShape(ITEM_RADIUS))
            .border(
                BorderStroke(if (active) 1.5.dp else 1.dp, if (active) colors.outline else colors.outlineSoft),
                RoundedCornerShape(ITEM_RADIUS),
            ).clickable(role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) {
                selected = active
                contentDescription = description
            }.padding(horizontal = MalhaVivaSpacing.m, vertical = MalhaVivaSpacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.s),
    ) {
        Swatch(option.color, dark = swatchOnDarkDisc(option.state))
        Column {
            // sem maxLines: com fonte a 130% o rotulo quebra em duas linhas em vez de cortar
            Text(
                option.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (active) FontWeight.Bold else null,
            )
            Text(stateLabel, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
        }
    }
}

/**
 * Marcador de cor do ramal. Ativo: ponto neon sobre disco #03221C (o neon so vale sobre fundo escuro). Demais:
 * ponto com anel escuro, para a forma passar de 3:1 mesmo com a cor base clara. A cor nunca e o unico sinal.
 */
@Composable
private fun Swatch(
    hex: String,
    dark: Boolean,
) {
    val fill = Color(android.graphics.Color.parseColor(hex))
    val ring = MalhaVivaTheme.colors.text
    val modifier =
        if (dark) {
            Modifier
                .size(
                    SWATCH_DISC,
                ).background(Color(android.graphics.Color.parseColor(RamalPalettes.DARK_MAP)), CircleShape)
        } else {
            Modifier.size(SWATCH_DISC)
        }
    Box(modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(SWATCH)
                .background(fill, CircleShape)
                .then(if (dark) Modifier else Modifier.border(1.5.dp, ring, CircleShape)),
        )
    }
}

@Composable
private fun ramalStateLabel(state: RamalItemState): String = stringResource(ramalStateLabelRes(state))

@Composable
private fun RamalSkeleton(modifier: Modifier) {
    val description = stringResource(R.string.trains_ramal_loading)
    Box(modifier.fillMaxWidth().padding(MalhaVivaSpacing.l)) {
        Box(
            Modifier
                .size(width = SKELETON_WIDTH, height = MIN_TOUCH)
                .background(MalhaVivaTheme.colors.outlineSoft, RoundedCornerShape(ITEM_RADIUS))
                .semantics { contentDescription = description },
        )
    }
}

@Composable
private fun RamalError(
    onRetry: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier.fillMaxWidth().padding(MalhaVivaSpacing.l)) {
        Text(stringResource(R.string.trains_ramal_error), style = MaterialTheme.typography.bodyMedium)
        TextButton(onRetry, Modifier.heightIn(min = MIN_TOUCH)) { Text(stringResource(R.string.trains_ramal_retry)) }
    }
}
