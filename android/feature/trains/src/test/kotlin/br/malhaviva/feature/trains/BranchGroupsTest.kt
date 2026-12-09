package br.malhaviva.feature.trains

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BranchGroupsTest {
    @Test
    fun hasOneGroupPerRamalPlusFallback() {
        val groups = branchGroups()
        assertEquals(RamalPalettes.all.size + 1, groups.size)
        assertTrue(FALLBACK_GROUP in groups)
    }

    @Test
    fun unknownCorridorFallsBackAndKnownKeepsItsOwnColor() {
        assertEquals(FALLBACK_GROUP, groupOf("RAMAL_X"))
        assertEquals("RAMAL_JAPERI", groupOf("RAMAL_JAPERI"))
        assertEquals(RamalPalettes.FALLBACK_MUTED, groupColor(FALLBACK_GROUP))
        assertEquals(RamalPalettes.lineColor("RAMAL_JAPERI"), groupColor("RAMAL_JAPERI"))
    }

    @Test
    fun layerIdsAreDistinctPerGroup() {
        val ids = branchGroups().flatMap { listOf(linesId(it), stationsId(it), namesId(it)) }
        assertEquals(ids.size, ids.toSet().size)
    }
}
