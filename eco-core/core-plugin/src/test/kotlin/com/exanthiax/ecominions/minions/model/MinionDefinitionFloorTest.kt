package com.exanthiax.ecominions.minions.model

import com.exanthiax.ecominions.api.minion.MinionType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class MinionDefinitionFloorTest {
    @Test
    @DisplayName("block types keep their reach under the new floor")
    fun blockTypesKeepTheirReachUnder() {
        assertEquals(-1, MinionDefinition.defaultFloorOffset(MinionType.MINER))
        assertEquals(0, MinionDefinition.defaultFloorOffset(MinionType.FARMER))
        assertEquals(0, MinionDefinition.defaultFloorOffset(MinionType.WOODCUTTER))
        assertEquals("1", MinionDefinition.defaultHeight(MinionType.MINER))
        assertEquals("1", MinionDefinition.defaultHeight(MinionType.FARMER))
        assertEquals("5", MinionDefinition.defaultHeight(MinionType.WOODCUTTER))
    }

    @Test
    @DisplayName("collector box starts below the minion and is three high")
    fun collectorBoxStartsBelowMinion() {
        assertEquals(-1, MinionDefinition.defaultFloorOffset(MinionType.COLLECTOR))
        assertEquals("3", MinionDefinition.defaultHeight(MinionType.COLLECTOR))
    }

    @Test
    @DisplayName("slayer box starts at the minion and is three high")
    fun slayerBoxStartsAtMinionThree() {
        assertEquals(0, MinionDefinition.defaultFloorOffset(MinionType.SLAYER))
        assertEquals("3", MinionDefinition.defaultHeight(MinionType.SLAYER))
    }

    @Test
    @DisplayName("fishing box is the layer below the minion")
    fun fishingBoxLayerBelowMinion() {
        assertEquals(-1, MinionDefinition.defaultFloorOffset(MinionType.FISHING))
        assertEquals("1", MinionDefinition.defaultHeight(MinionType.FISHING))
    }
}
