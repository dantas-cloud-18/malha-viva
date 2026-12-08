package br.malhaviva.feature.trains

/**
 * Estado de cada ramal no seletor (S-053, decisao IRIS). Ativo: selecionado (neon). Tracking: rastreado, nao
 * selecionado, com trem recebido agora (base). Inactive: rastreado, nao selecionado, sem trem agora (base).
 * Untracked: sem rastreio (apagado). Tracking e Inactive dividem a cor; o rotulo os diferencia.
 */
internal enum class RamalItemState { Active, Tracking, Inactive, Untracked, SelectedUntracked }

internal data class RamalOption(
    val corridor: String,
    val name: String,
    val state: RamalItemState,
    /** Cor do marcador: neon (ativo), base (rastreado, com ou sem trem agora) ou apagado (sem rastreio). */
    val color: String,
)

/** Seletor inteiro: esqueleto enquanto o tracado não chega, erro com "tentar de novo", ou as opções. */
internal sealed interface RamalSelectorState {
    data object Loading : RamalSelectorState

    data object Error : RamalSelectorState

    data class Ready(
        val options: List<RamalOption>,
    ) : RamalSelectorState
}

/** Tracado do ramal ja carregado: o rastreado vem de [TrainsState.line]; os demais, de [TrainsState.branches]. */
internal fun TrainsState.hasGeometry(corridor: String): Boolean =
    if (corridor == RamalPalettes.TRACKED_CORRIDOR) line != null else branches.any { it.corridor == corridor }

internal fun ramalSelectorState(state: TrainsState): RamalSelectorState =
    when {
        state.line == null && state.networkError -> RamalSelectorState.Error
        state.line == null -> RamalSelectorState.Loading
        else ->
            RamalSelectorState.Ready(
                RamalPalettes.all
                    .filter { state.hasGeometry(it.corridor) }
                    .map { palette ->
                        RamalOption(palette.corridor, palette.name, itemState(state, palette), colorOf(state, palette))
                    },
            )
    }

private fun itemState(
    state: TrainsState,
    palette: RamalPalette,
): RamalItemState =
    when {
        palette.corridor == state.selectedCorridor ->
            if (palette.corridor == RamalPalettes.TRACKED_CORRIDOR) {
                RamalItemState.Active
            } else {
                RamalItemState.SelectedUntracked
            }
        // state.trains so guarda trens do ramal rastreado: vazio = nenhum trem recebido agora.
        palette.corridor == RamalPalettes.TRACKED_CORRIDOR ->
            if (state.trains.isEmpty()) RamalItemState.Inactive else RamalItemState.Tracking
        else -> RamalItemState.Untracked
    }

/** Disco escuro so sob o neon: o apagado nunca e desenhado sobre fundo escuro. */
internal fun swatchOnDarkDisc(state: RamalItemState): Boolean = state == RamalItemState.Active

/** Rotulo textual de cada estado: a cor nao e o unico sinal. */
internal fun ramalStateLabelRes(state: RamalItemState): Int =
    when (state) {
        RamalItemState.Active -> R.string.trains_ramal_state_active
        RamalItemState.Tracking -> R.string.trains_ramal_state_tracking
        RamalItemState.Inactive -> R.string.trains_ramal_state_inactive
        RamalItemState.Untracked, RamalItemState.SelectedUntracked -> R.string.trains_ramal_state_untracked
    }

private fun colorOf(
    state: TrainsState,
    palette: RamalPalette,
): String =
    when (itemState(state, palette)) {
        RamalItemState.Active -> palette.neon
        RamalItemState.Tracking, RamalItemState.Inactive -> palette.base
        RamalItemState.Untracked, RamalItemState.SelectedUntracked -> palette.muted
    }

/** O ramal selecionado tem rastreio ao vivo (hoje só o Santa Cruz). */
internal val TrainsState.selectedTracked: Boolean get() = selectedCorridor == RamalPalettes.TRACKED_CORRIDOR

/** Nome do ramal selecionado para o cabeçalho. */
internal val TrainsState.selectedName: String
    get() = RamalPalettes.of(selectedCorridor)?.name.orEmpty()
