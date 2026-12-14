package com.exanthiax.ecominions.api.event

import com.exanthiax.ecominions.api.minion.Minion
import org.bukkit.block.Block
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.HandlerList
import org.bukkit.inventory.ItemStack

/**
 * Fired before a fishing minion stores a catch. Listeners may edit [drops] and
 * [experience], or cancel to store nothing.
 *
 * @property minion The minion the event is about.
 * @property waterBlock The water block the minion fished from.
 * @property drops The items that will be stored. Mutable.
 * @property experience The XP that will be stored. Mutable.
 */
class MinionCatchEvent(
    override val minion: Minion,
    val waterBlock: Block,
    var drops: MutableList<ItemStack>,
    var experience: Int
) : Event(), Cancellable, MinionEvent {

    private var cancelled = false

    override fun isCancelled(): Boolean = cancelled

    override fun setCancelled(cancel: Boolean) {
        cancelled = cancel
    }

    override fun getHandlers(): HandlerList = getHandlerList()

    /**
     * Holds the static handler list.
     */
    companion object {
        private val handlers = HandlerList()

        /**
         * Gets the handler list for this event.
         *
         * @return The handler list.
         */
        @JvmStatic
        fun getHandlerList(): HandlerList = handlers
    }
}
