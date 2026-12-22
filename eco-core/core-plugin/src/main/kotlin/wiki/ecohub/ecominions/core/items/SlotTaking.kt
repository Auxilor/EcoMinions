package wiki.ecohub.ecominions.core.items

import org.bukkit.inventory.ItemStack

/**
 * Takes up to [limit] items from [slots], in order, stopping once it has them.
 *
 * @param slots The slots to take from, each with the stack it holds.
 * @param limit The most items to take.
 * @param update Called for each slot taken from, with its stack and how many items it keeps.
 * @return How many items were taken.
 */
internal fun takeFromSlots(
    slots: Sequence<IndexedValue<ItemStack>>,
    limit: Int,
    update: (Int, ItemStack, Int) -> Unit
): Int {
    var taken = 0
    slots.takeWhile { taken < limit }.forEach { (slot, stack) ->
        val left = (stack.amount - (limit - taken)).coerceAtLeast(0)
        taken += stack.amount - left
        update(slot, stack, left)
    }
    return taken
}
