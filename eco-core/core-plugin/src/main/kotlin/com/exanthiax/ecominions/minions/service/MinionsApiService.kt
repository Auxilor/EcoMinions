package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.api.minion.MinionStorage
import com.exanthiax.ecominions.api.minion.MinionsManager
import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Entity
import java.util.UUID
import com.exanthiax.ecominions.api.minion.Minion as ApiMinion
import com.exanthiax.ecominions.api.minion.MinionDefinition as ApiMinionDefinition

/** The public minion lookups, over the loaded minions and types. */
class MinionsApiService(
    private val minions: MinionService,
    private val activity: MinionActivityService,
    private val repository: MinionStateRepository,
    private val resolver: MinionResolver
) : MinionsManager {

    override fun all(): Collection<ApiMinion> = minions.all()

    override fun getByUuid(uuid: UUID): ApiMinion? = minions.getByUuid(uuid)

    override fun getByEntity(entity: Entity): ApiMinion? = minions.getByEntity(entity)

    override fun getByLocation(location: Location): ApiMinion? =
        minions.all().firstOrNull { minion ->
            val standing = minion.entity.location
            standing.world == location.world &&
                standing.blockX == location.blockX &&
                standing.blockY == location.blockY &&
                standing.blockZ == location.blockZ
        }

    override fun ownedBy(player: OfflinePlayer): Collection<ApiMinion> = minions.ownedBy(player)

    override fun isActive(minion: ApiMinion): Boolean = activity.isActive(resolver.minion(minion))

    override fun storage(minion: ApiMinion): MinionStorage = MinionStorageHandle(resolver.minion(minion), repository)

    override fun types(): Collection<ApiMinionDefinition> = minions.types()

    override fun getType(id: String): ApiMinionDefinition? = minions.getType(id)
}
