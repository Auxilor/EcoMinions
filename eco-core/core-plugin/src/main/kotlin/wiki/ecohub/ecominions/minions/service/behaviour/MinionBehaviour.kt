package wiki.ecohub.ecominions.minions.service.behaviour

import org.bukkit.Material
import org.bukkit.block.Block
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.minions.model.MinionBlock
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.service.activity.BlockActivity

/**
 * What one [wiki.ecohub.ecominions.minions.model.MinionType] actually does.
 *
 * Hooks on the points where [wiki.ecohub.ecominions.minions.service.activity.BlockActivity]
 * needs one type to differ from another: what a minion does before it mines,
 * what happens to a block after it is broken, and what it does when there is
 * nothing in range to break.
 */
interface MinionBehaviour {
    /**
     * Called before the minion looks for something to break.
     *
     * @return true if the behaviour used this cycle, so nothing is mined on it.
     * Self-seeding types place their block here: seeding after the search for
     * a target would only ever run on an area with nothing left in it, which is
     * how a self-seeder ends up stuck at a few blocks. After a seeding cycle the
     * next one mines if it can, so output starts before the area is full.
     */
    fun onBeforeMine(minion: Minion, now: Long): Boolean = false

    /**
     * Called once the drops have been taken and the block is ready to be dealt
     * with. Implementations own what the block becomes: air, a regen entry, or
     * a replanted seedling.
     *
     * @param minion The minion that broke [block].
     * @param block The block that was broken.
     * @param definition What [block] is, or null if nothing defines it.
     * @param original The material the block was before it was broken, needed
     * because [block] has already been emptied of its drops.
     * @param now The current tick.
     */
    fun onBlockBroken(minion: Minion, block: Block, definition: MinionBlock?, original: Material, now: Long)

    /**
     * Called when the minion has nothing in range to break.
     *
     * @return true if the minion is busy (planting, waiting for growth), so it
     * idles rather than reporting that it is blocked.
     */
    fun onIdle(minion: Minion, now: Long): Boolean

    /**
     * @return true if the minion could stock its own area, so an area with
     * nothing to mine yet still counts as work.
     */
    fun canStock(minion: Minion): Boolean
}
