package com.exanthiax.ecominions.core.api

import com.exanthiax.ecominions.api.EcoMinionsApi
import com.exanthiax.ecominions.api.fuel.FuelsManager
import com.exanthiax.ecominions.api.island.IslandsManager
import com.exanthiax.ecominions.api.menu.MenusManager
import com.exanthiax.ecominions.api.minion.MinionActionsManager
import com.exanthiax.ecominions.api.minion.MinionItemsManager
import com.exanthiax.ecominions.api.minion.MinionLimitsManager
import com.exanthiax.ecominions.api.minion.MinionPlacementManager
import com.exanthiax.ecominions.api.minion.MinionsManager
import com.exanthiax.ecominions.api.upgrade.UpgradesManager

/** The API, as registered with the services manager. */
class EcoMinionsServices(
    private val minions: MinionManagers,
    private val upgrades: UpgradesManager,
    private val fuels: FuelsManager,
    private val menus: MenusManager,
    private val islands: IslandsManager
) : EcoMinionsApi {

    override fun minions(): MinionsManager = minions.minions

    override fun limits(): MinionLimitsManager = minions.limits

    override fun items(): MinionItemsManager = minions.items

    override fun placement(): MinionPlacementManager = minions.placement

    override fun actions(): MinionActionsManager = minions.actions

    override fun upgrades(): UpgradesManager = upgrades

    override fun fuels(): FuelsManager = fuels

    override fun menus(): MenusManager = menus

    override fun islands(): IslandsManager = islands
}
