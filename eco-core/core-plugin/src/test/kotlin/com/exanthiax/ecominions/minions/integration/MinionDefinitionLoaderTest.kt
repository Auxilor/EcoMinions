package com.exanthiax.ecominions.minions.integration

import com.exanthiax.ecominions.api.minion.MinionType
import com.exanthiax.ecominions.core.error.LoadContext
import com.exanthiax.ecominions.core.error.LoadReport
import com.exanthiax.ecominions.levelling.integration.LevellingLoader
import com.exanthiax.ecominions.minions.model.MinionBlock
import com.exanthiax.ecominions.minions.model.MinionModel
import com.exanthiax.ecominions.testsupport.FakeBlockLookup
import com.exanthiax.ecominions.testsupport.FakeItemLookup
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import org.bukkit.Material
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.config.Config
import wiki.ecohub.config.ConfigViolation
import wiki.ecohub.config.ViolationContext

/**
 * Covers the `type:` gate only.
 *
 * A successful load runs the whole loader, which evaluates `%level%` stat
 * expressions through eco's expression engine and so needs a server. The gate
 * rejects before reaching any of that, which is why these three cases are
 * testable here and a happy path is not.
 */
class MinionDefinitionLoaderTest {

    @Test
    fun `rejects a minion with no type`() {
        val violations = mutableListOf<String>()

        assertNull(load(type = null, context = context(violations)))
        assertEquals(listOf("type"), violations)
    }

    @Test
    fun `rejects a blank type`() {
        val violations = mutableListOf<String>()

        assertNull(load(type = "   ", context = context(violations)))
        assertEquals(listOf("type"), violations)
    }

    @Test
    @DisplayName("rejects an unknown type and lists what would have worked")
    fun rejectsUnknownTypeListsWhat() {
        val messages = mutableListOf<String>()

        assertNull(load(type = "wizard", context = context(messages = messages)))
        assertTrue(
            messages.single().contains("miner"),
            "the violation should list the valid types, was: ${messages.single()}"
        )
    }

    @Test
    @DisplayName("rejects a woodcutter aimed at something that is not a tree")
    fun rejectsWoodcutterAimedAt() {
        val messages = mutableListOf<String>()

        val loaded = load(
            type = "woodcutter",
            targets = listOf("DIAMOND_BLOCK"),
            blocks = FakeBlockLookup(mapOf("DIAMOND_BLOCK" to FakeBlockLookup.testable(Material.DIAMOND_BLOCK))),
            context = context(messages = messages)
        )

        assertNull(loaded, "a woodcutter would clear this block and never put it back")
        assertTrue(
            messages.single().contains("DIAMOND_BLOCK"),
            "the violation should name the offending block, was: ${messages.single()}"
        )
    }

    @Test
    @DisplayName("rejects a woodcutter whose target has a plant but no leaves")
    fun rejectsWoodcutterWhoseTarget() {
        val oak = MinionBlock.regenDefault(
            id = "oak",
            lookup = "OAK_LOG",
            block = FakeBlockLookup.testable(Material.OAK_LOG)
        )
            .copy(plant = FakeBlockLookup.testable(Material.OAK_SAPLING))

        val loaded = load(
            type = "woodcutter",
            targets = listOf("OAK_LOG"),
            blocks = FakeBlockLookup(mapOf("OAK_LOG" to FakeBlockLookup.testable(Material.OAK_LOG))),
            blockDefinition = { oak },
            context = context()
        )

        assertNull(loaded)
    }

    /**
     * A regression guard for the key `blockDefinition` is called with.
     *
     * `target-blocks` names a block id (`OAK_LOG`); the file defining it is
     * `oak.yml`, whose registry id is `oak`. Looking the catalog up by file name
     * finds nothing, every target degrades to a regen default with no plant, and
     * every woodcutter in the plugin is then rejected as "not a tree".
     *
     * The load still throws further down - stat expressions need a server - so
     * this asserts on the violation rather than on the returned definition.
     */
    @Test
    @DisplayName("resolves a block definition by its block id, not its file name")
    fun resolvesBlockDefinitionBlockId() {
        val oak = MinionBlock.regenDefault(
            id = "oak",
            lookup = "OAK_LOG",
            block = FakeBlockLookup.testable(Material.OAK_LOG)
        )
            .copy(
                plant = FakeBlockLookup.testable(Material.OAK_SAPLING),
                leaves = FakeBlockLookup.testable(Material.OAK_LEAVES)
            )
        val messages = mutableListOf<String>()

        runCatching {
            load(
                type = "woodcutter",
                targets = listOf("OAK_LOG"),
                blocks = FakeBlockLookup(mapOf("OAK_LOG" to FakeBlockLookup.testable(Material.OAK_LOG))),
                blockDefinition = { id -> oak.takeIf { id == "OAK_LOG" } },
                context = context(messages = messages)
            )
        }

        assertTrue(
            messages.none { it.contains("is not a tree") },
            "a properly defined oak was not recognised as a tree: $messages"
        )
    }

    /** Negative spacing has no meaning, and silently treating it as 0 would hide the typo. */
    @Test
    fun `rejects a negative spacing`() {
        val violations = mutableListOf<String>()
        val config = config("miner", listOf("COAL_ORE"))
        val placement = mockk<Config>(relaxed = true)
        every { placement.getIntOrNull("spacing") } returns -1
        every { config.getSubsection("placement") } returns placement
        val blocks = FakeBlockLookup(mapOf("COAL_ORE" to FakeBlockLookup.testable(Material.COAL_ORE)))

        val result = runCatching { loader(blocks).load("coal", config, context(violations)) }

        assertTrue("placement.spacing" in violations, "was: $violations, threw: ${result.exceptionOrNull()}")
    }

