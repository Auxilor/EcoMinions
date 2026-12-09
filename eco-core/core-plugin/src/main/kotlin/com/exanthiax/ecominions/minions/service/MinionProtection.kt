package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.libreforge.ownerPlayer
import org.bukkit.block.Block
import org.bukkit.entity.Player
import wiki.ecohub.provider.protection.ExternalAntigriefService

/**
 * Whether a minion may work a block: the player it works for must be able to build
 * there, unless its type bypasses antigrief. With nobody to ask, nothing is allowed.
 *
 * Protection plugins are slow to ask and a work area is scanned every cycle,
 * so answers are cached per minion and asked again after [RECHECK_MILLIS], in
 * case a claim beside the minion changed.
 */
class MinionProtection(
    private val builderOf: (Minion) -> Player? = { it.ownerPlayer() },
    private val canBuild: (Player, Block) -> Boolean = { player, block ->
        ExternalAntigriefService.canBreakBlock(player, block) && ExternalAntigriefService.canPlaceBlock(player, block)
    },
    private val clock: () -> Long = System::currentTimeMillis
) {
    fun allows(minion: Minion, block: Block): Boolean {
        if (minion.state.definition.bypassAntigrief) {
            return true
        }
        val mining = minion.mining
        val now = clock()
        if (now - mining.protectionCheckedAt >= RECHECK_MILLIS) {
            mining.protectedBlocks.clear()
            mining.protectionCheckedAt = now
        }
        val builder = builderOf(minion)
        return builder != null && cachedCanBuild(mining, builder, block)
    }

    private fun cachedCanBuild(mining: MiningState, builder: Player, block: Block): Boolean {
        if (mining.protectionBuilder != builder.uniqueId) {
            mining.protectedBlocks.clear()
            mining.protectionBuilder = builder.uniqueId
        }
        return mining.protectedBlocks.getOrPut(BlockPositions.pack(block.location)) { canBuild(builder, block) }
    }

    private companion object {
        const val RECHECK_MILLIS = 60_000L
    }
}
