package com.exanthiax.ecominions.core.islands

import com.exanthiax.ecominions.api.island.MinionIsland
import com.exanthiax.ecominions.core.config.SettingsHolder
import com.exanthiax.ecominions.minions.model.MinionSettings
import org.bukkit.entity.Player
import wiki.ecohub.core.platform.highestNumericalPermission
import java.util.UUID

/**
 * How many minions an island may hold.
 *
 * The limit comes from the island owner's permissions, so it is only known while the owner is
 * online. Each answer is cached on the [IslandMinionIndex] and used while the owner is away, and
 * an island never seen with its owner online gets the default rather than no limit.
 */
class IslandLimits(
    private val settings: SettingsHolder<MinionSettings>,
    private val index: IslandMinionIndex,
    private val onlinePlayer: (UUID) -> Player?
) {
    fun limitFor(island: MinionIsland): Int {
        val current = settings.value
        val owner = island.owner?.let(onlinePlayer)
        return when {
            !current.islandLimitsEnabled -> Int.MAX_VALUE
            owner == null -> index.cachedLimit(island) ?: current.defaultIslandLimit
            !current.islandPermissionOverrides -> current.defaultIslandLimit.also { index.cacheLimit(island, it) }
            else -> owner.highestNumericalPermission(LIMIT_PREFIX, current.defaultIslandLimit.toDouble())
                .toInt()
                .coerceAtLeast(current.defaultIslandLimit)
                .also { index.cacheLimit(island, it) }
        }
    }

    fun isFull(island: MinionIsland): Boolean = index.count(island) >= limitFor(island)

    private companion object {
        const val LIMIT_PREFIX = "ecominions.island-limit"
    }
}
