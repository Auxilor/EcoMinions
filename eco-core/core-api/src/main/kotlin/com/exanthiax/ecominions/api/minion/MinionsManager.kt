package com.exanthiax.ecominions.api.minion

import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Entity
import java.util.UUID

/** Placed minions and configured minion types. */
interface MinionsManager {
    /** Every minion currently loaded. Minions in unloaded chunks are not included. */
    fun all(): Collection<Minion>

    fun getByUuid(uuid: UUID): Minion?

    /** @return The minion backed by [entity], or null if it is not a minion. */
    fun getByEntity(entity: Entity): Minion?

    /** @return The loaded minion standing in the block at [location], or null if there is none. */
    fun getByLocation(location: Location): Minion?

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

    fun types(): Collection<MinionDefinition>

    fun getType(id: String): MinionDefinition?
}
