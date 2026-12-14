package com.exanthiax.ecominions.api.event

import com.exanthiax.ecominions.api.fuel.Fuel
import com.exanthiax.ecominions.api.minion.Minion
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Fired before a feeder takes fuel from its storage to refuel [target].
 *
 * [minion] is the feeder. Cancelling leaves the fuel in storage and [target] unfed. A listener may
 * change [durationMillis], which is the burn time handed to the target. A [durationMillis] of zero or
 * less is treated as a cancel.
 *
 * @property minion The minion the event is about.
 * @property target The minion being refuelled.
 * @property fuel The fuel taken from the feeder.
 * @property durationMillis The burn time in milliseconds given to the target. Mutable.
 */
class MinionFeedEvent(
    override val minion: Minion,
    val target: Minion,
    val fuel: Fuel,
    var durationMillis: Long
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
