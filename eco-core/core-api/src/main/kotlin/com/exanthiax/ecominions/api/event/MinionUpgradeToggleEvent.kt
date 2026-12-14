package com.exanthiax.ecominions.api.event

import com.exanthiax.ecominions.api.minion.Minion
import com.exanthiax.ecominions.api.upgrade.Upgrade
import org.bukkit.entity.Player
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Fired before an owned upgrade is switched on or off.
 *
 * [player] is null when the API switches it.
 *
 * @property minion The minion the event is about.
 * @property player The player toggling the upgrade, or null for the API.
 * @property upgrade The upgrade being toggled.
 * @property enabled True if the upgrade is being switched on.
 */
class MinionUpgradeToggleEvent(
    override val minion: Minion,
    val player: Player?,
    val upgrade: Upgrade,
    val enabled: Boolean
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
