package wiki.ecohub.ecominions.minions.service

import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.ecominions.api.event.MinionGiveEvent
import wiki.ecohub.ecominions.api.event.MinionTakeEvent
import wiki.ecohub.ecominions.core.event.EventDispatcher
import wiki.ecohub.ecominions.core.items.takeFromSlots
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.game.entity.player.giveOrDrop

/** Moves minion items in and out of players' inventories. */
class MinionItemService(
    private val itemFactory: MinionItemFactory,
    private val events: EventDispatcher
) {
    /**
     * Gives [player] [amount] items of [type] at [level], dropping what does not
     * fit at their feet.
     *
     * @return How many were given, dropped ones included.
     */
    fun give(player: Player, type: MinionDefinition, level: Int, amount: Int): Int {
        val event = MinionGiveEvent(player, type, level, amount)
        if (!events.dispatch(event) || event.amount <= 0) {
            return 0
        }

        val item = itemFactory.build(MinionState(definition = type, storedLevel = event.level))
        item.amount = event.amount
        player.giveOrDrop(item)
        return event.amount
    }

    /** @return How many items of [type] were taken, which may be fewer than [amount]. */
    fun take(player: Player, type: MinionDefinition, amount: Int): Int {
        val event = MinionTakeEvent(player, type, amount)
        if (!events.dispatch(event) || event.amount <= 0) {
            return 0
        }

        val inventory = player.inventory
        val matching = (0 until inventory.size).asSequence()
            .mapNotNull { slot -> inventory.getItem(slot)?.let { IndexedValue(slot, it) } }
            .filter { (_, stack) -> isOfType(stack, type) }
        return takeFromSlots(matching, event.amount) { slot, stack, left ->
            if (left > 0) {
                stack.amount = left
                inventory.setItem(slot, stack)
            } else {
                inventory.setItem(slot, null)
            }
        }
    }

    /** @return How many items of [type] [player] is carrying. */
    fun count(player: Player, type: MinionDefinition): Int =
        player.inventory.contents.sumOf { stack ->
            if (stack != null && isOfType(stack, type)) stack.amount else 0
        }

    private fun isOfType(stack: ItemStack, type: MinionDefinition): Boolean =
        itemFactory.read(stack)?.run { definition.id } == type.id
}
