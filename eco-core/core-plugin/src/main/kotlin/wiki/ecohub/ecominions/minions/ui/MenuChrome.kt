package wiki.ecohub.ecominions.minions.ui

import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.config.Config
import wiki.ecohub.ecominions.core.placeholders.TemplateContext
import wiki.ecohub.ecominions.core.text.Messages
import wiki.ecohub.game.item.Items
import wiki.ecohub.modules.menus.component.ConfigButton
import wiki.ecohub.modules.menus.component.PagedAreaComponent
import wiki.ecohub.modules.menus.component.addPagedArea
import wiki.ecohub.modules.menus.helper.SlotLocation
import wiki.ecohub.modules.menus.helper.getFillerMask
import wiki.ecohub.modules.menus.menu.Menu
import wiki.ecohub.modules.menus.menu.MenuBuilder
import wiki.ecohub.modules.menus.slot.Slot
import wiki.ecohub.modules.menus.slot.SlotArea
import wiki.ecohub.modules.menus.slot.getSlotArea
import wiki.ecohub.modules.menus.slot.mask.FillerMask
import wiki.ecohub.modules.menus.slot.mask.FillerSlot
import wiki.ecohub.modules.menus.slot.mask.MaskItems

/** The shared furniture every menu in the plugin uses. */
class MenuChrome(
    val messages: Messages
) {
    fun fillerMask(rows: Int): FillerMask =
        FullMask(fillerItem(), rows)

    /** The mask set by the `mask` keys of [section], or [fillerMask] when it sets none. */
    fun mask(section: Config, rows: Int): FillerMask =
        if (section.has("mask")) section.getFillerMask() else fillerMask(rows)

    /**
     * The same item [fillerMask] paints, for slots that are set on every render
     * and so have to draw their own background when they have nothing to show.
     */
    fun fillerItem(): ItemStack = named(fillerMaterial(), messages.line("gui.filler.name"))

    /**
     * The empty-slot item for a minion that players fill, listing what it takes as `%accepted%`,
     * or [fillerItem] when the language file has no `gui.input-filler`.
     */
    fun inputFillerItem(accepted: List<String>): ItemStack {
        if (!messages.has("gui.input-filler")) {
            return fillerItem()
        }
        val context = TemplateContext.from("accepted" to accepted.joinToString(", "))
        return named(
            Material.matchMaterial(messages.raw("gui.input-filler.material").uppercase()) ?: fillerMaterial(),
            messages.line("gui.input-filler.name", context),
            messages.lines("gui.input-filler.lore", context)
        )
    }

    /** The area set by the [path] section of [section], or everything between the title row and the button row. */
    fun area(section: Config, path: String, rows: Int): SlotArea =
        if (section.has(path)) {
            section.getSlotArea(path)
        } else {
            SlotArea(
                row = AREA_ROW,
                column = AREA_COLUMN,
                rows = (rows - AREA_ROW).coerceAtLeast(0),
                columns = AREA_COLUMNS
            )
        }

    /** The back button set by the `back` section of [section], in the bottom left corner by default. */
    fun backButton(section: Config, rows: Int, action: () -> Unit): ConfigButton =
        ConfigButton(
            section.getSubsection("back"),
            defaultItem = "arrow",
            name = messages.line("gui.upgrade.back.name"),
            defaultLocations = listOf(SlotLocation(row = rows, column = 1))
        ) { _, _, _, _ -> action() }

    /** The item named by the `item` or `material` key of [section], or [default] when it names none. */
    fun buttonItem(section: Config, default: Material): ItemStack =
        (section.getStringOrNull("item") ?: section.getStringOrNull("material"))
            ?.let { Items.lookup(it).getItem() }
            ?: ItemStack(default)

    fun named(material: Material, name: String, lore: List<String> = emptyList()): ItemStack =
        named(ItemStack(material), name, lore)

    fun named(item: ItemStack, name: String, lore: List<String> = emptyList()): ItemStack {
        val meta = item.itemMeta ?: return item
        meta.setDisplayName(name)
        if (lore.isNotEmpty()) {
            meta.lore = lore
        }
        item.itemMeta = meta
        return item
    }

    private fun fillerMaterial(): Material =
        Material.matchMaterial(messages.raw("gui.filler.material").uppercase())
            ?: Material.BLACK_STAINED_GLASS_PANE

    private companion object {
        const val AREA_ROW = 2
        const val AREA_COLUMN = 2
        const val AREA_COLUMNS = 7
    }
}

private const val FULL_ROW = "111111111"

/** Paints [item] over the whole menu. A plain [FillerMask] drops the name of its item. */
private class FullMask(item: ItemStack, rows: Int) : FillerMask(MaskItems(item.type), *Array(rows) { FULL_ROW }) {
    private val slot = FillerSlot(item)

    override fun getMask(): List<List<Slot?>> = super.getMask().map { row -> row.map { slot } }

    override fun getSlotAt(row: Int, column: Int): Slot = slot
}

/** Set [slot] at every one of [locations]. */
fun MenuBuilder.setSlots(locations: List<SlotLocation>, slot: Slot): MenuBuilder {
    for ((row, column) in locations) {
        setSlot(row, column, slot)
    }

    return this
}

/** Add [component] unless its area is empty, so a menu too short for its area still opens. */
fun MenuBuilder.addPagedAreaIfNotEmpty(component: PagedAreaComponent<*>): MenuBuilder =
    if (component.area.size > 0) addPagedArea(component) else this

/** An area showing [slots] in order, row by row. */
class SlotListArea(
    area: SlotArea,
    private val slots: List<Slot>
) : PagedAreaComponent<Slot>(area) {
    override fun getEntries(player: Player, menu: Menu): List<Slot> = slots

    override fun getEntrySlot(player: Player, menu: Menu, entry: Slot): Slot = entry
}
