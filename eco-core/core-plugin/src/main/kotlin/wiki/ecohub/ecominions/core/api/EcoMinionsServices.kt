package wiki.ecohub.ecominions.core.api

import wiki.ecohub.ecominions.api.EcoMinionsApi
import wiki.ecohub.ecominions.api.fuel.FuelsManager
import wiki.ecohub.ecominions.api.island.IslandsManager
import wiki.ecohub.ecominions.api.menu.MenusManager
import wiki.ecohub.ecominions.api.minion.MinionActionsManager
import wiki.ecohub.ecominions.api.minion.MinionItemsManager
import wiki.ecohub.ecominions.api.minion.MinionLimitsManager
import wiki.ecohub.ecominions.api.minion.MinionPlacementManager
import wiki.ecohub.ecominions.api.minion.MinionsManager
import wiki.ecohub.ecominions.api.upgrade.UpgradesManager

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
