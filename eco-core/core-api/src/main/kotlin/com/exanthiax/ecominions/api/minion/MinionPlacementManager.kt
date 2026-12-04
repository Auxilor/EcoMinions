package com.exanthiax.ecominions.api.minion

import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

/**
 * Placing, picking up and removing minions, and who may use them.
 *
 * Every action fires its cancellable event first. A cancelled action changes
 * nothing and reports [PlaceResult.Status.CANCELLED],
 * [PickUpResult.Status.CANCELLED], 0 or false, whichever the method returns.
 */
interface MinionPlacementManager {
    /**
     * Places a new minion of [type] at [level], owned by [player], as if they
     * had placed it by hand. Their placement limit applies. Fires `MinionPlaceEvent`.
     */
    fun place(player: Player, type: MinionDefinition, level: Int, location: Location): PlaceResult

    /**
     * Places the minion [item] carries, restoring its level, upgrades and storage.
     *
     * [item] is not consumed. No placement limit applies. [owner] owns the placed
     * minion; null keeps the owner stored on the item. Fires `MinionPlaceEvent`
     * with no player.
     */
    fun place(item: ItemStack, location: Location, owner: OfflinePlayer?): PlaceResult

    /**
     * Picks [minion] up for [player] and gives them its item, as the pickup
     * button does. Fires `MinionPickupEvent` then `MinionDestroyEvent`.
     */
    fun pickUp(player: Player, minion: Minion): PickUpResult

    /**
     * Removes [minion] from the world, deleting its storage. Fires `MinionDestroyEvent`.
     *
     * @return Whether it was removed: false if it is no longer loaded or the event was cancelled.
     */
    fun destroy(minion: Minion, cause: DestroyCause): Boolean

    /**
     * Removes [minion] from the world. With [dropItem], its item, storage included,
     * drops where it stood. Fires `MinionDestroyEvent`.
     *
     * @return Whether it was removed: false if it is no longer loaded or the event was cancelled.
     */
    fun destroy(minion: Minion, cause: DestroyCause, dropItem: Boolean): Boolean

    /**
     * Removes every loaded minion [player] owns, as `/minions remove` does.
     * Fires `MinionDestroyEvent` per minion.
     *
     * @return How many were removed.
     */
    fun destroyAllOwnedBy(player: OfflinePlayer, cause: DestroyCause): Int

    /**
     * @return Whether [player] may open [minion]'s menu. Its owner always may;
     *         anyone else needs the island privilege where it stands.
     */
    fun canUse(player: Player, minion: Minion): Boolean

    /**
     * @return Whether [player] may pick [minion] up. Its owner always may;
     *         anyone else needs the island privilege where it stands.
     */
    fun canPickUp(player: Player, minion: Minion): Boolean
}
