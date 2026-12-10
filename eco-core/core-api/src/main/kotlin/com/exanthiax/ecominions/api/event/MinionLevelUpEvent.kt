package com.exanthiax.ecominions.api.event

import com.exanthiax.ecominions.api.minion.Minion
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/** Fired once per level a minion gains, after its state and stats are updated. */
class MinionLevelUpEvent(
    override val minion: Minion,
    /**
     * The level before this gain.
     */
    val previousLevel: Int,
    /**
     * The level after this gain.
     */
    val newLevel: Int
) : Event(), MinionEvent {
    override fun getHandlers(): HandlerList = HANDLERS

    /**
     * Holds the static handler list.
     */
    companion object {
        private val HANDLERS = HandlerList()

        /**
         * Gets the handler list for this event.
         *
         * @return The handler list.
         */
        @JvmStatic
        fun getHandlerList(): HandlerList = HANDLERS
    }
}
