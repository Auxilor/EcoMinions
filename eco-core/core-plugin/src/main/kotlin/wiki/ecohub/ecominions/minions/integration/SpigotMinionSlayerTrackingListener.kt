package wiki.ecohub.ecominions.minions.integration

import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityRemoveEvent
import org.bukkit.event.world.EntitiesLoadEvent
import wiki.ecohub.ecominions.minions.service.MinionService
import wiki.ecohub.ecominions.minions.service.activity.SlayerActivity

/**
 * Keeps slayer mob counts in step as mobs enter and leave the world, on Spigot. Removal covers
 * unloading too; mobs coming back arrive with their chunk's entities.
 */
class SpigotMinionSlayerTrackingListener(
    private val slayer: SlayerActivity,
    private val minions: MinionService
) : Listener {

    @EventHandler
    fun onRemove(event: EntityRemoveEvent) {
        slayer.forget(event.entity, minions.live::getByUuid)
    }

    @EventHandler
    fun onLoad(event: EntitiesLoadEvent) {
        for (entity in event.entities) {
            slayer.mobs.track(entity, minions.live::getByUuid)
        }
    }
}
