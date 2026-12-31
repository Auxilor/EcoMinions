package wiki.ecohub.ecominions.minions.integration

import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityCombustEvent
import org.bukkit.event.entity.EntityDeathEvent
import wiki.ecohub.ecominions.api.event.MinionLoadEvent
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.service.MinionService
import wiki.ecohub.ecominions.minions.service.activity.SlayerActivity

/** Wires slayer kills and spawned-mob bookkeeping to Bukkit events. */
class MinionSlayerListener(
    private val slayer: SlayerActivity,
    private val minions: MinionService
) : Listener {

    @EventHandler(priority = EventPriority.HIGHEST)
    fun onDeath(event: EntityDeathEvent) {
        if (!slayer.onDeath(event)) {
            slayer.forget(event.entity, minions.live::getByUuid)
        }
    }

    @EventHandler(ignoreCancelled = true)
    fun onCombust(event: EntityCombustEvent) {
        if (slayer.mobs.isSpawned(event.entity)) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onLoad(event: MinionLoadEvent) {
        (event.minion as? Minion)?.let(slayer.mobs::recount)
    }

    companion object {
        /** The listener keeping slayer mob counts in step, for this platform. */
        fun trackingListener(slayer: SlayerActivity, minions: MinionService): Listener =
            if (PaperMinionSlayerTrackingListener.isSupported) {
                PaperMinionSlayerTrackingListener(slayer, minions)
            } else {
                SpigotMinionSlayerTrackingListener(slayer, minions)
            }
    }
}
