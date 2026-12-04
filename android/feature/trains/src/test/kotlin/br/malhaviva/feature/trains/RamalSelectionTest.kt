package br.malhaviva.feature.trains

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Seletor de ramal (S-053): estados do seletor, cor por estado e troca sem reiniciar o rastreio. */
class RamalSelectionTest {
    private val line = LineNetwork(emptyList(), 0.0)

    private fun branch(corridor: String) = BranchLine(corridor, emptyList(), emptyList())

    private val ready =
        TrainsState(line = line, branches = listOf(branch("RAMAL_DEODORO"), branch("RAMAL_JAPERI")))

    private fun options(state: TrainsState) = (ramalSelectorState(state) as RamalSelectorState.Ready).options

    @Test
    fun `selector is a skeleton while the line loads and an error without network`() {
        assertEquals(RamalSelectorState.Loading, ramalSelectorState(TrainsState()))
        assertEquals(RamalSelectorState.Error, ramalSelectorState(TrainsState(networkError = true)))
        // erro depois de ja ter o tracado nao derruba o seletor
        assertTrue(ramalSelectorState(ready.copy(networkError = true)) is RamalSelectorState.Ready)
    }

    @Test
    fun `only ramais with geometry are offered, in table order`() {
        assertEquals(
            listOf("RAMAL_DEODORO", "RAMAL_SANTA_CRUZ", "RAMAL_JAPERI"),
            options(ready).map { it.corridor },
        )
    }

    @Test
    fun `tracked ramal selected is active in neon and the others have no train in muted`() {
        val byCorridor = options(ready).associateBy { it.corridor }
        val santaCruz = requireNotNull(byCorridor["RAMAL_SANTA_CRUZ"])
        assertEquals(RamalItemState.Active, santaCruz.state)
        assertEquals(RamalPalettes.tracked.neon, santaCruz.color)
        val deodoro = requireNotNull(byCorridor["RAMAL_DEODORO"])
        assertEquals(RamalItemState.NoTrain, deodoro.state)
        assertEquals(requireNotNull(RamalPalettes.of("RAMAL_DEODORO")).muted, deodoro.color)
    }

    @Test
    fun `tracked ramal not selected shows tracking inactive in base color`() {
        val state = reduceTrains(ready, TrainsIntent.RamalSelected("RAMAL_JAPERI"))
        val byCorridor = options(state).associateBy { it.corridor }
        val japeri = requireNotNull(byCorridor["RAMAL_JAPERI"])
        assertEquals(RamalItemState.Active, japeri.state)
        assertEquals(requireNotNull(RamalPalettes.of("RAMAL_JAPERI")).neon, japeri.color)
        val santaCruz = requireNotNull(byCorridor["RAMAL_SANTA_CRUZ"])
        assertEquals(RamalItemState.TrackingIdle, santaCruz.state)
        assertEquals(RamalPalettes.tracked.base, santaCruz.color)
    }

    @Test
    fun `tracking inactive needs a tracked ramal with no train received now`() {
        val train = LiveTrain("t1", 1000.0, 10.0, ConfidenceBand.High, 1L)
        val withTrain =
            reduceTrains(
                ready.copy(trains = mapOf("t1" to TrackedTrain(train, 5L))),
                TrainsIntent.RamalSelected("RAMAL_JAPERI"),
            )
        val options = options(withTrain).associateBy { it.corridor }
        // com trem recebido o rastreado nao esta "inativo"; os sem rastreio seguem apagados
        assertEquals(RamalItemState.NoTrain, requireNotNull(options["RAMAL_SANTA_CRUZ"]).state)
        assertEquals(RamalItemState.NoTrain, requireNotNull(options["RAMAL_DEODORO"]).state)
        val idle = options(reduceTrains(ready, TrainsIntent.RamalSelected("RAMAL_JAPERI"))).associateBy { it.corridor }
        assertEquals(RamalItemState.TrackingIdle, requireNotNull(idle["RAMAL_SANTA_CRUZ"]).state)
        assertEquals(RamalItemState.NoTrain, requireNotNull(idle["RAMAL_DEODORO"]).state)
    }

    @Test
    fun `switching ramal keeps trains, link and direction untouched`() {
        val train = LiveTrain("t1", 1000.0, 10.0, ConfidenceBand.High, 1L)
        val live =
            ready.copy(
                trains = mapOf("t1" to TrackedTrain(train, 5L)),
                link = Link.Live,
                nowMs = 9L,
                lastUpdateMs = 5L,
                direction = Direction.SantaCruzToCentral,
            )
        val switched = reduceTrains(live, TrainsIntent.RamalSelected("RAMAL_DEODORO"))
        assertEquals("RAMAL_DEODORO", switched.selectedCorridor)
        assertEquals(live.copy(selectedCorridor = "RAMAL_DEODORO"), switched)
        // voltar ao rastreado mantem o ultimo estado conhecido do trem ate chegar sinal novo
        val back = reduceTrains(switched, TrainsIntent.RamalSelected(RamalPalettes.TRACKED_CORRIDOR))
        assertEquals(live, back)
    }

    @Test
    fun `selection is ignored without geometry or for unknown ramal`() {
        assertEquals(ready, reduceTrains(ready, TrainsIntent.RamalSelected("RAMAL_GUAPIMIRIM")))
        assertEquals(ready, reduceTrains(ready, TrainsIntent.RamalSelected("RAMAL_X")))
        val loading = TrainsState(branches = ready.branches)
        assertEquals(
            loading,
            reduceTrains(
                loading,
                TrainsIntent.RamalSelected("RAMAL_JAPERI"),
            ).copy(selectedCorridor = loading.selectedCorridor),
        )
        assertEquals(loading, reduceTrains(loading, TrainsIntent.RamalSelected(RamalPalettes.TRACKED_CORRIDOR)))
    }

    @Test
    fun `only the tracked ramal reports tracking`() {
        assertTrue(ready.selectedTracked)
        val other = reduceTrains(ready, TrainsIntent.RamalSelected("RAMAL_JAPERI"))
        assertEquals(false, other.selectedTracked)
        assertEquals("Japeri", other.selectedName)
    }
}
