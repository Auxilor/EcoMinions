package com.exanthiax.ecominions.minions.model

import com.exanthiax.ecominions.testsupport.FakeBlockLookup
import org.bukkit.Material
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class MinionBlockTest {

    @Test
    @DisplayName("a regen default overrides nothing and plants nothing")
    fun regenDefaultOverridesNothing() {
        val definition = MinionBlock.regenDefault(
            id = "diamond_ore",
            lookup = "DIAMOND_ORE",
            block = FakeBlockLookup.testable(Material.DIAMOND_ORE)
        )

        assertNull(definition.restore)
        assertFalse(definition.isPlantable)
    }

    @Test
    @DisplayName("a definition with a plant is plantable")
    fun definitionPlantPlantable() {
        val definition = MinionBlock(
            id = "oak",
            lookup = "OAK_LOG",
            block = FakeBlockLookup.testable(Material.OAK_LOG),
            restore = RestoreMode.TREE,
            plant = FakeBlockLookup.testable(Material.OAK_SAPLING),
            leaves = FakeBlockLookup.testable(Material.OAK_LEAVES),
            surface = FakeBlockLookup.testable(Material.GRASS_BLOCK),
            treePattern = null,
            drops = emptyList()
        )

        assertTrue(definition.isPlantable)
        assertEquals("oak", definition.patternKey)
    }

    @Test
    @DisplayName("an explicit tree pattern wins over the id")
    fun explicitTreePatternWinsOverId() {
        val definition = MinionBlock(
            id = "ruby_tree",
            lookup = "itemsadder:ruby_log",
            block = FakeBlockLookup.testable(Material.OAK_LOG),
            restore = RestoreMode.TREE,
            plant = FakeBlockLookup.testable(Material.OAK_SAPLING),
            leaves = FakeBlockLookup.testable(Material.OAK_LEAVES),
            surface = null,
            treePattern = "spruce",
            drops = emptyList()
        )

        assertEquals("spruce", definition.patternKey)
    }
}
