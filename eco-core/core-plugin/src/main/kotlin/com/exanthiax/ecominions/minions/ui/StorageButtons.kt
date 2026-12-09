package com.exanthiax.ecominions.minions.ui

import com.exanthiax.ecominions.api.minion.MinionType
import com.exanthiax.ecominions.core.placeholders.TemplateContext
import com.exanthiax.ecominions.core.text.Messages
import com.exanthiax.ecominions.fuel.service.FuelService
import com.exanthiax.ecominions.minions.model.MenuSettings
import com.exanthiax.ecominions.minions.model.MinionDefinition
import com.exanthiax.ecominions.minions.model.accepts
import com.exanthiax.ecominions.minions.service.Minion
import com.exanthiax.ecominions.minions.service.MinionCollectService
import com.exanthiax.ecominions.minions.service.MinionInput
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.config.Config
import wiki.ecohub.game.entity.isReachableOrWarn
import wiki.ecohub.modules.menus.helper.slot
import wiki.ecohub.modules.menus.slot.Slot

/** The main menu's storage area slots and the buttons that empty the storage. */
class StorageButtons(
    private val messages: Messages,
    private val chrome: MenuChrome,
    private val storageView: MinionStorageView,
    private val collector: MinionCollectService,
    private val input: MinionInput,
    private val fuels: FuelService
) {
    fun emptySlotItem(definition: MinionDefinition): ItemStack =
        if (input.takesInput(definition)) {
            chrome.inputFillerItem(acceptedNames(definition))
        } else {
            chrome.fillerItem()
        }

    fun storageSlot(player: Player, minion: Minion, shown: ItemStack, sample: ItemStack?): Slot =
        slot(shown) {
            val takesInput = input.takesInput(minion.state.definition)
            if (takesInput || sample != null) {
                onLeftClick { event, _, menu ->
                    if (minion.entity.isReachableOrWarn(MINION_MENU_ACTION)) {
                        when {
                            event.cursor.type == Material.AIR -> sample?.let { withdraw(player, minion, it) }
                            takesInput -> deposit(player, minion, event.cursor)
                        }
                        menu.refresh(player)
                    }
                }
            }
        }

    // Refreshed here as well as on the loop so the storage area empties
    // the moment it is clicked, not on the next tick of the loop.
    fun collectAllSlot(player: Player, minion: Minion, section: Config): Slot =
        slot({ _, _ -> button(minion, section, Material.HOPPER, "collect-all") }) {
            onLeftClick { _, _, menu ->
                val collected = if (minion.entity.isReachableOrWarn(MINION_MENU_ACTION)) {
                    collector.collect(player, minion)
                } else {
                    null
                }
                if (collected != null) {
                    if (collected == 0 && minion.usedStorage > 0) {
                        player.sendMessage(messages.line("messages.inventory-full"))
                    } else {
                        player.sendMessage(
                            messages.line("messages.collected", TemplateContext.of("count" to collected))
                        )
                    }
                    menu.refresh(player)
                }
            }
        }

    fun showsDropAll(current: MenuSettings, minion: Minion): Boolean =
        current.showDropAll &&
            minion.state.definition.type != MinionType.COLLECTOR &&
            messages.has("gui.main.drop-all.name")

    fun dropAllSlot(player: Player, minion: Minion, section: Config): Slot =
        slot({ _, _ -> button(minion, section, Material.DROPPER, "drop-all") }) {
            onLeftClick { _, _, menu ->
                val dropped = if (minion.entity.isReachableOrWarn(MINION_MENU_ACTION)) {
                    collector.drop(player, minion)
                } else {
                    null
                }
                if (dropped != null) {
                    player.sendMessage(messages.line("messages.dropped", TemplateContext.of("count" to dropped)))
                    menu.refresh(player)
                }
            }
        }

    fun storedExperienceSlot(player: Player, minion: Minion, section: Config): Slot =
        slot({ _, _ -> button(minion, section, Material.EXPERIENCE_BOTTLE, "stored-xp") }) {
            onLeftClick { _, _, menu ->
                if (minion.entity.isReachableOrWarn(MINION_MENU_ACTION)) {
                    val claimed = collector.claimExperience(player, minion)
                    player.sendMessage(
                        if (claimed > 0) {
                            messages.line("messages.claimed-xp", TemplateContext.of("amount" to claimed))
                        } else {
                            messages.line("messages.no-stored-xp")
                        }
                    )
                    menu.refresh(player)
                }
            }
        }

    private fun acceptedNames(definition: MinionDefinition): List<String> =
        definition.breeder?.run { food.map { storageView.nameOf(it.getItem()) } }
            ?: fuels.all().filter { definition.feeder?.accepts(it) == true }.map { it.displayName }

    private fun withdraw(player: Player, minion: Minion, sample: ItemStack) {
        if (collector.withdraw(player, minion, sample) == 0 && minion.storage.countSimilar(sample) > 0) {
            player.sendMessage(messages.line("messages.inventory-full"))
        }
    }

    private fun deposit(player: Player, minion: Minion, cursor: ItemStack) {
        when (val result = input.deposit(player, minion, cursor)) {
            MinionInput.Deposit.Refused -> player.sendMessage(messages.line("messages.input-not-accepted"))
            MinionInput.Deposit.Cancelled -> Unit
            is MinionInput.Deposit.Accepted -> shrink(player, cursor, result.moved)
        }
    }

    private fun shrink(player: Player, cursor: ItemStack, moved: Int) {
        if (moved == 0) {
            player.sendMessage(messages.line("messages.input-storage-full"))
        } else {
            val left = cursor.amount - moved
            player.setItemOnCursor(if (left <= 0) null else cursor.clone().apply { amount = left })
        }
    }

    private fun button(minion: Minion, section: Config, default: Material, key: String): ItemStack {
        val context = minion.menuContext()
        return chrome.named(
            chrome.buttonItem(section, default),
            messages.line("gui.main.$key.name", context),
            messages.lines("gui.main.$key.lore", context)
        )
    }
}
