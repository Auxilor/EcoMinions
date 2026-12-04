package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.api.minion.DestroyCause
import com.exanthiax.ecominions.api.minion.MinionPlacementManager
import com.exanthiax.ecominions.api.minion.PickUpResult
import com.exanthiax.ecominions.api.minion.PlaceResult
import com.exanthiax.ecominions.core.islands.MinionAccess
import com.exanthiax.ecominions.minions.model.MinionState
import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.entity.isReachableOrWarn
import wiki.ecohub.game.entity.player.giveOrDrop
import wiki.ecohub.game.world.isReachableOrWarn
import com.exanthiax.ecominions.api.minion.Minion as ApiMinion
import com.exanthiax.ecominions.api.minion.MinionDefinition as ApiMinionDefinition

/**
 * The public placement API, over the placement flow and island access.
 *
 * Calls that change a placed minion answer synchronously, so on Folia they run
 * where they are called and log once when that is not the minion's region.
 */
class MinionPlacementApiService(
    private val minions: MinionService,
    private val placement: PlacementService,
    private val itemFactory: MinionItemFactory,
    private val access: MinionAccess,
    private val resolver: MinionResolver
) : MinionPlacementManager {

    override fun place(player: Player, type: ApiMinionDefinition, level: Int, location: Location): PlaceResult {
        location.isReachableOrWarn(PLACING)
        val state = MinionState(definition = resolver.definition(type), storedLevel = level)
        return placement.place(player, state, location).toPublic()
    }

    override fun place(item: ItemStack, location: Location, owner: OfflinePlayer?): PlaceResult {
        location.isReachableOrWarn(PLACING)
        val state = itemFactory.read(item) ?: return PlaceResult(PlaceResult.Status.INVALID_ITEM, null, 0)
        return placement.placeUnattended(state, location, owner).toPublic()
    }

    override fun pickUp(player: Player, minion: ApiMinion): PickUpResult =
        when (val result = placement.pickUp(player, resolver.changing(minion))) {
            is PlacementService.PickUpResult.PickedUp ->
                PickUpResult(PickUpResult.Status.PICKED_UP, result.item).also { player.giveOrDrop(result.item) }
            PlacementService.PickUpResult.NotOwner -> PickUpResult(PickUpResult.Status.NOT_OWNER, null)
            PlacementService.PickUpResult.NoIslandPermission ->
                PickUpResult(PickUpResult.Status.NO_ISLAND_PERMISSION, null)
            PlacementService.PickUpResult.Cancelled -> PickUpResult(PickUpResult.Status.CANCELLED, null)
        }

    override fun destroy(minion: ApiMinion, cause: DestroyCause): Boolean = destroy(minion, cause, false)

    override fun destroy(minion: ApiMinion, cause: DestroyCause, dropItem: Boolean): Boolean {
        if (minions.getByUuid(minion.uuid) == null) {
            return false
        }
        return placement.destroy(resolver.changing(minion), cause, dropItem)
    }

    override fun destroyAllOwnedBy(player: OfflinePlayer, cause: DestroyCause): Int =
        minions.ownedMinions(player.uniqueId).count { minion ->
            minion.entity.isReachableOrWarn(MinionResolver.CHANGING)
            placement.destroy(minion, cause, false)
        }

    override fun canUse(player: Player, minion: ApiMinion): Boolean = access.canUse(player, resolver.minion(minion))

    override fun canPickUp(player: Player, minion: ApiMinion): Boolean =
        access.canPickUp(player, resolver.minion(minion))

    private companion object {
        const val PLACING = "Placing a minion through the EcoMinions API"
    }
}

private fun PlacementService.PlaceResult.toPublic(): PlaceResult = when (this) {
    is PlacementService.PlaceResult.Placed -> PlaceResult(PlaceResult.Status.PLACED, minion, 0)
    PlacementService.PlaceResult.WorldDisabled -> PlaceResult(PlaceResult.Status.WORLD_DISABLED, null, 0)
    is PlacementService.PlaceResult.LimitReached -> PlaceResult(PlaceResult.Status.LIMIT_REACHED, null, limit)
    is PlacementService.PlaceResult.IslandLimitReached ->
        PlaceResult(PlaceResult.Status.ISLAND_LIMIT_REACHED, null, limit)
    is PlacementService.PlaceResult.TypeLimitReached ->
        PlaceResult(PlaceResult.Status.TYPE_LIMIT_REACHED, null, limit)
    is PlacementService.PlaceResult.MinionLimitReached ->
        PlaceResult(PlaceResult.Status.MINION_LIMIT_REACHED, null, limit)
    PlacementService.PlaceResult.Protected -> PlaceResult(PlaceResult.Status.PROTECTED, null, 0)
    PlacementService.PlaceResult.NoIslandPermission -> PlaceResult(PlaceResult.Status.NO_ISLAND_PERMISSION, null, 0)
    PlacementService.PlaceResult.Cancelled -> PlaceResult(PlaceResult.Status.CANCELLED, null, 0)
}
