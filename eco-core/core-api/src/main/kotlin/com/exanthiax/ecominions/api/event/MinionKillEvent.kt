package com.exanthiax.ecominions.api.event

import com.exanthiax.ecominions.api.minion.Minion
import org.bukkit.entity.LivingEntity
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.HandlerList
import org.bukkit.inventory.ItemStack

/** Fired before a slayer stores a kill. Listeners may edit [drops] and [experience], or cancel to store nothing. */
class MinionKillEvent(
    override val minion: Minion,
    /**
     * The entity that was killed.
     */
    val entity: LivingEntity,
    /**
     * The items that will be stored. Mutable.
     */
    var drops: MutableList<ItemStack>,
    /**
     * The XP that will be stored. Mutable.
     */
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
