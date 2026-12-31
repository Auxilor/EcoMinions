package wiki.ecohub.ecominions.minions.integration

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import wiki.ecohub.core.plugin.startup.Prerequisite
import wiki.ecohub.ecominions.minions.service.MinionService
import wiki.ecohub.ecominions.minions.service.activity.SlayerActivity

/**
 * Keeps slayer mob counts in step as mobs enter and leave the world, on Paper and forks. Kept apart
 * from [SpigotMinionSlayerTrackingListener] so Spigot never loads the Paper events; only register
 * when [isSupported].
 */
class PaperMinionSlayerTrackingListener(
    private val slayer: SlayerActivity,
    private val minions: MinionService
) : Listener {

    @EventHandler
    fun onRemove(event: EntityRemoveFromWorldEvent) {
        slayer.forget(event.entity, minions.live::getByUuid)
    }

    @EventHandler
    fun onAdd(event: EntityAddToWorldEvent) {
        slayer.mobs.track(event.entity, minions.live::getByUuid)
    }

    companion object {
        val isSupported: Boolean
            get() = Prerequisite.HAS_PAPER.isMet
    }
}
