package wiki.ecohub.ecominions.testsupport

import org.bukkit.Location
import org.bukkit.entity.Player
import wiki.ecohub.ecominions.api.island.IslandPrivilege
import wiki.ecohub.ecominions.api.island.IslandProvider
import wiki.ecohub.ecominions.api.island.MinionIsland
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** An island whose membership and privileges are plain mutable collections. */
class FakeIsland(
    override val provider: String,
    override val id: String,
    override val owner: UUID?,
    val members: MutableSet<UUID> = mutableSetOf(),
    val allowed: MutableMap<UUID, MutableSet<IslandPrivilege>> = mutableMapOf()
) : MinionIsland {
    override fun isAllowed(player: Player, privilege: IslandPrivilege): Boolean =
        allowed[player.uniqueId]?.contains(privilege) == true

    override fun isMember(uuid: UUID): Boolean = uuid == owner || uuid in members

    override fun members(): Collection<UUID> = (members + listOfNotNull(owner)).toSet()
}

/** A provider that answers from islands claimed on block positions. */
class FakeIslandProvider(override val id: String) : IslandProvider {
    private val claims = ConcurrentHashMap<BlockPosition, FakeIsland>()
    private val islands = ConcurrentHashMap.newKeySet<FakeIsland>()

    /** Makes [island] the answer for the block of each of [locations]. */
    fun claim(island: FakeIsland, vararg locations: Location) {
        islands += island
        locations.forEach { claims[BlockPosition.from(it)] = island }
    }

    override fun islandAt(location: Location): MinionIsland? = claims[BlockPosition.from(location)]

    override fun islandsOf(uuid: UUID): Collection<MinionIsland> = islands.filter { it.isMember(uuid) }

    private data class BlockPosition(val world: String?, val x: Int, val y: Int, val z: Int) {
        companion object {
            fun from(location: Location) =
                BlockPosition(
                    world = location.world?.name,
                    x = location.blockX,
                    y = location.blockY,
                    z = location.blockZ
                )
        }
    }
}
