package wiki.ecohub.ecominions.minions.service

import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.ecominions.api.event.MinionDestroyEvent
import wiki.ecohub.ecominions.api.event.MinionPickupEvent
import wiki.ecohub.ecominions.api.event.MinionPlaceEvent
import wiki.ecohub.ecominions.api.minion.DestroyCause
import wiki.ecohub.ecominions.api.minion.LimitBreach
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.api.minion.PickUpResult
import wiki.ecohub.ecominions.api.minion.PlaceResult
import wiki.ecohub.ecominions.core.event.EventDispatcher
import wiki.ecohub.ecominions.effectssystem.MinionTriggerDispatch
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionPickup
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionPlace
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.model.MinionState
import java.util.UUID

/** Places minions in the world and takes them back out of it. */
class PlacementService(
    private val minions: MinionService,
    private val spawner: MinionSpawner,
    private val rules: PlacementRules,
    private val cleanup: MinionCleanup,
    private val triggers: MinionTriggerDispatch,
    private val events: EventDispatcher
) {
    sealed interface PlaceResult {
        /**
         * @property minion The minion that was placed.
         * @property limited The limit holding the new minion back in `inactive` mode, or null.
         */
        data class Placed(val minion: Minion, val limited: LimitBreach? = null) : PlaceResult
        data object WorldDisabled : PlaceResult
        data class LimitReached(val limit: Int) : PlaceResult
        data class IslandLimitReached(val limit: Int) : PlaceResult
        data class TypeLimitReached(val type: MinionType, val limit: Int) : PlaceResult
        data class MinionLimitReached(val definition: MinionDefinition, val limit: Int) : PlaceResult
        data object Protected : PlaceResult
        data object NoIslandPermission : PlaceResult
        data object Cancelled : PlaceResult
    }

    sealed interface PickUpResult {
        data class PickedUp(val item: ItemStack) : PickUpResult
        data object NotOwner : PickUpResult
        data object NoIslandPermission : PickUpResult
        data object Cancelled : PickUpResult
    }

    fun place(player: Player, state: MinionState, location: Location): PlaceResult {
        val refused = rules.refusalFor(player, state, location)
        if (refused != null) {
            return refused
        }

        val owner = state.owner?.takeIf { it != player.uniqueId }?.let { Bukkit.getOfflinePlayer(it) } ?: player
        val result = placeAs(player, state, location.facing(player), owner)
        return if (result is PlaceResult.Placed) result.copy(limited = rules.breachOf(result.minion)) else result
    }

    /**
     * Places [state] with no player involved, so no placement limit applies.
     *
     * @param state The minion to place.
     * @param location Where to place it.
     * @param owner Who owns the minion. Null keeps whoever [state] names.
     */
    fun placeUnattended(state: MinionState, location: Location, owner: OfflinePlayer?): PlaceResult =
        placeAs(null, state, location, owner ?: state.owner?.let { Bukkit.getOfflinePlayer(it) })

    private fun placeAs(player: Player?, state: MinionState, location: Location, owner: OfflinePlayer?): PlaceResult {
        val event = MinionPlaceEvent(player, state.definition, state.level, location, owner)
        return when {
            rules.isDisabled(location) -> PlaceResult.WorldDisabled
            !events.dispatch(event) -> PlaceResult.Cancelled
            rules.isDisabled(event.location) -> PlaceResult.WorldDisabled
            else -> spawnPlaced(state, event)
        }
    }

    private fun spawnPlaced(state: MinionState, event: MinionPlaceEvent): PlaceResult {
        val placed = state.copy(
            owner = event.owner?.uniqueId,
            uuid = state.uuid ?: UUID.randomUUID()
        )
        val minion = spawner.spawn(placed, event.location) { triggers.trigger(it, TriggerMinionPlace) }
        return PlaceResult.Placed(minion)
    }

    /** Removes [minion] and hands back the item that carries its contents. */
    fun pickUp(player: Player, minion: Minion): PickUpResult {
        val event = if (rules.canPickUp(player, minion)) {
            MinionPickupEvent(player, minion, spawner.itemFor(minion))
        } else {
            null
        }
        return when {
            event == null && rules.isPickupDeniedByIsland(player, minion) -> {
                PickUpResult.NoIslandPermission
            }

            event == null -> {
                PickUpResult.NotOwner
            }

            !events.dispatch(event) || !events.dispatch(MinionDestroyEvent(minion, DestroyCause.PICKUP)) -> {
                PickUpResult.Cancelled
            }

            else -> {
                remove(minion)
                triggers.trigger(minion, TriggerMinionPickup)
                PickUpResult.PickedUp(event.item)
            }
        }
    }

    /**
     * Removes [minion] from the world.
     *
     * @param minion The minion to remove.
     * @param cause Why it is being removed.
     * @param dropItem Whether to drop the minion's item, storage included, where it stood.
     * @return Whether it was removed.
     */
    fun destroy(minion: Minion, cause: DestroyCause, dropItem: Boolean): Boolean {
        if (!events.dispatch(MinionDestroyEvent(minion, cause))) {
            return false
        }

        val location = minion.entity.location
        val item = if (dropItem) spawner.itemFor(minion) else null
        remove(minion)
        item?.let { location.world?.dropItemNaturally(location, it) }
        return true
    }

    private fun remove(minion: Minion) {
        cleanup.clear(minion)
        minions.retire(minion)
        minion.entity.remove()
    }

    // Minions look back at whoever placed them, squared to the nearest cardinal direction.
    private fun Location.facing(player: Player): Location = clone().apply {
        yaw = MinionFacing.towards(player.location.yaw)
        pitch = 0.0f
    }
}
