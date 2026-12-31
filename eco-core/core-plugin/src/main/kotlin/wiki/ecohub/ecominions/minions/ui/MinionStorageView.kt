package wiki.ecohub.ecominions.minions.ui

import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import wiki.ecohub.ecominions.core.placeholders.TemplateContext
import wiki.ecohub.ecominions.core.text.Messages
import wiki.ecohub.ecominions.minions.model.MenuSettings
import wiki.ecohub.ecominions.minions.model.MinionStorage
import wiki.ecohub.ecominions.minions.model.occupiedSlots
import wiki.ecohub.ecominions.minions.service.Minion

/**
 * Aggregates a minion's storage for display: one entry per distinct item,
 * biggest first.
 *
 * Grouped by whether two stacks would stack, not by material: a compacted or
 * custom item carries meta that a bare material throws away, and the display
 * has to show what the player will actually withdraw.
 *
 * Separate from [MinionStorageView] so it can be tested without eco's menu
 * types, and driven by what is stored rather than by what is priced - a minion
 * keeps everything it mines, so the display has to as well.
 */
object StorageContents {
    /**
     * @param storage The storage to read.
     * @param limit The most entries to return.
     * @param similar Whether two stacks count as the same entry. Injected
     *        because a unit test's fake [ItemStack] cannot answer `isSimilar`.
     * @return One sample stack per distinct item, each with the total stored,
     *         highest total first. The samples are copies: mutating them cannot
     *         reach the minion's storage.
     */
    fun top(
        storage: MinionStorage,
        limit: Int,
        similar: (ItemStack, ItemStack) -> Boolean = { a, b -> a.isSimilar(b) }
    ): List<Pair<ItemStack, Int>> {
        val samples = mutableListOf<ItemStack>()
        val counts = mutableListOf<Int>()

        val stored = storage.occupiedSlots().map { it.value }.filter { it.type != Material.AIR && it.amount > 0 }
        for (item in stored) {
            val existing = samples.indexOfFirst { similar(it, item) }
            if (existing >= 0) {
                counts[existing] += item.amount
            } else {
                samples += item.clone().apply { amount = 1 }
                counts += item.amount
            }
        }

        return samples.indices.asSequence()
            .sortedByDescending { counts[it] }
            .take(limit.coerceAtLeast(0))
            .map { samples[it] to counts[it] }
            .toList()
    }
}

/**
 * Renders minion storage as one display slot per stored item, showing how much
 * has been collected, rather than exposing the raw storage grid.
 */
class MinionStorageView(
    private val messages: Messages
) {
    /**
     * @return One raw stored sample and its total per distinct item, highest
     *         count first, undecorated so it can be matched against storage.
     *
     * Called on every menu render rather than once at open, so the counts track
     * what the minion is mining while the player watches.
     */
    fun entriesFor(minion: Minion, settings: MenuSettings, capacity: Int): List<Pair<ItemStack, Int>> =
        StorageContents.top(minion.storage, minOf(a = settings.storageSlots, b = capacity))

    /** @return The item shown for [sample], which must never be used to match or hand out stored items. */
    fun displayItem(sample: ItemStack, count: Int, settings: MenuSettings): ItemStack =
        buildItem(sample, count, settings.storageDisplay)

    // Builds the display item from the stored stack itself, so a compacted or
    // custom item keeps its name, its lore and the rest of its meta instead of
    // being redrawn as a plain material.
    // Appended rather than assigned: the item's own lore is part of what
    // it is, and a compacted item's tier or source often lives there.
    private fun buildItem(sample: ItemStack, count: Int, display: MenuSettings.StorageDisplay): ItemStack {
        val item = sample.clone()
        val meta = item.itemMeta ?: return item
        val context = TemplateContext.from(
            "item_name" to nameOf(item),
            "count" to count
        )

        if (display.showsCountInName) {
            meta.setDisplayName(messages.line("gui.main.storage-item.name", context))
        }
        meta.lore = buildList {
            addAll(meta.lore.orEmpty())
            if (display.showsCountInLore) {
                addAll(messages.lines("gui.main.storage-item.lore", context))
            }
            addAll(messages.lines("gui.main.storage-item.withdraw-lore", context))
        }

        item.itemMeta = meta
        return item
    }

    /** The item's own name if it has one, its display name before its item name, otherwise its material read out. */
    fun nameOf(item: ItemStack): String {
        val meta = item.itemMeta
        return when {
            meta == null -> titleCase(item.type)
            meta.hasDisplayName() -> meta.displayName
            meta.hasItemName() -> meta.itemName
            else -> titleCase(item.type)
        }
    }

    // `SMOOTH_STONE` reads as `Smooth Stone`.
    private fun titleCase(material: Material): String =
        material.name
            .lowercase()
            .split("_")
            .joinToString(" ") { word -> word.replaceFirstChar(Char::uppercaseChar) }
}
