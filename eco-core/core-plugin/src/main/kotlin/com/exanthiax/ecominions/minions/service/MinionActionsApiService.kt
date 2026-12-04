package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.api.minion.MinionActionsManager
import com.exanthiax.ecominions.levelling.service.MinionXpService
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import com.exanthiax.ecominions.api.minion.Minion as ApiMinion

/**
 * The public minion actions, over the services the menus, commands and effects use.
 *
 * Each call answers synchronously, so on Folia it runs where it is called and
 * logs once when that is not the minion's region.
 */
class MinionActionsApiService(
    private val xp: MinionXpService,
    private val compacting: MinionCompactService,
    private val selling: SellService,
    private val collector: MinionCollectService,
    private val identity: MinionIdentityService,
    private val resolver: MinionResolver
) : MinionActionsManager {

    override fun giveXp(minion: ApiMinion, amount: Double): Boolean = xp.grant(resolver.changing(minion), amount)

    override fun setLevel(minion: ApiMinion, level: Int): Boolean = xp.setLevel(resolver.changing(minion), level)

    override fun compact(minion: ApiMinion): Boolean = compacting.compact(resolver.changing(minion))

    override fun sell(minion: ApiMinion): Double = selling.sellStorage(resolver.changing(minion))

    override fun collect(minion: ApiMinion, player: Player): Int =
        collector.collect(player, resolver.changing(minion)) ?: 0

    override fun claimExperience(minion: ApiMinion, player: Player): Int =
        collector.claimExperience(player, resolver.changing(minion))

    override fun rename(minion: ApiMinion, name: String?): Boolean =
        identity.rename(null, resolver.changing(minion), name)

    override fun setOwner(minion: ApiMinion, player: OfflinePlayer?): Boolean =
        identity.setOwner(resolver.changing(minion), player)
}
