package br.malhaviva.feature.trains

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import br.malhaviva.core.designsystem.MalhaVivaChip
import br.malhaviva.core.designsystem.MalhaVivaSpacing
import br.malhaviva.core.designsystem.MalhaVivaTheme
import br.malhaviva.core.designsystem.RefreshIndicator
import br.malhaviva.core.designsystem.StatusBadge

/** Cartao do topo: seletor de ramal no lugar do titulo fixo; sentido e saude so no ramal com rastreio. */
@Composable
internal fun TrainsHeader(
    state: TrainsState,
    views: List<TrainView>,
    onDirection: (Direction) -> Unit,
    onRamal: (String) -> Unit = {},
    onRetry: () -> Unit = {},
) {
    RamalSelector(ramalSelectorState(state), onRamal, onRetry)
    if (!state.selectedTracked) {
        Text(
            stringResource(R.string.trains_ramal_no_tracking),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = MalhaVivaSpacing.l, vertical = MalhaVivaSpacing.s),
        )
        return
    }
    val health = lineHealth(state, views)
    Column(Modifier.fillMaxWidth().padding(horizontal = MalhaVivaSpacing.l)) {
        Text(
            directionLabel(state.direction),
            style = MaterialTheme.typography.bodyLarge,
            color = MalhaVivaTheme.colors.textMuted,
        )
        StatusBadge(health.status, healthLabel(health), Modifier.padding(vertical = MalhaVivaSpacing.s))
    }
    DirectionChips(state.direction, onDirection)
    RefreshIndicator(
        refreshing = state.link == Link.Connecting || state.link == Link.Reconnecting,
        label = refreshLabel(state),
        modifier = Modifier.padding(horizontal = MalhaVivaSpacing.l, vertical = MalhaVivaSpacing.s),
    )
}

@Composable
internal fun ViewToggle(
    showMap: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.padding(horizontal = MalhaVivaSpacing.l),
        horizontalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.s),
    ) {
        MalhaVivaChip(!showMap, { onChange(false) }, stringResource(R.string.trains_view_list))
        MalhaVivaChip(showMap, { onChange(true) }, stringResource(R.string.trains_view_map))
    }
}

@Composable
internal fun DirectionChips(
    selected: Direction,
    onSelect: (Direction) -> Unit,
) {
    Row(
        Modifier.padding(horizontal = MalhaVivaSpacing.l),
        horizontalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.s),
    ) {
        Direction.entries.forEach { direction ->
            MalhaVivaChip(
                selected = direction == selected,
                onClick = { onSelect(direction) },
                label = shortDirectionLabel(direction),
            )
        }
    }
}
