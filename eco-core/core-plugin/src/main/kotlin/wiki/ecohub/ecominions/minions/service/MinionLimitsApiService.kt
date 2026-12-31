package wiki.ecohub.ecominions.minions.service

import org.bukkit.OfflinePlayer
import wiki.ecohub.ecominions.api.island.MinionIsland
import wiki.ecohub.ecominions.api.minion.LimitBreach
import wiki.ecohub.ecominions.api.minion.Minion as ApiMinion
import wiki.ecohub.ecominions.api.minion.MinionDefinition as ApiMinionDefinition
import wiki.ecohub.ecominions.api.minion.MinionLimitsManager
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.core.islands.IslandLimits

/** The public placement limits, over the player, island, type and minion caps. */
class MinionLimitsApiService(
    private val minions: MinionService,
    private val islandLimits: IslandLimits,
    private val limits: MinionLimits,
    private val resolver: MinionResolver
) : MinionLimitsManager {

    override fun countOwnedBy(player: OfflinePlayer): Int = minions.placed.count(player.uniqueId)

    override fun placementLimit(player: OfflinePlayer): Int = limits.players.limitFor(player)

    override fun islandLimit(island: MinionIsland): Int = islandLimits.limitFor(island)

    override fun typeLimit(player: OfflinePlayer, type: MinionType): Int =
        limits.owners.capsFor(player.uniqueId).typeCap(type)

    override fun minionLimit(player: OfflinePlayer, type: ApiMinionDefinition): Int =
        limits.owners.capsFor(player.uniqueId).minionCap(type.id)

    override fun limitBreach(minion: ApiMinion): LimitBreach? = limits.breachOf(resolver.minion(minion))
}
