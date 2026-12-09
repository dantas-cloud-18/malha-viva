package br.malhaviva.feature.trains

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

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
    fun `tracked ramal selected is active in neon and the others are untracked in muted`() {
        val byCorridor = options(ready).associateBy { it.corridor }
        val santaCruz = requireNotNull(byCorridor["RAMAL_SANTA_CRUZ"])
        assertEquals(RamalItemState.Active, santaCruz.state)
        assertEquals(RamalPalettes.tracked.neon, santaCruz.color)
        val deodoro = requireNotNull(byCorridor["RAMAL_DEODORO"])
        assertEquals(RamalItemState.Untracked, deodoro.state)
        assertEquals(requireNotNull(RamalPalettes.of("RAMAL_DEODORO")).muted, deodoro.color)
    }

    private val train = LiveTrain("t1", 1000.0, 10.0, ConfidenceBand.High, 1L)

    private fun japeriSelected(withTrain: Boolean): Map<String, RamalOption> {
        val base = if (withTrain) ready.copy(trains = mapOf("t1" to TrackedTrain(train, 5L))) else ready
        return options(reduceTrains(base, TrainsIntent.RamalSelected("RAMAL_JAPERI"))).associateBy { it.corridor }
    }

    @Test
    fun `tracked ramal not selected with a train received now is tracking in base color`() {
        val santaCruz = requireNotNull(japeriSelected(withTrain = true)["RAMAL_SANTA_CRUZ"])
        assertEquals(RamalItemState.Tracking, santaCruz.state)
        assertEquals(RamalPalettes.tracked.base, santaCruz.color)
    }

    @Test
    fun `tracked ramal not selected without a train is inactive in base color`() {
        val byCorridor = japeriSelected(withTrain = false)
        val japeri = requireNotNull(byCorridor["RAMAL_JAPERI"])
        assertEquals(RamalItemState.SelectedUntracked, japeri.state)
        assertEquals(requireNotNull(RamalPalettes.of("RAMAL_JAPERI")).muted, japeri.color)
        val santaCruz = requireNotNull(byCorridor["RAMAL_SANTA_CRUZ"])
        assertEquals(RamalItemState.Inactive, santaCruz.state)
        assertEquals(RamalPalettes.tracked.base, santaCruz.color)
    }

    @Test
    fun `untracked ramais stay muted whether or not the tracked ramal has trains`() {
        for (withTrain in listOf(true, false)) {
            val deodoro = requireNotNull(japeriSelected(withTrain)["RAMAL_DEODORO"])
            assertEquals(RamalItemState.Untracked, deodoro.state)
            assertEquals(requireNotNull(RamalPalettes.of("RAMAL_DEODORO")).muted, deodoro.color)
        }
    }

    @Test
    fun `selected untracked ramal keeps the muted color off the dark disc`() {
        val japeri = requireNotNull(japeriSelected(withTrain = false)["RAMAL_JAPERI"])
        assertEquals(false, swatchOnDarkDisc(japeri.state))
        assertEquals(listOf(RamalItemState.Active), RamalItemState.entries.filter(::swatchOnDarkDisc))
    }

    @Test
    fun `each state has its own label and tracking and inactive share only the color`() {
        val expected =
            mapOf(
                RamalItemState.Active to "Ativo",
                RamalItemState.Tracking to "Rastreando",
                RamalItemState.Inactive to "Sem trem agora",
                RamalItemState.Untracked to "Sem rastreio",
                RamalItemState.SelectedUntracked to "Sem rastreio",
            )
        val xml = File("src/main/res/values/strings.xml").readText()
        val labels =
            expected.mapValues { (state, _) ->
                val res = ramalStateLabelRes(state)
                val field = R.string::class.java.fields.first { it.getInt(null) == res }
                val name = field.name
                val match = Regex("""<string name="$name">([^<]*)</string>""").find(xml)
                requireNotNull(match).groupValues[1]
            }
        assertEquals(expected, labels)
        assertEquals(RamalItemState.entries.size - 1, labels.values.toSet().size)
    }

    @Test
    fun `switching ramal keeps trains, link and direction untouched`() {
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
