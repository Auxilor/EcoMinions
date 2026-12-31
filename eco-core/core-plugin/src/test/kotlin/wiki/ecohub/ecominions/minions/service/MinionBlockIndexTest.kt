package wiki.ecohub.ecominions.minions.service

import io.mockk.every
import io.mockk.mockk
import org.bukkit.Material
import org.bukkit.block.Block
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.ecominions.minions.integration.VanillaBlockDefaults
import wiki.ecohub.ecominions.minions.model.MinionBlock
import wiki.ecohub.ecominions.testsupport.FakeBlockLookup

class MinionBlockIndexTest {

    // No vanilla defaults, so each test sees only what it declares.
    private fun index(definitions: List<MinionBlock>) =
        MinionBlockIndex({ definitions }, VanillaBlockDefaults(FakeBlockLookup()))


    private val oak = MinionBlock.regenDefault(
        id = "oak",
        lookup = "OAK_LOG",
        block = FakeBlockLookup.testable(Material.OAK_LOG)
    )
    private val wheat = MinionBlock.regenDefault(
        id = "wheat",
        lookup = "WHEAT",
        block = FakeBlockLookup.testable(Material.WHEAT)
    )

    @Test
    fun `finds a definition by lookup`() {
        val index = index(listOf(oak, wheat))

        assertEquals(oak, index.forLookup("OAK_LOG"))
    }

    @Test
    @DisplayName("finds a definition whatever the case of the ID")
    fun findsDefinitionInAnyCase() {
        assertEquals(oak, index(listOf(oak)).forLookup("oak_log"))
    }

    @Test
    @DisplayName("returns null for an undefined lookup")
    fun returnsNullUndefinedLookup() {
        assertNull(index(listOf(oak)).forLookup("DIAMOND_ORE"))
    }

    @Test
    @DisplayName("finds a definition for a world block")
    fun findsDefinitionWorldBlock() {
        val index = index(listOf(oak, wheat))

        assertEquals(wheat, index.forBlock(blockOf(Material.WHEAT)))
    }

    @Test
    @DisplayName("returns null for a world block nothing defines")
    fun returnsNullWorldBlockNothing() {
        assertNull(index(listOf(oak)).forBlock(blockOf(Material.STONE)))
    }

    @Test
    @DisplayName("sees definitions added after construction")
    fun seesDefinitionsAddedAfter() {
        var definitions = listOf(oak)
        val index = MinionBlockIndex({ definitions }, VanillaBlockDefaults(FakeBlockLookup()))
        assertNull(index.forLookup("WHEAT"))

        definitions = listOf(oak, wheat)
        index.invalidate()

        assertEquals(wheat, index.forLookup("WHEAT"))
    }

    @Test
    @DisplayName("falls back to a built-in definition when nothing authored defines the block")
    fun fallsBackBuiltDefinition() {
        val defaults = VanillaBlockDefaults(
            FakeBlockLookup(
                mapOf(
                    "OAK_LOG" to FakeBlockLookup.testable(Material.OAK_LOG),
                    "OAK_SAPLING" to FakeBlockLookup.testable(Material.OAK_SAPLING),
                    "OAK_LEAVES" to FakeBlockLookup.testable(Material.OAK_LEAVES)
                )
            )
        )
        val index = MinionBlockIndex({ emptyList() }, defaults)

        assertNotNull(index.forLookup("OAK_LOG")?.plant, "the built-in oak should carry its sapling")
    }

    @Test
    @DisplayName("an authored definition overrides the built-in one")
    fun authoredDefinitionOverrides() {
        val defaults = VanillaBlockDefaults(
            FakeBlockLookup(mapOf("OAK_LOG" to FakeBlockLookup.testable(Material.OAK_LOG)))
        )
        val index = MinionBlockIndex({ listOf(oak) }, defaults)

        assertEquals(oak, index.forLookup("OAK_LOG"))
    }

    private fun blockOf(material: Material): Block {
        val block = mockk<Block>()
        every { block.type } returns material
        return block
    }
}
