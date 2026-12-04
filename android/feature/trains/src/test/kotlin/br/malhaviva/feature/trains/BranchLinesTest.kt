package br.malhaviva.feature.trains

import br.malhaviva.feature.trains.net.TrainsWire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Demais ramais (so malha) no fundo do mapa: leitura do contrato, um marcador por estacao e reducer. */
class BranchLinesTest {
    private fun station(
        id: String,
        name: String,
        lon: Double,
        lat: Double,
    ) = """{"station_id":"$id","name":"$name","seq_order":1,"km":0.0,""" +
        """"platform":{"type":"Polygon","coordinates":[[[$lon,$lat],[${lon + 0.001},$lat],""" +
        """[$lon,${lat + 0.001}],[$lon,$lat]]]}}"""

    private val japeri =
        """{"corridor":"RAMAL_PARACAMBI","stations":[""" +
            station("japeri", "Japeri", -43.65, -22.64) + "," +
            station("lages", "Lages", -43.66, -22.62) + "," +
            station("paracambi", "Paracambi", -43.70, -22.61) +
            """],"segments":[""" +
            """{"segment_id":"paracambi:japeri__lages","from_station_id":"japeri","to_station_id":"lages",""" +
            """"line":{"type":"LineString","coordinates":[[-43.65,-22.64],[-43.66,-22.62]]}},""" +
            """{"segment_id":"paracambi:lages__paracambi","from_station_id":"lages","to_station_id":"paracambi",""" +
            """"line":{"type":"LineString","coordinates":[[-43.66,-22.62],[-43.70,-22.61]]}}]}"""

    @Test
    fun `corridor list keeps only the corridors without live tracking`() {
        val json =
            """{"corridors":[""" +
                """{"corridor":"RAMAL_DEODORO","name":"Ramal Deodoro","station_count":19,"tracking":false},""" +
                """{"corridor":"RAMAL_SANTA_CRUZ","name":"Ramal Santa Cruz","station_count":23,"tracking":true},""" +
                """{"corridor":"RAMAL_JAPERI","name":"Ramal Japeri","station_count":20,"tracking":false}]}"""
        assertEquals(listOf("RAMAL_DEODORO", "RAMAL_JAPERI"), TrainsWire.parseUntrackedCorridors(json))
        assertNull(TrainsWire.parseUntrackedCorridors("""{"erro":1}"""))
    }

    @Test
    fun `branch network keeps every segment path and named station in order`() {
        val branch = requireNotNull(TrainsWire.parseBranch(japeri))
        assertEquals("RAMAL_PARACAMBI", branch.corridor)
        assertEquals(2, branch.paths.size)
        assertEquals(listOf("japeri", "lages", "paracambi"), branch.stations.map { it.id })
        assertEquals("Lages", branch.stations[1].name)
        assertNull(TrainsWire.parseBranch("""{"corridor":"X","stations":[],"segments":[]}"""))
    }

    @Test
    fun `shared stations get one marker and stations of the tracked line are skipped`() {
        val at = LatLon(0.0, 0.0)
        val a =
            BranchLine(
                "RAMAL_JAPERI",
                emptyList(),
                listOf(BranchStation("deodoro", "Deodoro", at), BranchStation("japeri", "Japeri", at)),
            )
        val b =
            BranchLine(
                "RAMAL_PARACAMBI",
                emptyList(),
                listOf(BranchStation("japeri", "Japeri", at), BranchStation("lages", "Lages", at)),
            )
        val marks = branchStationMarks(listOf(a, b), skip = setOf("deodoro"))
        assertEquals(listOf("japeri", "lages"), marks.map { it.station.id })
        assertEquals(listOf("RAMAL_JAPERI", "RAMAL_PARACAMBI"), marks.map { it.corridor })
    }

    @Test
    fun `branches loaded go to the state without touching the tracked line`() {
        val branch = requireNotNull(TrainsWire.parseBranch(japeri))
        val state = reduceTrains(TrainsState(), TrainsIntent.BranchesLoaded(listOf(branch)))
        assertEquals(listOf(branch), state.branches)
        assertNull(state.line)
        assertEquals(false, state.networkError)
    }
}
