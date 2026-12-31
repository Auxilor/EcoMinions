package wiki.ecohub.ecominions.minions.service

import org.bukkit.Bukkit
import org.bukkit.Material
import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.minions.model.MinionSettings

/** Clears what a minion leaves in the world when it is taken away. */
class MinionCleanup(private val settings: SettingsHolder<MinionSettings>) {
    fun clear(minion: Minion) {
        clearRegenMarkers(minion)
        if (settings.value.clearSeededOnPickup) {
            clearSeeded(minion)
        }
        removeSpawnedMobs(minion)
    }

    // A slayer's frozen mobs would stand forever without it.
    private fun removeSpawnedMobs(minion: Minion) {
        for (uuid in minion.mining.spawnedMobs.toList()) {
            Bukkit.getServer().getEntity(uuid)?.remove()
        }
        minion.mining.spawnedMobs.clear()
    }

    // Regen markers are real blocks; leaving them behind would grief the world.
    private fun clearRegenMarkers(minion: Minion) {
        val fallback = settings.value.regenMarkerFallback
        for (location in minion.mining.pendingRegen) {
            val block = location.block
            if (block.type == RegenService.MARKER_BLOCK) {
                block.type = fallback
            }
        }
        minion.mining.pendingRegen.clear()
    }

    // Clears what [minion] placed, leaving any spot a player has since built on.
    private fun clearSeeded(minion: Minion) {
        val definition = minion.state.definition
        val own = definition.placement.seedBlocks +
            definition.targetBlocks.definitions.flatMap { listOfNotNull(it.block, it.plant, it.leaves) }
        for (location in minion.mining.seeded) {
            val block = location.block
            val isClearable = block.type == Material.WATER || block.type == RegenService.MARKER_BLOCK
            if (isClearable || own.any { it.matches(block) }) {
                block.type = Material.AIR
            }
        }
        minion.mining.seeded.clear()
    }
}
