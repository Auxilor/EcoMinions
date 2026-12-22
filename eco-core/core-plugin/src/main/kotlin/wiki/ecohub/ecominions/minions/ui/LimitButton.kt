package wiki.ecohub.ecominions.minions.ui

import org.bukkit.Material
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.service.MinionLimits
import wiki.ecohub.modules.menus.helper.slot
import wiki.ecohub.modules.menus.slot.Slot

/** The main menu's button that shows whether a placement limit holds the minion back. */
class LimitButton(
    private val chrome: MenuChrome,
    private val limits: MinionLimits
) {
    private val messages = chrome.messages

    /** Whether any limit worth showing is in use. */
    val isShown: Boolean
        get() = limits.inUse()

    fun slot(minion: Minion): Slot =
        slot({ _, _ ->
            val limited = minion.state.limitedSince != null
            chrome.named(
                if (limited) Material.BARRIER else Material.PAPER,
                messages.line("gui.main.limit.name", minion.menuContext()),
                messages.lines(
                    if (limited) "gui.main.limit.limited-lore" else "gui.main.limit.active-lore",
                    minion.menuContext()
                )
            )
        })
}
