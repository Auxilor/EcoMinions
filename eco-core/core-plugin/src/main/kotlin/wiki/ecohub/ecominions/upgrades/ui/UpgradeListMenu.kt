package wiki.ecohub.ecominions.upgrades.ui

import org.bukkit.entity.Player
import wiki.ecohub.ecominions.api.event.MinionCloseEvent
import wiki.ecohub.ecominions.api.event.MinionOpenEvent
import wiki.ecohub.ecominions.api.menu.MinionMenuType
import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.core.event.EventDispatcher
import wiki.ecohub.ecominions.core.placeholders.TemplateContext
import wiki.ecohub.ecominions.core.text.Messages
import wiki.ecohub.ecominions.minions.integration.MinionPlaceholders
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.ui.MenuChrome
import wiki.ecohub.ecominions.minions.ui.SlotListArea
import wiki.ecohub.ecominions.minions.ui.addPagedAreaIfNotEmpty
import wiki.ecohub.ecominions.upgrades.integration.UpgradePlaceholders
import wiki.ecohub.ecominions.upgrades.model.Upgrade
import wiki.ecohub.ecominions.upgrades.model.UpgradeMenuSettings
import wiki.ecohub.ecominions.upgrades.service.UpgradeService
import wiki.ecohub.game.item.Items
import wiki.ecohub.modules.menus.component.addComponent
import wiki.ecohub.modules.menus.helper.addCustomSlots
import wiki.ecohub.modules.menus.helper.menu
import wiki.ecohub.modules.menus.helper.slot
import wiki.ecohub.modules.menus.slot.Slot

/** Every upgrade a minion is allowed to buy. */
class UpgradeListMenu(
    private val settings: SettingsHolder<UpgradeMenuSettings>,
    private val messages: Messages,
    private val chrome: MenuChrome,
    private val upgrades: UpgradeService,
    private val upgradeMenu: UpgradeMenu,
    private val events: EventDispatcher
) {
    /** Set by the composition root: menus navigate back to the minion's main menu. */
    var onBack: ((Player, Minion) -> Unit)? = null

    fun open(player: Player, minion: Minion) {
        if (!events.dispatch(MinionOpenEvent(player, minion, MinionMenuType.UPGRADE_LIST))) {
            return
        }

        val current = settings.value
        val rows = current.listRows
        val context = TemplateContext.from(MinionPlaceholders.MINION to minion)
        val upgradeArea = chrome.area(current.upgradeListSection, "upgrade-area", rows)
        val allUpgrades = upgrades.allowedFor(minion) + minion.state.definition.compactorRecipes.map { it.upgrade }

        menu(rows) {
            setTitle(messages.render(current.listTitle, context))
            setMask(chrome.mask(current.upgradeListSection, rows))
            addCustomSlots(current.upgradeListSection, "")
            onClose { event, _ ->
                events.dispatch(MinionCloseEvent(event.player as Player, minion, MinionMenuType.UPGRADE_LIST))
            }

            addPagedAreaIfNotEmpty(
                SlotListArea(upgradeArea, allUpgrades.take(upgradeArea.size).map { upgradeSlot(player, minion, it) })
            )

            addComponent(chrome.backButton(current.upgradeListSection, rows) { onBack?.invoke(player, minion) })
        }.open(player)
    }

    private fun upgradeSlot(player: Player, minion: Minion, upgrade: Upgrade): Slot {
        val tier = upgrades.tierOf(minion, upgrade)
        val nextCosts = upgrades.nextTier(minion, upgrade)?.costs
        val context = TemplateContext.from(
            UpgradePlaceholders.UPGRADE to upgrade,
            "tier" to tier,
            "multi_pay_indicator" to
                if (nextCosts.orEmpty().size > 1) messages.line("gui.main.multi-pay-indicator") else "",
            "next_cost" to (
                nextCosts?.joinToString(messages.line("gui.main.upgrade-button.cost-separator")) { it.display(player) }
                    ?: messages.line("gui.main.upgrade-button.maxed")
                )
        )

        val item = Items.lookup(upgrade.iconLookup).getItem().clone()
        item.itemMeta?.let { meta ->
            meta.setDisplayName(messages.line("gui.main.upgrade-button.name", context))
            meta.lore = messages.linesWithout(
                path = "gui.main.upgrade-button.lore",
                placeholder = "multi_pay_indicator",
                context = context
            ) +
                toggleLore(minion, upgrade, tier)
            item.itemMeta = meta
        }

        return slot(item) {
            onLeftClick { _, _ -> upgradeMenu.open(player, minion, upgrade) }
            onRightClick { _, _ ->
                if (upgradeMenu.toggle(player, minion, upgrade)) {
                    open(player, minion)
                }
            }
        }
    }

    private fun toggleLore(minion: Minion, upgrade: Upgrade, tier: Int): List<String> = when {
        !upgrade.isToggleable || tier <= 0 -> emptyList()
        minion.state.isUpgradeDisabled(upgrade.id) -> messages.lines("gui.main.upgrade-button.disabled-lore")
        else -> messages.lines("gui.main.upgrade-button.enabled-lore")
    }
}
