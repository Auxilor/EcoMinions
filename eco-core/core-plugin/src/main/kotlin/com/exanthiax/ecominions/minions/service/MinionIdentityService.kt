package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.api.event.MinionOwnerChangeEvent
import com.exanthiax.ecominions.api.event.MinionRenameEvent
import com.exanthiax.ecominions.core.event.EventDispatcher
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import java.util.UUID

/** Changes who owns a minion and what it is called. */
class MinionIdentityService(
    private val minions: MinionService,
    private val events: EventDispatcher,
    private val ownerOf: (UUID) -> OfflinePlayer
) {
    /**
     * Names [minion] [name] for [player], who is null for the API. A null [name]
     * goes back to the type's name. Fires `MinionRenameEvent`; a listener may
     * change the name.
     *
     * @return False if the event was cancelled.
     */
    fun rename(player: Player?, minion: Minion, name: String?): Boolean {
        val event = MinionRenameEvent(minion, player, name)
        if (!events.dispatch(event)) {
            return false
        }
        minions.updateState(minion, minion.state.copy(customName = event.name))
        return true
    }

    /**
     * Gives [minion] to [player], or makes it unowned. Fires `MinionOwnerChangeEvent`;
     * a listener may change the new owner.
     *
     * @return False if the event was cancelled.
     */
    fun setOwner(minion: Minion, player: OfflinePlayer?): Boolean {
        val event = MinionOwnerChangeEvent(minion, oldOwner = minion.state.owner?.let(ownerOf), newOwner = player)
        if (!events.dispatch(event)) {
            return false
        }
        minions.changeOwner(minion, event.newOwner?.uniqueId)
        return true
    }
}
