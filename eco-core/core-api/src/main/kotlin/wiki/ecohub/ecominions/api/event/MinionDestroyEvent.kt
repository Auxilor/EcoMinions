package wiki.ecohub.ecominions.api.event

import wiki.ecohub.ecominions.api.minion.DestroyCause
import wiki.ecohub.ecominions.api.minion.Minion
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/** Fired before a minion is removed from the world. */
class MinionDestroyEvent(
    override val minion: Minion,
    /**
     * Why the minion is being removed.
     */
    val cause: DestroyCause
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
