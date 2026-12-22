package wiki.ecohub.ecominions.minions.service

import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Entity
import wiki.ecohub.ecominions.api.minion.Minion as ApiMinion
import wiki.ecohub.ecominions.api.minion.MinionDefinition as ApiMinionDefinition
import wiki.ecohub.ecominions.api.minion.MinionStorage
import wiki.ecohub.ecominions.api.minion.MinionsManager
import java.util.UUID

/** The public minion lookups, over the loaded minions and types. */
class MinionsApiService(
    private val minions: MinionService,
    private val activity: MinionActivityService,
    private val repository: MinionStateRepository,
    private val resolver: MinionResolver
) : MinionsManager {

    override fun all(): Collection<ApiMinion> = minions.live.all()

    override fun getByUuid(uuid: UUID): ApiMinion? = minions.live.getByUuid(uuid)

    override fun getByEntity(entity: Entity): ApiMinion? = minions.live.getByEntity(entity)

    override fun getByLocation(location: Location): ApiMinion? =
        minions.live.all().firstOrNull { minion ->
            val standing = minion.entity.location
            standing.world == location.world &&
                standing.blockX == location.blockX &&
                standing.blockY == location.blockY &&
                standing.blockZ == location.blockZ
        }

    override fun ownedBy(player: OfflinePlayer): Collection<ApiMinion> = minions.live.ownedBy(player.uniqueId)

    override fun isActive(minion: ApiMinion): Boolean = activity.isActive(resolver.minion(minion))

    override fun storage(minion: ApiMinion): MinionStorage = MinionStorageHandle(resolver.minion(minion), repository)

    override fun types(): Collection<ApiMinionDefinition> = minions.types.all()

    override fun getType(id: String): ApiMinionDefinition? = minions.types.find(id)
}
