package wiki.ecohub.ecominions.minions.service

import org.bukkit.Bukkit
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.Entity
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.ecominions.api.event.MinionLoadEvent
import wiki.ecohub.ecominions.api.event.MinionUnloadEvent
import wiki.ecohub.ecominions.core.event.EventDispatcher
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.game.world.runOwnedAt

/** Turns stands in the world into live minions as they load, and saves them as they unload. */
class MinionHydrationService(
    private val minions: MinionService,
    private val factory: MinionFactory,
    private val repository: MinionStateRepository,
    private val activity: MinionActivityService,
    private val events: EventDispatcher,
    private val plugin: EcoPlugin
) {
    /**
     * Each chunk is hydrated on the region that owns it. Runs on every reload,
     * as minion types only exist once configs have loaded; live minions are skipped.
     */
    fun hydrateLoadedWorlds() {
        for (world in Bukkit.getWorlds()) {
            for (chunk in world.loadedChunks) {
                world.runOwnedAt(chunkX = chunk.x, chunkZ = chunk.z, plugin = plugin) {
                    if (world.isChunkLoaded(chunk.x, chunk.z)) {
                        hydrateEntities(chunk.entities.asList())
                    }
                }
            }
        }
    }

    fun hydrateEntities(entities: List<Entity>) {
        for (entity in entities) {
            if (entity is ArmorStand) {
                hydrate(entity)
            }
        }
    }

    private fun hydrate(stand: ArmorStand): Minion? =
        minions.live.getByEntity(stand)
            ?: repository.read(stand.persistentDataContainer)?.let { state -> hydrate(stand, state) }

    private fun hydrate(stand: ArmorStand, state: MinionState): Minion {
        val minion = factory.create(state.copy(uuid = state.uuid ?: stand.uniqueId), stand)
        minion.mining.seeded += repository.readSeeded(stand)

        val registered = minions.register(minion)
        minions.refreshEffects(registered)
        if (activity.isActive(registered)) {
            activity.resume(registered)
        }
        events.dispatch(MinionLoadEvent(registered))
        return registered
    }

    /** Persists and drops every minion in [entities]; they rehydrate when they load again. */
    fun dehydrateEntities(entities: List<Entity>) {
        for (entity in entities) {
            val minion = minions.live.getByEntity(entity) ?: continue
            events.dispatch(MinionUnloadEvent(minion))
            activity.markIdle(minion)
            repository.save(minion)
            minions.unregister(minion)
        }
    }

    fun shutdownAll() {
        val now = System.currentTimeMillis()
        for (minion in minions.live.all().toList()) {
            activity.markIdle(minion, now)
            repository.save(minion)
            minion.hologram?.remove()
        }
        minions.live.clear()
    }
}
