package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.api.island.MinionIsland
import com.exanthiax.ecominions.api.minion.LimitBreach
import com.exanthiax.ecominions.api.minion.MinionLimitsManager
import com.exanthiax.ecominions.api.minion.MinionType
import com.exanthiax.ecominions.core.islands.IslandLimits
import org.bukkit.OfflinePlayer
import com.exanthiax.ecominions.api.minion.Minion as ApiMinion
import com.exanthiax.ecominions.api.minion.MinionDefinition as ApiMinionDefinition

/** The public placement limits, over the player, island, type and minion caps. */
class MinionLimitsApiService(
    private val minions: MinionService,
    private val islandLimits: IslandLimits,
    private val limits: MinionLimits,
    private val resolver: MinionResolver
) : MinionLimitsManager {

    override fun countOwnedBy(player: OfflinePlayer): Int = minions.countOwnedBy(player)

    override fun placementLimit(player: OfflinePlayer): Int = minions.placementLimit(player)

    override fun islandLimit(island: MinionIsland): Int = islandLimits.limitFor(island)

    override fun typeLimit(player: OfflinePlayer, type: MinionType): Int = limits.capsFor(player.uniqueId).typeCap(type)

    override fun minionLimit(player: OfflinePlayer, type: ApiMinionDefinition): Int =
        limits.capsFor(player.uniqueId).minionCap(type.id)

    override fun limitBreach(minion: ApiMinion): LimitBreach? = limits.breachOf(resolver.minion(minion))
}
