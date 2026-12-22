package wiki.ecohub.ecominions.minions.ui

import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent
import wiki.ecohub.config.Config
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.service.PlacementService
import wiki.ecohub.game.entity.isReachableOrWarn
import wiki.ecohub.game.entity.player.giveOrDrop
import wiki.ecohub.modules.menus.helper.slot
import wiki.ecohub.modules.menus.slot.Slot

/** The main menu's button that takes the minion back as an item. */
class PickupButton(
    private val chrome: MenuChrome,
    private val placement: PlacementService
) {
    private val messages = chrome.messages

    fun slot(player: Player, minion: Minion, section: Config): Slot {
        val item = chrome.named(
            chrome.buttonItem(section, Material.BARRIER),
            messages.line("gui.main.pickup.name"),
            messages.lines("gui.main.pickup.lore")
        )

        return slot(item) {
            onLeftClick { event, _ ->
                if (minion.entity.isReachableOrWarn(MINION_MENU_ACTION)) {
                    pickUp(player, minion, event)
                }
            }
        }
    }

    private fun pickUp(player: Player, minion: Minion, event: InventoryClickEvent) {
        val result = placement.pickUp(player, minion)
        if (result is PlacementService.PickUpResult.PickedUp) {
            player.giveOrDrop(result.item)
            player.sendMessage(messages.line("messages.picked-up"))
            event.whoClicked.closeInventory()
            return
        }
        val refusal = when (result) {
            PlacementService.PickUpResult.NotOwner -> "messages.not-owner"
            PlacementService.PickUpResult.NoIslandPermission -> "messages.no-island-permission"
            PlacementService.PickUpResult.Cancelled, is PlacementService.PickUpResult.PickedUp -> null
        }
        refusal?.let { player.sendMessage(messages.line(it)) }
    }
}
