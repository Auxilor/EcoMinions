package com.exanthiax.ecominions.minions.integration

import com.exanthiax.ecominions.core.error.LoadContext
import com.exanthiax.ecominions.core.error.LoadReport
import com.exanthiax.ecominions.minions.model.RestoreMode
import com.exanthiax.ecominions.testsupport.FakeBlockLookup
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import org.bukkit.Material
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.config.Config
import wiki.ecohub.config.ConfigViolation
import wiki.ecohub.config.ViolationContext

class MinionBlockLoaderTest {

    private val lookup = FakeBlockLookup(
        mapOf(
            "OAK_LOG" to FakeBlockLookup.testable(Material.OAK_LOG),
            "OAK_SAPLING" to FakeBlockLookup.testable(Material.OAK_SAPLING),
            "OAK_LEAVES" to FakeBlockLookup.testable(Material.OAK_LEAVES),
            "GRASS_BLOCK" to FakeBlockLookup.testable(Material.GRASS_BLOCK)
        )
    )

    @Test
    fun `loads a tree definition`() {
        val config = config(
            block = "OAK_LOG",
            restore = "tree",
            plant = "OAK_SAPLING",
            leaves = "OAK_LEAVES",
            surface = "GRASS_BLOCK"
        )

        val loaded = MinionBlockLoader(lookup).load("oak", config, context())

        assertNotNull(loaded)
        assertEquals("OAK_LOG", loaded!!.lookup)
        assertEquals(RestoreMode.TREE, loaded.restore)
        assertNotNull(loaded.plant)
        assertNotNull(loaded.leaves)
        assertNotNull(loaded.surface)
    }

    @Test
    @DisplayName("a tree without leaves drops the override and is reported")
    fun treeWithoutLeavesDropsOverride() {
        val violations = mutableListOf<String>()
        val config = config(block = "OAK_LOG", restore = "tree", plant = "OAK_SAPLING")

        val loaded = MinionBlockLoader(lookup).load("oak", config, context(violations))

        assertNull(loaded!!.restore)
        assertEquals(1, violations.size)
    }

    @Test
    @DisplayName("an unresolvable block is rejected")
    fun unresolvableBlockRejected() {
        val violations = mutableListOf<String>()
        val config = config(block = "NOT_A_BLOCK", restore = "regen")

        assertNull(MinionBlockLoader(lookup).load("nope", config, context(violations)))
        assertEquals(1, violations.size)
    }

    @Test
    @DisplayName("a missing restore leaves the minion type to decide")
    fun missingRestoreLeavesMinionType() {
        val loaded = MinionBlockLoader(lookup).load("oak", config(block = "OAK_LOG"), context())

        assertNull(loaded!!.restore)
    }

    @Test
    @DisplayName("a declared restore overrides the minion type")
    fun declaredRestoreOverridesMinion() {
        val config = config(block = "OAK_LOG", restore = "replant", plant = "OAK_SAPLING")

        val loaded = MinionBlockLoader(lookup).load("oak", config, context())

        assertEquals(RestoreMode.REPLANT, loaded!!.restore)
    }

    @Test
    @DisplayName("a plant is kept even when nothing overrides the restore mode")
    fun plantKeptEvenNothingOverrides() {
        val config = config(block = "OAK_LOG", plant = "OAK_SAPLING")

        val loaded = MinionBlockLoader(lookup).load("oak", config, context())

        assertNotNull(loaded!!.plant)
    }

    @Test
    @DisplayName("an unknown restore mode is reported and dropped")
    fun unknownRestoreModeReported() {
        val violations = mutableListOf<String>()
        val config = config(block = "OAK_LOG", restore = "explode")

        val loaded = MinionBlockLoader(lookup).load("oak", config, context(violations))

        assertNull(loaded!!.restore)
        assertEquals(1, violations.size)
    }

