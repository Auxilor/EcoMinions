package wiki.ecohub.ecominions.minions.service

import io.mockk.every
import io.mockk.mockk
import org.bukkit.Material
import org.bukkit.block.data.Ageable
import org.bukkit.block.data.BlockData
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.ecominions.minions.MinionDefinitionFixture
import wiki.ecohub.ecominions.minions.model.MinionBlock
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.model.TargetSet
import wiki.ecohub.ecominions.testsupport.FakeBlockLookup
import wiki.ecohub.ecominions.testsupport.FakeWorld

class MiningTargetFinderTest {

    private val finder = MiningTargetFinder()

    /** The default three-block box is exactly the one every type had before height existed. */
    @Test
    @DisplayName("a height of three scans one below the minion up to one above")
    fun heightThreeScansOneBelowMinion() {
        val world = FakeWorld()
        world.set(x = 1, y = -1, z = 0, material = Material.OAK_LOG)

        assertEquals(-1, finder.find(minionAt(world, height = 3))?.y)

        world.set(x = 1, y = -1, z = 0, material = Material.AIR)
        world.set(x = 1, y = 1, z = 0, material = Material.OAK_LOG)

        assertEquals(1, finder.find(minionAt(world, height = 3))?.y)
    }

    /** The top log of a self-seeded tree sits four above the minion, and used to be left floating. */
    @Test
    @DisplayName("a taller height reaches the top log of a tree")
    fun tallerHeightReachesTopLogTree() {
        val world = FakeWorld()
        world.set(x = 1, y = 4, z = 0, material = Material.OAK_LOG)

        assertEquals(4, finder.find(minionAt(world, height = 6))?.y)
    }

    @Test
    @DisplayName("a block above the configured height is out of reach")
    fun blockAboveConfiguredHeightOut() {
        val world = FakeWorld()
        world.set(x = 1, y = 4, z = 0, material = Material.OAK_LOG)

        assertNull(finder.find(minionAt(world, height = 3)))
    }

    /** Height only ever grows the box upward - the floor stays one block below. */
    @Test
    @DisplayName("height never reaches further down than one block")
    fun heightNeverReachesFurtherDown() {
        val world = FakeWorld()
        world.set(x = 1, y = -2, z = 0, material = Material.OAK_LOG)

        assertNull(finder.find(minionAt(world, height = 12)))
    }

    @Test
    @DisplayName("blocks outside the horizontal radius are ignored")
    fun blocksOutsideHorizontalRadius() {
        val world = FakeWorld()
        world.set(x = 3, y = 0, z = 0, material = Material.OAK_LOG)

        assertNull(finder.find(minionAt(world, radius = 1, height = 6)))
    }

    /**
     * The regen marker is a real block, and a stone minion's targets include the
     * material it is made of. Mining it would hand the minion free drops on
     * every cycle and the regen delay would pace nothing.
     */
    @Test
    @DisplayName("a block waiting on regen is not a target")
    fun blockWaitingRegenNotTarget() {
        val world = FakeWorld()
        world.set(x = 1, y = 0, z = 0, material = Material.OAK_LOG)
        val minion = minionAt(world, height = 3)
        minion.mining.regenQueue += MiningState.RegenEntry(
            location = world.blockAt(x = 1, y = 0, z = 0).location,
            regenData = mockk<BlockData>(),
            surfaceBlock = null,
            regenAt = 100L
        )

        assertNull(finder.find(minion))
    }

    @Test
    @DisplayName("a block the owner cannot build at is not a target")
    fun blockOwnerCannotBuildAtNot() {
        val world = FakeWorld()
        world.set(x = 1, y = 0, z = 0, material = Material.OAK_LOG)
        world.set(x = -1, y = 0, z = 0, material = Material.OAK_LOG)
        val protectedFinder = MiningTargetFinder { _, block -> block.x != 1 }

        repeat(10) { assertEquals(-1, protectedFinder.find(minionAt(world, height = 3))?.x) }
    }

    @Test
    @DisplayName("a box with floor zero starts at the minion's own level")
    fun boxFloorZeroStartsAtMinionOwn() {
        val world = FakeWorld()
        world.set(x = 1, y = -1, z = 0, material = Material.OAK_LOG)

        assertNull(finder.find(minionAt(world, height = 1, floorOffset = 0)))

        world.set(x = 1, y = 0, z = 0, material = Material.OAK_LOG)

        assertEquals(0, finder.find(minionAt(world, height = 1, floorOffset = 0))?.y)
    }

    @Test
    @DisplayName("a raised floor moves the whole box up")
    fun raisedFloorMovesWholeBoxUp() {
        val world = FakeWorld()
        world.set(x = 1, y = 1, z = 0, material = Material.OAK_LOG)
        world.set(x = 1, y = 2, z = 0, material = Material.OAK_LOG)

        assertEquals(2, finder.find(minionAt(world, height = 1, floorOffset = 2))?.y)
    }

    @Test
    @DisplayName("a young column is cut at its base once it has grown")
    fun youngColumnIsCutAtBase() {
        val world = FakeWorld()
        val young = mockk<Ageable> {
            every { age } returns 0
            every { maximumAge } returns 15
        }
        world.set(x = 1, y = 0, z = 0, material = Material.SUGAR_CANE)
        world.setData(x = 1, y = 0, z = 0, data = young)
        val cane = targetOf(Material.SUGAR_CANE).copy(stackedColumn = true)
        val minion = minionAt(world, height = 3, target = cane)

        assertNull(finder.find(minion))

        world.set(x = 1, y = 1, z = 0, material = Material.SUGAR_CANE)

        assertEquals(0, finder.find(minion)?.y)
    }

    private fun minionAt(
        world: FakeWorld,
        radius: Int = 1,
        height: Int,
        floorOffset: Int = MinionDefinition.FALLBACK_FLOOR_OFFSET,
        target: MinionBlock = targetOf(Material.OAK_LOG)
    ): Minion {
        val type = MinionDefinitionFixture(
            targetBlocks = TargetSet(listOf(target)),
            baseStats = MinionDefinitionFixture().build().baseStats.copy(floorOffset = floorOffset)
        ).build()
        return mockk<Minion>().also { minion ->
            every { minion.state } returns mockk { every { definition } returns type }
            every { minion.stats.radius } returns radius
            every { minion.stats.height } returns height
            every { minion.entity } returns world.stand()
            every { minion.mining } returns MiningState()
        }
    }

    private fun targetOf(material: Material): MinionBlock = MinionBlock.regenDefault(
        id = material.name.lowercase(),
        lookup = material.name,
        block = FakeBlockLookup.testable(material)
    ).copy(vanillaMaterial = material)
}
