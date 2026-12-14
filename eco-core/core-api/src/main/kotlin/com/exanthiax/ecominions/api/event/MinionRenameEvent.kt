package com.exanthiax.ecominions.api.event

import com.exanthiax.ecominions.api.minion.Minion
import org.bukkit.entity.Player
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Fired before a minion's name changes.
 *
 * [player] is null when the API renames it. A listener may change [name]; null
 * goes back to the type's name.
 *
 * @property minion The minion the event is about.
 * @property player The player renaming the minion, or null for the API.
 * @property name The new name, or null to reset to the type name. Mutable.
 */
class MinionRenameEvent(
    override val minion: Minion,
    val player: Player?,
    var name: String?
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
