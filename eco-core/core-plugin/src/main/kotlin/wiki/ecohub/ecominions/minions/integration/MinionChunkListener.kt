package wiki.ecohub.ecominions.minions.integration

import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.world.EntitiesLoadEvent
import org.bukkit.event.world.EntitiesUnloadEvent
import wiki.ecohub.ecominions.minions.service.MinionHydrationService

/** Loads minions back out of the world as their chunks' entities come and go. */
class MinionChunkListener(
    private val minions: MinionHydrationService
) : Listener {

    @EventHandler
    fun onEntitiesLoad(event: EntitiesLoadEvent) {
        minions.hydrateEntities(event.entities)
    }

    @EventHandler
    fun onEntitiesUnload(event: EntitiesUnloadEvent) {
        minions.dehydrateEntities(event.entities)
    }
}