    private fun config(
        block: String,
        restore: String? = null,
        plant: String? = null,
        leaves: String? = null,
        surface: String? = null,
        pattern: String? = null,
        drops: List<String> = emptyList(),
        mineable: Boolean? = null,
        stackedColumn: Boolean? = null,
        promotesTo: String? = null
    ): Config {
        val config = mockk<Config>()
        every { config.getStringOrNull("block") } returns block
        every { config.getStringOrNull("restore") } returns restore
        every { config.getStringOrNull("plant") } returns plant
        every { config.getStringOrNull("leaves") } returns leaves
        every { config.getStringOrNull("surface") } returns surface
        every { config.getStringOrNull("tree-pattern") } returns pattern
        every { config.getStringOrNull("promotes-to") } returns promotesTo
        every { config.getStrings("drops") } returns drops
        every { config.getBoolOrNull("mineable") } returns mineable
        every { config.getBoolOrNull("stacked-column") } returns stackedColumn
        every { config.getStringOrNull("xp") } returns null
        return config
    }

    @Test
    @DisplayName("a block is mineable unless it says otherwise")
    fun blockMineableUnlessSays() {
        assertTrue(MinionBlockLoader(lookup).load("oak", config(block = "OAK_LOG"), context())!!.mineable)
    }

    @Test
    @DisplayName("a block can declare itself unmineable")
    fun blockCanDeclareItself() {
        val config = config(block = "OAK_LOG", mineable = false)

        assertFalse(MinionBlockLoader(lookup).load("oak", config, context())!!.mineable)
    }

    @Test
    @DisplayName("a block is not a stacked column unless it says so")
    fun blockNotStackedColumnUnless() {
        val loaded = MinionBlockLoader(lookup).load("oak", config(block = "OAK_LOG"), context())

        assertFalse(loaded!!.stackedColumn)
    }

    @Test
    @DisplayName("a block can declare itself a stacked column")
    fun blockCanDeclareItselfStacked() {
        val config = config(block = "OAK_LOG", stackedColumn = true)

        assertTrue(MinionBlockLoader(lookup).load("oak", config, context())!!.stackedColumn)
    }

    @Test
    @DisplayName("a block promotes to nothing by default")
    fun blockPromotesNothingDefault() {
        assertNull(MinionBlockLoader(lookup).load("oak", config(block = "OAK_LOG"), context())!!.promotesTo)
    }

    @Test
    @DisplayName("a block can promote to the block it becomes")
    fun blockCanPromoteBlockBecomes() {
        val config = config(block = "OAK_LOG", promotesTo = "OAK_SAPLING")

        assertEquals("OAK_SAPLING", MinionBlockLoader(lookup).load("oak", config, context())!!.promotesTo)
    }

    @Test
    @DisplayName("an unresolvable promotion target is reported")
    fun unresolvablePromotionTarget() {
        val violations = mutableListOf<String>()
        val config = config(block = "OAK_LOG", promotesTo = "NOT_A_BLOCK")

        val loaded = MinionBlockLoader(lookup).load("oak", config, context(violations))

        assertNull(loaded!!.promotesTo)
        assertEquals(listOf("promotes-to"), violations)
    }

    private fun context(violations: MutableList<String> = mutableListOf()): LoadContext {
        val violationContext = mockk<ViolationContext>(relaxed = true)
        val param = slot<ConfigViolation>()
        every { violationContext.log(capture(param)) } answers { violations += param.captured.param }
        return LoadContext(violationContext, LoadReport())
    }

    @Test
    fun `xp range is read`() {
        val config = config(block = "OAK_LOG")
        every { config.getStringOrNull("xp") } returns "2-5"

        assertEquals(2..5, MinionBlockLoader(lookup).load("oak", config, context())!!.experience)
    }

    @Test
    @DisplayName("bad xp is reported and left unset")
    fun badXpReportedLeftUnset() {
        val violations = mutableListOf<String>()
        val config = config(block = "OAK_LOG")
        every { config.getStringOrNull("xp") } returns "lots"

        assertNull(MinionBlockLoader(lookup).load("oak", config, context(violations))!!.experience)
        assertEquals(listOf("xp"), violations)
    }

    @Test
    fun `no xp leaves it unset`() {
        assertNull(MinionBlockLoader(lookup).load("oak", config(block = "OAK_LOG"), context())!!.experience)
    }
}