    private fun load(type: String?, context: LoadContext) =
        loader().load("coal", config(type), context)

    private fun load(
        type: String?,
        targets: List<String>,
        blocks: FakeBlockLookup,
        blockDefinition: (String) -> MinionBlock? = { null },
        context: LoadContext
    ) = loader(blocks, blockDefinition).load("coal", config(type, targets), context)

    private fun loader(
        blocks: FakeBlockLookup = FakeBlockLookup(),
        blockDefinition: (String) -> MinionBlock? = { null }
    ) = MinionDefinitionLoader(
        blocks = blocks,
        blockDefinition = blockDefinition,
        items = FakeItemLookup(),
        particles = ParticleSettingsLoader(),
        levelling = LevellingLoader(),
        autoPricingEnabled = { false },
        hardSlotCap = { 54 },
        compactorRecipe = { null },
        compactorRecipeIds = { emptyList() },
        upgradeIds = { emptyList() },
        fuels = mockk(relaxed = true)
    )

    @Test
    @DisplayName("floor-offset overrides the type default")
    fun floorOffsetOverridesType() {
        assertEquals(-1, MinionDefinitionLoader.floorOffset("-1", MinionType.FARMER, context()))
    }

    @Test
    @DisplayName("no floor-offset uses the type default")
    fun noFloorOffsetUsesTypeDefault() {
        assertEquals(0, MinionDefinitionLoader.floorOffset(null, MinionType.FARMER, context()))
        assertEquals(-1, MinionDefinitionLoader.floorOffset("  ", MinionType.MINER, context()))
    }

    @Test
    @DisplayName("a floor-offset that is not a whole number is reported and ignored")
    fun floorOffsetNotWholeNumber() {
        val violations = mutableListOf<String>()

        assertEquals(0, MinionDefinitionLoader.floorOffset("abc", MinionType.WOODCUTTER, context(violations)))
        assertEquals(listOf("placement.floor-offset"), violations)
    }

    private fun config(type: String?, targets: List<String> = emptyList()): Config {
        val config = mockk<Config>(relaxed = true)
        every { config.getStringOrNull("type") } returns type
        every { config.getStrings("target-blocks") } returns targets
        return config
    }

    private fun context(
        violations: MutableList<String> = mutableListOf(),
        messages: MutableList<String> = mutableListOf()
    ): LoadContext {
        val violationContext = mockk<ViolationContext>(relaxed = true)
        val captured = slot<ConfigViolation>()
        every { violationContext.log(capture(captured)) } answers {
            violations += captured.captured.param
            messages += captured.captured.message
        }
        return LoadContext(violationContext, LoadReport())
    }

    @Test
    fun `blank model keeps the stand`() {
        val violations = mutableListOf<String>()

        assertNull(MinionDefinitionLoader.model(null, context(violations)))
        assertNull(MinionDefinitionLoader.model(modelConfig(plugin = "model-engine", id = " "), context(violations)))
        assertEquals(emptyList<String>(), violations)
    }

    @Test
    fun `unknown model plugin reported`() {
        val violations = mutableListOf<String>()
        val messages = mutableListOf<String>()

        assertNull(
            MinionDefinitionLoader.model(
                modelConfig(plugin = "blockbench", id = "robot"),
                context(violations, messages)
            )
        )
        assertEquals(listOf("model.plugin"), violations)
        assertTrue(messages.single().contains("better-model"), "was: ${messages.single()}")
    }

    @Test
    fun `model reads plugin and id`() {
        val model = MinionDefinitionLoader.model(
            modelConfig(
                plugin = "Better-Model",
                id = "robot",
                animations = mapOf("idle" to "idle", "working" to "mine", "full" to "", "offline" to "sleep")
            ),
            context()
        )

        assertEquals(
            MinionModel(
                provider = MinionModel.Provider.BETTER_MODEL,
                id = "robot",
                idleAnimation = "idle",
                workingAnimation = "mine",
                fullAnimation = null,
                offlineAnimation = "sleep",
                blockedAnimation = null
            ),
            model
        )
    }

    private fun modelConfig(
        plugin: String,
        id: String,
        animations: Map<String, String> = emptyMap()
    ): Config {
        val config = mockk<Config>(relaxed = true)
        every { config.getString("plugin") } returns plugin
        every { config.getStringOrNull("id") } returns id
        for (state in listOf("idle", "working", "full", "offline", "blocked")) {
            every { config.getStringOrNull("animations.$state") } returns animations[state]
        }
        return config
    }

    @Test
    @DisplayName("a collector needs no target blocks")
    fun collectorNeedsNoTargetBlocks() {
        val violations = mutableListOf<String>()

        runCatching { load(type = "collector", context = context(violations)) }

        assertTrue("target-blocks" !in violations, "was: $violations")
    }

    @Test
    @DisplayName("target blocks on a collector are reported as unused")
    fun targetBlocksCollectorReported() {
        val messages = mutableListOf<String>()

        runCatching {
            load(
                type = "collector",
                targets = listOf("STONE"),
                blocks = FakeBlockLookup(mapOf("STONE" to FakeBlockLookup.testable(Material.STONE))),
                context = context(messages = messages)
            )
        }

        assertTrue(messages.any { it.contains("not used by type: collector") }, "was: $messages")
    }
}
