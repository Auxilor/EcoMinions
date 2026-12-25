package wiki.ecohub.ecominions.testsupport

import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.block.Block
import org.bukkit.block.BlockState
import org.bukkit.block.data.BlockData
import org.bukkit.entity.ArmorStand
import wiki.ecohub.ecominions.core.world.isSolidBlock
import java.util.concurrent.ConcurrentHashMap

/**
 * A block grid backed by a map, so block scans can be tested without a server.
 *
 * Coordinates are relative to the minion, which stands at the origin.
 */
class FakeWorld {
    private val blocks = ConcurrentHashMap<Triple<Int, Int, Int>, Material>()

    private val blockData = ConcurrentHashMap<Triple<Int, Int, Int>, BlockData>()

    init {
        mockkStatic("wiki.ecohub.ecominions.core.world.BlockSolidityKt")
    }

    val bukkit: World = mockk<World>().also { world ->
        every { world.getBlockAt(any<Int>(), any<Int>(), any<Int>()) } answers {
            blockAt(x = firstArg(), y = secondArg(), z = thirdArg())
        }
    }

    fun set(x: Int, y: Int, z: Int, material: Material) {
        blocks[Triple(first = x, second = y, third = z)] = material
    }

    fun setData(x: Int, y: Int, z: Int, data: BlockData) {
        blockData[Triple(first = x, second = y, third = z)] = data
    }

    fun typeAt(x: Int, y: Int, z: Int): Material = blocks[Triple(first = x, second = y, third = z)] ?: Material.AIR

    fun countOf(material: Material): Int = blocks.values.count { it == material }

    /** Every position holding [material], as (x, y, z). */
    fun positionsOf(material: Material): List<Triple<Int, Int, Int>> =
        blocks.filterValues { it == material }.keys.toList()

    /** Fills y = -1 across a 5x5 area, leaving everything above it as air. */
    fun fillFloor(material: Material = Material.STONE) {
        fillLayer(-1, material)
    }

    /** Fills one 5x5 layer, skipping the minion's own column at the origin. */
    fun fillLayer(y: Int, material: Material = Material.STONE) {
        for (x in -2..2) {
            for (z in -2..2) {
                if (y >= 0 && x == 0 && z == 0) {
                    continue
                }
                set(x, y, z, material)
            }
        }
    }

    // Real block data needs a running server; a test that needs it uses setData.
    // Drops need the item factory, which needs a server. Tests assert on
    // what the world looks like afterwards, not on the items.
    // A plain state: nothing in a fake world is a tile entity.
    fun blockAt(x: Int, y: Int, z: Int): Block = mockk<Block>().also { block ->
        every { block.x } returns x
        every { block.y } returns y
        every { block.z } returns z
        every { block.world } returns bukkit
        every { block.type } answers { typeAt(x, y, z) }
        every { block.isSolidBlock } answers { typeAt(x, y, z) != Material.AIR }
        every { block.isPassable } answers { typeAt(x, y, z) == Material.AIR || typeAt(x, y, z) == Material.WATER }
        every { block.type = any() } answers { set(x, y, z, firstArg()) }
        every { block.blockData } returns (blockData[Triple(first = x, second = y, third = z)] ?: mockk<BlockData>())
        every { block.getDrops() } returns emptyList()
        every { block.state } returns mockk<BlockState>()
        val location = mockk<Location>()
        every { block.location } returns location
        every { location.block } returns block
        every { location.world } returns bukkit
        every { location.blockX } returns x
        every { location.blockY } returns y
        every { location.blockZ } returns z
        every { location.add(any<Double>(), any<Double>(), any<Double>()) } returns location
    }

    /** An armour stand standing at the origin of this world. */
    fun stand(): ArmorStand = mockk<ArmorStand>().also { stand ->
        every { stand.world } returns bukkit
        every { stand.location } returns mockk<Location> {
            every { block } returns blockAt(0, 0, 0)
            every { blockX } returns 0
            every { blockY } returns 0
            every { blockZ } returns 0
        }
    }
}
