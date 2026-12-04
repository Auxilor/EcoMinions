package com.exanthiax.ecominions.minions.model

import com.exanthiax.ecominions.api.minion.MinionType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MinionTypeTest {

    @Test
    fun `parses a known type by its config spelling`() {
        assertEquals(MinionType.WOODCUTTER, parseMinionType("woodcutter"))
    }

    @Test
    fun `parsing ignores case`() {
        assertEquals(MinionType.MINER, parseMinionType("Miner"))
    }

    @Test
    fun `parsing ignores surrounding whitespace`() {
        assertEquals(MinionType.FARMER, parseMinionType("  farmer  "))
    }

    @Test
    fun `returns null for an unknown type`() {
        assertNull(parseMinionType("wizard"))
    }

    @Test
    fun `returns null for a missing type`() {
        assertNull(parseMinionType(null))
    }

    @Test
    fun `returns null for a blank type`() {
        assertNull(parseMinionType("   "))
    }

    @Test
    fun `every type has a lowercase config id`() {
        for (type in MinionType.entries) {
            assertEquals(type.name.lowercase(), type.id)
        }
    }

    @Test
    fun `collector parses`() {
        assertEquals(MinionType.COLLECTOR, parseMinionType("collector"))
        assertEquals(MinionType.COLLECTOR, parseMinionType("COLLECTOR"))
        assertEquals("collector", MinionType.COLLECTOR.id)
    }

    @Test
    fun `slayer parses`() {
        assertEquals(MinionType.SLAYER, parseMinionType("slayer"))
        assertEquals("slayer", MinionType.SLAYER.id)
    }

    @Test
    fun `fishing parses`() {
        assertEquals(MinionType.FISHING, parseMinionType("fishing"))
        assertEquals("fishing", MinionType.FISHING.id)
    }
}
