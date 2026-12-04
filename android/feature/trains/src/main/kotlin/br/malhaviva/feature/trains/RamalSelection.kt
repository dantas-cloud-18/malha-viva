package br.malhaviva.feature.trains

/** Estado de cada ramal no seletor (S-053). A cor sai do estado: neon, base ou apagado. */
internal enum class RamalItemState { Active, TrackingIdle, NoTrain }

internal data class RamalOption(
    val corridor: String,
    val name: String,
    val state: RamalItemState,
    /** Cor do marcador: neon (ativo), base (rastreio inativo) ou apagado (sem trem agora). */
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
        palette.corridor == state.selectedCorridor -> RamalItemState.Active
        // "rastreio inativo" (IRIS): ramal COM rastreio e sem trem recebido agora; os demais ficam "sem trem agora"
        palette.corridor == RamalPalettes.TRACKED_CORRIDOR && state.trains.isEmpty() -> RamalItemState.TrackingIdle
        else -> RamalItemState.NoTrain
    }

private fun colorOf(
    state: TrainsState,
    palette: RamalPalette,
): String =
    when (itemState(state, palette)) {
        RamalItemState.Active -> palette.neon
        RamalItemState.TrackingIdle -> palette.base
        RamalItemState.NoTrain -> palette.muted
    }

/** O ramal selecionado tem rastreio ao vivo (hoje só o Santa Cruz). */
internal val TrainsState.selectedTracked: Boolean get() = selectedCorridor == RamalPalettes.TRACKED_CORRIDOR

/** Nome do ramal selecionado para o cabeçalho. */
internal val TrainsState.selectedName: String
    get() = RamalPalettes.of(selectedCorridor)?.name.orEmpty()
