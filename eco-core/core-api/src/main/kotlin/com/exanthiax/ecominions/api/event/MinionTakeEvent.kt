package com.exanthiax.ecominions.api.event

import com.exanthiax.ecominions.api.minion.MinionDefinition
import org.bukkit.entity.Player
import org.bukkit.event.Cancellable
import org.bukkit.event.HandlerList
import org.bukkit.event.player.PlayerEvent

/** Fired before minion items are taken from a player's inventory. A listener may change [amount]. */
class MinionTakeEvent(
    player: Player,
    /**
     * The minion type being taken.
     */
    val type: MinionDefinition,
    /**
     * How many minion items to take. Mutable.
     */
    var amount: Int
) : PlayerEvent(player), Cancellable {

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
