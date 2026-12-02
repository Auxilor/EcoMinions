package com.exanthiax.ecominions.api.impl

import com.exanthiax.ecominions.api.menu.MenusManager
import com.exanthiax.ecominions.minions.service.Minion
import com.exanthiax.ecominions.minions.service.MinionService
import com.exanthiax.ecominions.minions.ui.MainMenu
import com.exanthiax.ecominions.minions.ui.TypeSelectMenu
import com.exanthiax.ecominions.upgrades.ui.UpgradeListMenu
import org.bukkit.entity.Player
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.game.entity.runOwned
import com.exanthiax.ecominions.api.minion.Minion as ApiMinion

/**
 * The public menus API. The menus fire their own open and close events.
 *
 * Each menu opens on the player's own region.
 */
class MenusManagerImpl(
    private val mainMenu: MainMenu,
    private val upgradeListMenu: UpgradeListMenu,
    private val typeSelectMenu: TypeSelectMenu,
    private val minions: MinionService,
    private val plugin: EcoPlugin
) : MenusManager {

    override fun openMain(player: Player, minion: ApiMinion) {
        val resolved = resolve(minion)
        player.runOwned(plugin) { mainMenu.open(player, resolved) }
    }

    override fun openUpgrades(player: Player, minion: ApiMinion) {
        val resolved = resolve(minion)
        player.runOwned(plugin) { upgradeListMenu.open(player, resolved) }
    }

    override fun openTypeSelect(player: Player) {
        player.runOwned(plugin) { typeSelectMenu.open(player) }
    }

    override fun close(player: Player) {
        player.runOwned(plugin) { player.closeInventory() }
    }

    private fun resolve(minion: ApiMinion): Minion =
        minions.getByUuid(minion.uuid)
            ?: throw IllegalArgumentException("Minion ${minion.uuid} is not loaded")
}
