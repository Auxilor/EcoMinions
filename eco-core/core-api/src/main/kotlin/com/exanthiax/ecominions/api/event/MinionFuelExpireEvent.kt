package com.exanthiax.ecominions.api.event

import com.exanthiax.ecominions.api.fuel.Fuel
import com.exanthiax.ecominions.api.minion.Minion
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/** Fired when the fuel a minion was burning runs out. Not cancellable. */
class MinionFuelExpireEvent(
    override val minion: Minion,
    /**
     * The fuel that ran out.
     */
    val fuel: Fuel
) : Event(), MinionEvent {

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
