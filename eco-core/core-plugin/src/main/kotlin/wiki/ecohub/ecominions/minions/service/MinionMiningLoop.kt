package wiki.ecohub.ecominions.minions.service

import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.ecominions.core.lifecycle.MinionClock
import wiki.ecohub.ecominions.core.lifecycle.Tickable
import wiki.ecohub.game.entity.runOwned

/**
 * Ticks every live minion from one repeating task, rather than
 * scheduling four tasks per placed minion.
 *
 * The loop itself runs on the global region; each minion's mining is handed to
 * the region that owns its stand, and the tick is read once here so every minion
 * is measured against the same clock.
 *
 * On its region each minion is first reconciled, so a minion whose activity changed
 * without an event is resumed or stamped idle before it mines. Only an unowned minion,
 * or one that is idle and already stamped, is skipped without a hop.
 */
class MinionMiningLoop(
    private val minions: MinionService,
    private val ticker: MinionTicker,
    private val activity: MinionActivityService,
    private val plugin: EcoPlugin
) : Tickable {

    override val tickInterval = 1L

    override fun tick() {
        val now = MinionClock.advance()
        for (minion in minions.live.all()) {
            if (minion.state.owner == null || isResting(minion)) {
                continue
            }
            minion.entity.runOwned(plugin) {
                if (activity.reconcile(minion)) {
                    ticker.tick(minion, now)
                }
            }
        }
    }

    private fun isResting(minion: Minion): Boolean =
        minion.state.shutdownTimestamp != null && !activity.isActive(minion) && !activity.needsReconcile(minion)
}
