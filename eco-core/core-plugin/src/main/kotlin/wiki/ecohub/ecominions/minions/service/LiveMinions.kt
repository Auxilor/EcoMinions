package wiki.ecohub.ecominions.minions.service

import org.bukkit.entity.Entity
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** The minions loaded right now, found by id, by stand or by owner. */
class LiveMinions {
    private val byUuid: MutableMap<UUID, Minion> = ConcurrentHashMap()
    private val byOwner: MutableMap<UUID, MutableSet<UUID>> = ConcurrentHashMap()

    fun all(): Collection<Minion> = byUuid.values

    fun getByUuid(uuid: UUID): Minion? = byUuid[uuid]

    fun getByEntity(entity: Entity): Minion? =
        byUuid[entity.uniqueId] ?: byUuid.values.firstOrNull { it.entity.uniqueId == entity.uniqueId }

    /** @return Every live minion owned by [owner]. Snapshotted, so callers may mutate. */
    fun ownedBy(owner: UUID): List<Minion> = byOwner[owner].orEmpty().mapNotNull { byUuid[it] }

    fun add(minion: Minion) {
        byUuid[minion.uuid] = minion
        minion.state.owner?.let { index(minion, it) }
    }

    fun remove(minion: Minion) {
        byUuid.remove(minion.uuid)
        minion.state.owner?.let { byOwner[it]?.remove(minion.uuid) }
    }

    /** Files [minion] under [owner] instead of the owner its state names. */
    fun moveTo(minion: Minion, owner: UUID?) {
        minion.state.owner?.let { byOwner[it]?.remove(minion.uuid) }
        owner?.let { index(minion, it) }
    }

    fun clear() {
        byUuid.clear()
        byOwner.clear()
    }

    private fun index(minion: Minion, owner: UUID) {
        byOwner.computeIfAbsent(owner) { ConcurrentHashMap.newKeySet() }.add(minion.uuid)
    }
}
