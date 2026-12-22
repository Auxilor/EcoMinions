package wiki.ecohub.ecominions.minions.ui

import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.config.Config
import wiki.ecohub.ecominions.api.event.MinionCloseEvent
import wiki.ecohub.ecominions.api.event.MinionOpenEvent
import wiki.ecohub.ecominions.api.menu.MinionMenuType
import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.core.event.EventDispatcher
import wiki.ecohub.ecominions.core.placeholders.TemplateContext
import wiki.ecohub.ecominions.minions.integration.MinionPlaceholders
import wiki.ecohub.ecominions.minions.model.MenuSettings
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.upgrades.ui.UpgradeListMenu
import wiki.ecohub.modules.menus.component.PagedAreaComponent
import wiki.ecohub.modules.menus.helper.SlotLocation
import wiki.ecohub.modules.menus.helper.addCustomSlots
import wiki.ecohub.modules.menus.helper.getSlotLocations
import wiki.ecohub.modules.menus.helper.menu
import wiki.ecohub.modules.menus.helper.slot
import wiki.ecohub.modules.menus.menu.Menu
import wiki.ecohub.modules.menus.menu.MenuBuilder
import wiki.ecohub.modules.menus.slot.Slot

/**
 * The menu shown when a player clicks a minion.
 *
 * Every slot is provider-backed rather than a fixed item: the minion keeps
 * mining and burning fuel while the menu is open, so the items are rebuilt on
 * each render and [MenuViewers] drives those renders.
 *
 * Clicks change both the player and the minion, so they are refused on Folia
 * when the menu was opened on a minion in another region.
 */
class MainMenu(
    private val settings: SettingsHolder<MenuSettings>,
    private val chrome: MenuChrome,
    private val buttons: Buttons,
    private val viewers: MenuViewers,
    private val events: EventDispatcher
) {
    /** The buttons and areas the menu is made of. */
    class Buttons(
        val storage: StorageButtons,
        val fuel: FuelButton,
        val pickup: PickupButton,
        val limit: LimitButton,
        val upgradeList: UpgradeListMenu
    )

    private val messages = chrome.messages
    private val storage = buttons.storage
    private val storageView = storage.storageView

    // Built once per render and then read by each storage slot, so the
    // aggregation runs once for the whole area instead of once per slot.
    fun open(player: Player, minion: Minion) {
        if (!events.dispatch(MinionOpenEvent(player, minion, MinionMenuType.MAIN))) {
            return
        }

        val current = settings.value
        val rows = current.mainRows
        val storageArea = chrome.area(current.mainSection, "storage-area", rows)
        val emptyItem = storage.emptySlotItem(minion.state.definition)

        var entries: List<Pair<ItemStack, Int>> = emptyList()

        menu(rows) {
            allowChangingHeldItem()
            setTitle(messages.render(current.mainTitle, minion.menuContext()))
            setMask(chrome.mask(current.mainSection, rows))
            addCustomSlots(current.mainSection, "")

            onRender { _, _ ->
                entries = storageView.entriesFor(minion, settings.value, storageArea.size)
            }

            setButton(current.mainSection, key = "title-item", row = 1, column = TITLE_COLUMN) { section ->
                slot({ _, _ -> titleItem(minion, section) })
            }

            addPagedAreaIfNotEmpty(object : PagedAreaComponent<Pair<ItemStack, Int>>(storageArea) {
                override fun getEntries(player: Player, menu: Menu): List<Pair<ItemStack, Int>> = entries

                override fun getEntrySlot(player: Player, menu: Menu, entry: Pair<ItemStack, Int>): Slot =
                    storage.storageSlot(
                        player = player,
                        minion = minion,
                        shown = storageView.displayItem(entry.first, entry.second, settings.value),
                        sample = entry.first
                    )

                override fun getEmptySlot(player: Player, menu: Menu): Slot =
                    storage.storageSlot(player = player, minion = minion, shown = emptyItem.clone(), sample = null)
            })

            setButton(current.mainSection, key = "collect-all", row = rows, column = 2) { section ->
                storage.collectAllSlot(player, minion, section)
            }
            if (storage.showsDropAll(current, minion)) {
                setButton(current.mainSection, key = "drop-all", row = rows, column = 1) { section ->
                    storage.dropAllSlot(player, minion, section)
                }
            }
            setButton(current.mainSection, key = "fuel", row = rows, column = 4) { section ->
                buttons.fuel.slot(player, minion, section)
            }
            setButton(current.mainSection, key = "pickup", row = rows, column = 5) { section ->
                buttons.pickup.slot(player, minion, section)
            }
            setButton(current.mainSection, key = "upgrades", row = rows, column = 7) { section ->
                upgradesSlot(player, minion, section)
            }
            setButton(current.mainSection, key = "info", row = rows, column = 8) { section ->
                infoSlot(minion, section)
            }
            if (buttons.limit.isShown) {
                setButton(current.mainSection, key = "limit", row = rows, column = 3) { buttons.limit.slot(minion) }
            }
            if (current.showStoredXp && messages.has("gui.main.stored-xp.name")) {
                setButton(current.mainSection, key = "stored-xp", row = rows, column = 6) { section ->
                    storage.storedExperienceSlot(player, minion, section)
                }
            }

            onOpen { viewer, menu -> viewers.watch(viewer, menu) }
            onClose { event, menu ->
                val viewer = event.player as Player
                viewers.forget(viewer, menu)
                events.dispatch(MinionCloseEvent(viewer, minion, MinionMenuType.MAIN))
            }
        }.open(player)
    }

    private fun MenuBuilder.setButton(section: Config, key: String, row: Int, column: Int, button: (Config) -> Slot) =
        setSlots(
            section.getSlotLocations(key, listOf(SlotLocation(row = row, column = column))),
            button(section.getSubsection(key))
        )

    private fun titleItem(minion: Minion, section: Config): ItemStack {
        val context = minion.menuContext()
        val item = chrome.buttonItem(section, Material.PLAYER_HEAD)
        val meta = item.itemMeta ?: return item
        meta.setDisplayName(messages.line("gui.main.title-item.name", context))
        meta.lore = messages.lines("gui.main.title-item.lore", context)
        item.itemMeta = meta
        return item
    }

    private fun upgradesSlot(player: Player, minion: Minion, section: Config): Slot {
        val item = chrome.named(
            chrome.buttonItem(section, Material.ANVIL),
            messages.line("gui.main.upgrades-button.name"),
            messages.lines("gui.main.upgrades-button.lore")
        )
        return slot(item) {
            onLeftClick { _, _ -> buttons.upgradeList.open(player, minion) }
        }
    }

    private fun infoSlot(minion: Minion, section: Config): Slot =
        slot({ _, _ ->
            chrome.named(
                chrome.buttonItem(section, Material.BOOK),
                messages.line("gui.main.info.name"),
                messages.lines("gui.main.info.lore", minion.menuContext())
            )
        })

    private companion object {
        const val TITLE_COLUMN = 5
    }
}

/** Why a minion menu click needs the minion's region, for the Folia warning. */
internal const val MINION_MENU_ACTION = "Using a minion's menu"

internal fun Minion.menuContext(): TemplateContext = TemplateContext.from(MinionPlaceholders.MINION to this)
