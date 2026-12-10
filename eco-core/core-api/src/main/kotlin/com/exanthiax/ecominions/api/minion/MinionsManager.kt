package com.exanthiax.ecominions.api.minion

import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Entity
import java.util.UUID

/** Placed minions and configured minion types. */
interface MinionsManager {
    /** Every minion currently loaded. Minions in unloaded chunks are not included. */
    fun all(): Collection<Minion>

    /**
     * Gets a loaded minion by its id.
     *
     * @param uuid The minion id.
     * @return The minion, or null if none is loaded with that id.
     */
    fun getByUuid(uuid: UUID): Minion?

    /** @return The minion backed by [entity], or null if it is not a minion. */
    fun getByEntity(entity: Entity): Minion?

    /** @return The loaded minion standing in the block at [location], or null if there is none. */
    fun getByLocation(location: Location): Minion?

    /**
     * Gets the loaded minions [player] owns.
     *
     * @param player The owner.
     * @return The minions.
     */
    fun ownedBy(player: OfflinePlayer): Collection<Minion>

    /**
     * @return Whether [minion] is working. A minion works while its owner is
     *         online or, with `islands.active-while-member-online` on, while any
     *         member of the island it stands on is; an idle one is credited when
     *         it starts working again. A minion held back by a limit is never
     *         active, and is never credited for that time.
     */
    fun isActive(minion: Minion): Boolean

    /** @return A handle on [minion]'s storage. */
    fun storage(minion: Minion): MinionStorage

    /**
     * Gets every configured minion type.
     *
     * @return The minion types.
     */
    fun types(): Collection<MinionDefinition>

    /**
     * Gets a configured minion type by its id.
     *
     * @param id The type id.
     * @return The type, or null if none has that id.
     */
    fun getType(id: String): MinionDefinition?
}
