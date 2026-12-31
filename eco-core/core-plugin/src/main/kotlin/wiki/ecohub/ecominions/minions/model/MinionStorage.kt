package wiki.ecohub.ecominions.minions.model

import org.bukkit.inventory.ItemStack
import wiki.ecohub.ecominions.core.items.takeFromSlots

/**
 * A minion's storage: a fixed number of stack slots it owns outright.
 *
 * Not a Bukkit [org.bukkit.inventory.Inventory], because a chest inventory's
 * size must be a multiple of nine and a minion's capacity is upgraded a slot at
 * a time. Nothing ever opens this container - the main menu renders an
 * aggregated view of it - so there is no reason to pay that constraint.
 *
 * [used] is maintained as slots change rather than recounted, because [isFull]
 * is read on every mine cycle and capacity is no longer bounded at 54.
 *
 * @param capacity Slots to start with; at least one.
 * @param similar Whether two stacks may merge. Injected because a unit test's
 *        fake [ItemStack] cannot answer `isSimilar`.
 */
class MinionStorage(
    capacity: Int,
    private val similar: (ItemStack, ItemStack) -> Boolean = { a, b -> a.isSimilar(b) }
) {
    private var slots: Array<ItemStack?> = arrayOfNulls(capacity.coerceAtLeast(1))

    var used: Int = 0
        private set

    val size: Int
        get() = slots.size

    val isFull: Boolean
        get() = used >= slots.size

    fun getItem(index: Int): ItemStack? = slots.getOrNull(index)

    fun setItem(index: Int, item: ItemStack?) {
        if (index !in slots.indices) {
            return
        }
        val previous = slots[index]
        slots[index] = item

        if (previous == null && item != null) {
            used++
        } else if (previous != null && item == null) {
            used--
        }
    }

    /**
     * Merges [item] into matching partial stacks, then fills empty slots.
     *
     * @return What did not fit, or null if all of it did. The argument is never
     *         mutated: the remainder is a separate stack.
     */
    fun add(item: ItemStack): ItemStack? {
        val unmerged = mergeInto(item, similar)
        val remaining = fillEmptySlots(item, unmerged)
        return if (remaining > 0) item.clone().apply { amount = remaining } else null
    }

    /**
     * Adds every item it can.
     *
     * Keeps going after one item fails: a full slot for cobblestone says nothing
     * about whether a diamond fits.
     *
     * @return Everything that did not fit.
     */
    fun store(items: List<ItemStack>): List<ItemStack> {
        val leftovers = mutableListOf<ItemStack>()
        for (item in items) {
            val remainder = add(item)
            if (remainder != null) {
                leftovers += remainder
            }
        }
        return leftovers
    }

    /** @return How many items are stored in stacks similar to [item]. */
    fun countSimilar(item: ItemStack): Int = count { similar(it, item) }

    /**
     * Removes up to [item]'s amount of stacks similar to it, last slot first so
     * partial stacks left behind stay at the front.
     *
     * @return How many items were removed.
     */
    fun remove(item: ItemStack): Int {
        val matching = occupiedSlots(slots.indices.reversed()).filter { (_, stack) -> similar(stack, item) }
        return takeFromSlots(matching, item.amount) { slot, stack, left ->
            if (left > 0) {
                stack.amount = left
            } else {
                setItem(slot, null)
            }
        }
    }

    fun clear() {
        slots.fill(null)
        used = 0
    }

    /** @return How many items across every slot [matches] accepts. */
    fun count(matches: (ItemStack) -> Boolean): Int =
        slots.sumOf { stack -> if (stack != null && matches(stack)) stack.amount else 0 }

    /** Index-aligned copy for persistence, empty slots included. */
    fun snapshot(): Array<ItemStack?> = slots.copyOf()

    /** A detached copy with cloned stacks, to try additions without touching this storage. */
    fun copy(): MinionStorage = MinionStorage(slots.size, similar).also { copy ->
        slots.forEachIndexed { index, item -> copy.setItem(index, item?.clone()) }
    }

    /**
     * Grows or shrinks to [capacity], preserving contents in order.
     *
     * @return Items that no longer fit. Returned rather than deleted: the caller
     *         decides whether to drop them in the world.
     */
    fun resize(capacity: Int): List<ItemStack> {
        val target = capacity.coerceAtLeast(1)
        if (target == slots.size) {
            return emptyList()
        }

        val contents = slots.filterNotNull()
        slots = arrayOfNulls(target)
        used = 0

        val kept = contents.take(target)
        kept.forEachIndexed { index, item -> setItem(index, item) }

        return contents.drop(target)
    }
}

/** The slots of [order] that hold an item, read as they are reached. */
internal fun MinionStorage.occupiedSlots(order: Iterable<Int> = 0 until size): Sequence<IndexedValue<ItemStack>> =
    order.asSequence().mapNotNull { slot -> getItem(slot)?.let { IndexedValue(slot, it) } }

// Tops up partial stacks of [item]. Returns how many of its items are left over.
private fun MinionStorage.mergeInto(item: ItemStack, similar: (ItemStack, ItemStack) -> Boolean): Int {
    val limit = item.type.maxStackSize
    var remaining = item.amount
    occupiedSlots()
        .takeWhile { remaining > 0 }
        .filter { (_, existing) -> existing.amount < limit && similar(existing, item) }
        .forEach { (_, existing) ->
            val moved = minOf(a = limit - existing.amount, b = remaining)
            existing.amount += moved
            remaining -= moved
        }
    return remaining
}

// Puts up to [amount] of [item] into empty slots. Returns how many did not fit.
private fun MinionStorage.fillEmptySlots(item: ItemStack, amount: Int): Int {
    val limit = item.type.maxStackSize
    var remaining = amount
    val emptySlots = (0 until size).asSequence().filter { getItem(it) == null }
    for (slot in emptySlots.takeWhile { remaining > 0 }) {
        val placed = item.clone()
        placed.amount = minOf(a = limit, b = remaining)
        remaining -= placed.amount
        setItem(slot, placed)
    }
    return remaining
}
