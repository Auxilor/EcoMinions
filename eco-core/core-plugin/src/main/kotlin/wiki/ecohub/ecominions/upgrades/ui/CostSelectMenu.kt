package wiki.ecohub.ecominions.upgrades.ui

import org.bukkit.Material
import org.bukkit.entity.Player
import wiki.ecohub.ecominions.api.event.MinionCloseEvent
import wiki.ecohub.ecominions.api.event.MinionOpenEvent
import wiki.ecohub.ecominions.api.menu.MinionMenuType
import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.core.event.EventDispatcher
import wiki.ecohub.ecominions.core.placeholders.TemplateContext
import wiki.ecohub.ecominions.core.text.Messages
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.service.MinionUpgradeService
import wiki.ecohub.ecominions.minions.ui.MenuChrome
import wiki.ecohub.ecominions.upgrades.model.TierCost
import wiki.ecohub.ecominions.upgrades.model.Upgrade
import wiki.ecohub.ecominions.upgrades.model.UpgradeMenuSettings
import wiki.ecohub.ecominions.upgrades.model.UpgradeTier
import wiki.ecohub.game.entity.isReachableOrWarn
import wiki.ecohub.modules.menus.helper.addCustomSlots
import wiki.ecohub.modules.menus.helper.menu
import wiki.ecohub.modules.menus.helper.slot
import wiki.ecohub.modules.menus.slot.Slot

/** Shown when a tier can be paid for in more than one way. */
class CostSelectMenu(
    private val settings: SettingsHolder<UpgradeMenuSettings>,
    private val messages: Messages,
    private val chrome: MenuChrome,
    private val purchases: MinionUpgradeService,
    private val events: EventDispatcher
) {
    /** Set by the composition root: announces a purchase attempt and reopens the upgrade on success. */
    var onResult: ((Player, Minion, Upgrade, UpgradeTier, MinionUpgradeService.Result) -> Unit)? = null

    fun open(player: Player, minion: Minion, upgrade: Upgrade, tier: UpgradeTier) {
        if (!events.dispatch(MinionOpenEvent(player, minion, MinionMenuType.COST_SELECT))) {
            return
        }

        val current = settings.value
        val rows = current.costSelectRows

        menu(rows) {
            setTitle(messages.render(current.costSelectTitle))
            setMask(chrome.mask(current.costSelectSection, rows))
            addCustomSlots(current.costSelectSection, "")
            onClose { event, _ ->
                events.dispatch(MinionCloseEvent(event.player as Player, minion, MinionMenuType.COST_SELECT))
            }

            for ((index, cost) in tier.costs.withIndex()) {
                val column = FIRST_COLUMN + index
                if (column > LAST_COLUMN) {
                    break
                }
                setSlot(
                    current.costSelectSection.getIntOrNull("option-row") ?: OPTION_ROW,
                    column,
                    optionSlot(player, minion, upgrade, tier, cost)
                )
            }
        }.open(player)
    }

    private fun optionSlot(
        player: Player,
        minion: Minion,
        upgrade: Upgrade,
        tier: UpgradeTier,
        cost: TierCost
    ): Slot {
        val affordable = cost.canAfford(player)
        val status = if (affordable) {
            messages.line("gui.cost-select.option.affordable")
        } else {
            messages.line("gui.cost-select.option.not-affordable")
        }
        val context = TemplateContext.from(
            "display" to cost.display(player),
            "status" to status
        )

        val item = chrome.named(
            Material.PAPER,
            messages.line("gui.cost-select.option.name", context),
            messages.lines("gui.cost-select.option.lore", context)
        )

        return slot(item) {
            onLeftClick { _, _ ->
                if (minion.entity.isReachableOrWarn(MENU_ACTION)) {
                    val result = purchases.purchase(player, minion, upgrade, tier, cost)
                    onResult?.invoke(player, minion, upgrade, tier, result)
                }
            }
        }
    }

    private companion object {
        const val OPTION_ROW = 2
        const val FIRST_COLUMN = 2
        const val LAST_COLUMN = 8
        const val MENU_ACTION = "Buying a minion upgrade"
    }
}
