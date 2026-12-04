package com.exanthiax.ecominions.minions.ui

import com.exanthiax.ecominions.core.placeholders.TemplateContext
import com.exanthiax.ecominions.core.text.Messages
import com.exanthiax.ecominions.fuel.service.FuelService
import com.exanthiax.ecominions.minions.service.Minion
import com.exanthiax.ecominions.minions.service.MinionFuelService
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.ItemStack
import wiki.ecohub.config.Config
import wiki.ecohub.game.entity.isReachableOrWarn
import wiki.ecohub.game.item.Items
import wiki.ecohub.modules.menus.menu.Menu
import wiki.ecohub.modules.menus.slot
import wiki.ecohub.modules.menus.slot.Slot

/**
 * The main menu's fuel button.
 *
 * Fuel goes in one item at a time, a stack at a time, or all at once.
 *
 * Dropping fuel onto this slot reaches the server as a click with the stack
 * held on the cursor, so that is what the click handlers read first; an
 * empty cursor, or something that is not fuel, falls back to taking fuel
 * out of the player's inventory.
 */
class FuelButton(
    private val messages: Messages,
    private val chrome: MenuChrome,
    private val fuels: FuelService,
    private val fuelling: MinionFuelService
) {
    fun slot(player: Player, minion: Minion, section: Config): Slot =
        slot({ _, _ -> fuelItem(minion, section) }) {
            onLeftClick { event, _, menu -> deposit(player, minion, event, menu, whole = true) }
            onRightClick { event, _, menu -> deposit(player, minion, event, menu, whole = false) }
            onShiftLeftClick { _, _, menu ->
                if (!minion.entity.isReachableOrWarn(MINION_MENU_ACTION)) {
                    return@onShiftLeftClick
                }
                announce(player, fuelling.fuelFrom(player, minion, limit = Int.MAX_VALUE))
                menu.refresh(player)
            }
        }

    private fun deposit(player: Player, minion: Minion, event: InventoryClickEvent, menu: Menu, whole: Boolean) {
        if (!minion.entity.isReachableOrWarn(MINION_MENU_ACTION)) {
            return
        }
        val applied = fromCursor(player, minion, event, whole)
            ?.takeUnless { it == MinionFuelService.Outcome.NoFuel }
            ?: fuelling.fuelFrom(player, minion)

        announce(player, applied)
        menu.refresh(player)
    }

    /** @return What the cursor stack fuelled, or null if the cursor is empty. */
    private fun fromCursor(
        player: Player,
        minion: Minion,
        event: InventoryClickEvent,
        whole: Boolean
    ): MinionFuelService.Outcome? {
        val cursor = event.cursor
        if (cursor == null || cursor.type == Material.AIR) {
            return null
        }

        val count = if (whole) cursor.amount else 1
        val outcome = fuelling.fuelFromItem(player, minion, cursor, count)
        if (outcome is MinionFuelService.Outcome.Applied) {
            // The click is cancelled before this runs, so the cursor is ours to
            // shrink: nothing else is going to take the items we just burnt.
            val left = cursor.amount - outcome.application.count
            player.setItemOnCursor(if (left <= 0) null else cursor.clone().apply { amount = left })
        }
        return outcome
    }

    private fun announce(player: Player, outcome: MinionFuelService.Outcome) {
        val applied = when (outcome) {
            is MinionFuelService.Outcome.Applied -> outcome.application
            MinionFuelService.Outcome.NoFuel -> {
                player.sendMessage(messages.line("messages.no-fuel"))
                return
            }
            MinionFuelService.Outcome.Cancelled -> return
        }
        player.sendMessage(
            messages.line(
                "messages.fuel-applied",
                TemplateContext.of(
                    "fuel_name" to applied.fuel.displayName,
                    "count" to applied.count
                )
            )
        )
    }

    private fun fuelItem(minion: Minion, section: Config): ItemStack {
        val active = fuels.activeFuelOf(minion)
        val lore = if (active == null) {
            messages.lines("gui.main.fuel.idle-lore")
        } else {
            messages.lines(
                "gui.main.fuel.active-lore",
                TemplateContext.of(
                    "fuel_name" to active.displayName,
                    "seconds" to fuels.remainingMillis(minion) / MILLIS_PER_SECOND,
                    "multiplier" to MULTIPLIER_FORMAT.format(active.speedMultiplier)
                )
            )
        }

        return chrome.named(
            active?.let { Items.lookup(it.itemLookup).getItem().type.takeIf { type -> type.isItem && !type.isAir } }
                ?.let { ItemStack(it) }
                ?: chrome.buttonItem(section, Material.COAL),
            messages.line("gui.main.fuel.name"),
            lore
        )
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1000L
        const val MULTIPLIER_FORMAT = "%.2fx"
    }
}
