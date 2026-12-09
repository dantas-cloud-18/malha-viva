package br.malhaviva.feature.trains

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Troca de ramal com trem em tela (TEMIS item 1): fora do ramal rastreado nenhum vagao 3D nem extrudado pode ficar
 * desenhado. O MapLibre/Filament nao rodam em teste unitario, entao cobre-se a logica pura que decide o que mostrar.
 */
class TrainsSelectionVisibilityTest {
    private val a = LatLon(-22.9000, -43.4000)
    private val b = LatLon(-22.9000 + 1_000.0 / 111_320.0, -43.4000)
    private val line =
        LineNetwork(
            listOf(LineStation("A", "A", 0.0), LineStation("B", "B", 1_000.0)),
            lengthM = 1_000.0,
            shape = LineShape(mapOf("A" to a, "B" to b), mapOf(("A" to "B") to listOf(a, b))),
        )
    private val train = TrainView("t1", 500.0, 10.0, ConfidenceBand.High, 1.0, Freshness.Live, null)
    private val onScreen = listOf(train)
    private val shown = mapOf("t1" to 500.0)
    private val direction = Direction.CentralToSantaCruz

    @Test
    fun `tracked ramal selected sends the cars of the train on screen to the overlay`() {
        val cars = overlayCars(RamalPalettes.TRACKED_CORRIDOR, line, onScreen, shown, direction)
        assertEquals(4, cars.size)
        assertTrue(cars.all { (_, color) -> color == trainColor(train) })
    }

    @Test
    fun `switching to a ramal without tracking clears the overlay even with a train on screen`() {
        assertTrue(overlayCars("RAMAL_JAPERI", line, onScreen, shown, direction).isEmpty())
        assertTrue(overlayCars("RAMAL_DEODORO", line, onScreen, shown, direction).isEmpty())
    }

    @Test
    fun `switching back to the tracked ramal shows the cars again`() {
        assertTrue(overlayCars("RAMAL_JAPERI", line, onScreen, shown, direction).isEmpty())
        assertEquals(4, overlayCars(RamalPalettes.TRACKED_CORRIDOR, line, onScreen, shown, direction).size)
    }

    @Test
    fun `extruded cars layer is hidden outside the tracked ramal and with the 3D overlay`() {
        assertTrue(carsLayerVisible(RamalPalettes.TRACKED_CORRIDOR, extrudedCars = true))
        // com o overlay 3D a extrusao continua escondida mesmo no ramal rastreado
        assertFalse(carsLayerVisible(RamalPalettes.TRACKED_CORRIDOR, extrudedCars = false))
        // ramal sem rastreio: escondida com ou sem overlay
        assertFalse(carsLayerVisible("RAMAL_JAPERI", extrudedCars = true))
        assertFalse(carsLayerVisible("RAMAL_JAPERI", extrudedCars = false))
    }

    @Test
    fun `restarting the animation empties both train sources and the overlay`() {
        val cleared = mutableListOf<String>()
        clearTrains({ cleared += it }, { cleared += "overlay" })
        assertEquals(listOf("mv-dots", "mv-cars", "overlay"), cleared)
    }

    @Test
    fun `tracked layers follow the selected ramal`() {
        assertTrue(trackedActive(RamalPalettes.TRACKED_CORRIDOR))
        assertFalse(trackedActive("RAMAL_JAPERI"))
    }

    private val at = LatLon(0.0, 0.0)
    private val japeri =
        BranchLine(
            "RAMAL_JAPERI",
            emptyList(),
            listOf(BranchStation("deodoro", "Deodoro", at), BranchStation("japeri", "Japeri", at)),
        )
    private val paracambi =
        BranchLine("RAMAL_PARACAMBI", emptyList(), listOf(BranchStation("paracambi", "Paracambi", at)))

    @Test
    fun `stations and names show only for the selected ramal`() {
        val marks = selectedStationMarks(listOf(japeri, paracambi), emptySet(), "RAMAL_JAPERI")
        assertEquals(listOf("deodoro", "japeri"), marks.map { it.station.id })
        val other = selectedStationMarks(listOf(japeri, paracambi), emptySet(), "RAMAL_PARACAMBI")
        assertEquals(listOf("paracambi"), other.map { it.station.id })
    }

    @Test
    fun `overview and the tracked ramal show no branch stations`() {
        val skip = setOf("deodoro", "japeri", "paracambi")
        assertTrue(selectedStationMarks(listOf(japeri, paracambi), skip, RamalPalettes.TRACKED_CORRIDOR).isEmpty())
        assertTrue(
            selectedStationMarks(listOf(japeri, paracambi), emptySet(), RamalPalettes.TRACKED_CORRIDOR).isEmpty(),
        )
        assertTrue(selectedStationMarks(listOf(japeri), skip, "RAMAL_JAPERI").isEmpty())
    }

    @Test
    fun `station circle and name keep at least 3 to 1 contrast on the light map`() {
        assertTrue(contrastRatio(STATION_STROKE, RamalPalettes.LIGHT_MAP) >= RamalPalettes.MIN_CONTRAST)
        assertTrue(contrastRatio(STATION_STROKE, STATION_FILL) >= RamalPalettes.MIN_CONTRAST)
        assertTrue(contrastRatio(STATION_TEXT, STATION_FILL) >= RamalPalettes.MIN_CONTRAST)
    }
}
