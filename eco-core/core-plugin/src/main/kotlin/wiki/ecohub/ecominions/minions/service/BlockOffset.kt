package wiki.ecohub.ecominions.minions.service

import org.bukkit.block.Block

/** A block position relative to a minion. */
internal data class BlockOffset(val x: Int, val y: Int, val z: Int) {
    val distanceSquared: Int
        get() = x * x + y * y + z * z

    fun from(center: Block, minion: Minion): Block =
        minion.entity.world.getBlockAt(center.x + x, center.y + y, center.z + z)

    companion object {
        /** Every offset up to [radius] out at each of [heights], leaving out the columns up to [gap] away. */
        fun around(radius: Int, heights: IntRange, gap: Int): Sequence<BlockOffset> =
            (-radius..radius).asSequence().flatMap { x ->
                (-radius..radius).asSequence()
                    .filter { z -> x !in -gap..gap || z !in -gap..gap }
                    .flatMap { z -> heights.asSequence().map { y -> BlockOffset(x = x, y = y, z = z) } }
            }
    }
}
