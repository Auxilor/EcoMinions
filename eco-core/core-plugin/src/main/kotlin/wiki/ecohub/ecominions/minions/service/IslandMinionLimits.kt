package wiki.ecohub.ecominions.minions.service

import org.bukkit.Location
import org.bukkit.entity.Player
import wiki.ecohub.ecominions.api.island.MinionIsland
import wiki.ecohub.ecominions.api.minion.LimitBreach
import wiki.ecohub.ecominions.api.minion.LimitScope
import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.core.islands.IslandLimits
import wiki.ecohub.ecominions.core.islands.IslandMinionIndex
import wiki.ecohub.ecominions.minions.model.MinionSettings
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Holds the minions of each island to its cap, ranked in placement order. */
class IslandMinionLimits(
    private val settings: SettingsHolder<MinionSettings>,
    private val islandIndex: IslandMinionIndex,
    private val islandLimits: IslandLimits,
    private val islandAt: (Location) -> MinionIsland?
) {
    private val islandRanks = ConcurrentHashMap<String, Map<UUID, LimitBreach>>()
    private val minionIslands = ConcurrentHashMap<UUID, List<MinionIsland>>()

    /** The breach one more minion on [island] would cause; admins skip the island limit. */
    fun placementBreach(placer: Player, island: () -> MinionIsland?): LimitBreach? {
        val checked = settings.value.islandLimitsEnabled && !placer.hasPermission(MINION_ADMIN_PERMISSION)
        val full = if (checked) island()?.takeIf { islandLimits.isFull(it) } else null
        return full?.let {
            LimitBreach(scope = LimitScope.ISLAND, count = islandIndex.count(it) + 1, max = islandLimits.limitFor(it))
        }
    }

    /** The island limit holding [minion] back, or null when none does. */
    fun breachOf(minion: Minion): LimitBreach? {
        val island = if (settings.value.islandLimitsEnabled) {
            minionIslands.computeIfAbsent(minion.uuid) { listOfNotNull(islandAt(minion.entity.location)) }.firstOrNull()
        } else {
            null
        }
        return island?.let { found ->
            islandRanks.computeIfAbsent("${found.provider}:${found.id}") { rankIsland(found) }[minion.uuid]
        }
    }

    fun invalidateRanks() {
        islandRanks.clear()
    }

    fun invalidateAll() {
        islandRanks.clear()
        minionIslands.clear()
    }

    private fun rankIsland(island: MinionIsland): Map<UUID, LimitBreach> {
        val minions = islandIndex.minionsOn(island)
        val cap = islandLimits.limitFor(island)
        return minions.drop(cap).associateWith {
            LimitBreach(scope = LimitScope.ISLAND, count = minions.size, max = cap)
        }
    }
}
