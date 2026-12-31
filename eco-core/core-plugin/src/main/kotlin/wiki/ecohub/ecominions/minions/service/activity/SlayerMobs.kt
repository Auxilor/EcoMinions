package wiki.ecohub.ecominions.minions.service.activity

import org.bukkit.Location
import org.bukkit.NamespacedKey
import org.bukkit.block.Block
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.persistence.PersistentDataType
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.core.world.isSolidBlock
import wiki.ecohub.ecominions.minions.model.SlayerSettings
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.service.MinionWorkArea
import wiki.ecohub.ecominions.minions.service.WorkAreaEntities
import wiki.ecohub.game.entity.lookup.TestableEntity
import java.util.UUID
import kotlin.random.Random

/** The mobs slayers spawn for themselves: tagged with their minion, frozen and counted. */
class SlayerMobs(
    private val entities: WorkAreaEntities,
    private val spawner: (TestableEntity, Location) -> LivingEntity?,
    private val spawnedByKey: NamespacedKey,
    private val random: Random = Random.Default,
    private val canWork: (Minion, Block) -> Boolean = { _, _ -> true }
) {
    /** The living entities in [minion]'s box, whoever they belong to. */
    fun nearby(minion: Minion): List<LivingEntity> = entities.find(minion, LivingEntity::class.java)

    /** Whether [minion] may work where [entity] stands. */
    fun isReachable(minion: Minion, entity: LivingEntity): Boolean = canWork(minion, entity.location.block)

    /** Rebuilds [minion]'s live count from the tagged mobs in its box. */
    fun recount(minion: Minion) {
        if (minion.state.definition.type != MinionType.SLAYER) {
            return
        }
        val own = minion.uuid.toString()
        minion.mining.spawnedMobs.clear()
        minion.mining.spawnedMobs += nearby(minion)
            .filter { it.persistentDataContainer.get(spawnedByKey, PersistentDataType.STRING) == own }
            .map { it.uniqueId }
    }

    /** Counts a tagged mob that came back into the world with its chunk. */
    fun track(entity: Entity, minionOf: (UUID) -> Minion?) {
        spawnerOf(entity, minionOf)?.run { mining.spawnedMobs.add(entity.uniqueId) }
    }

    /** Stops counting a tagged mob that left the world. */
    fun forget(entity: Entity, minionOf: (UUID) -> Minion?) {
        spawnerOf(entity, minionOf)?.run { mining.spawnedMobs.remove(entity.uniqueId) }
    }

    fun isSpawned(entity: Entity): Boolean = entity.persistentDataContainer.has(spawnedByKey)

    // A mob another minion spawned, or a named mob no minion spawned.
    fun isClaimedElsewhere(minion: Minion, entity: LivingEntity): Boolean {
        val spawnedBy = entity.persistentDataContainer.get(spawnedByKey, PersistentDataType.STRING)
        return if (spawnedBy == null) entity.customName != null else spawnedBy != minion.uuid.toString()
    }

    /** Whether [minion] may keep more spawned mobs than it has. */
    fun hasRoom(minion: Minion, settings: SlayerSettings): Boolean =
        minion.mining.spawnedMobs.size < maxMobs(minion, settings)

    fun spawn(minion: Minion, settings: SlayerSettings): Boolean {
        val spot = MinionWorkArea.blocks(minion)
            .filter { isOpenSpot(it) && canWork(minion, it) }
            .randomOrNull(random)
        val mob = spot?.let { spawner(settings.targets.random(random), it.location.add(0.5, 0.0, 0.5)) }
        if (mob != null) {
            mob.setAI(false)
            mob.isPersistent = true
            mob.removeWhenFarAway = false
            mob.persistentDataContainer.set(spawnedByKey, PersistentDataType.STRING, minion.uuid.toString())
            minion.mining.spawnedMobs += mob.uniqueId
        }
        return mob != null
    }

    private fun spawnerOf(entity: Entity, minionOf: (UUID) -> Minion?): Minion? =
        entity.persistentDataContainer.get(spawnedByKey, PersistentDataType.STRING)
            ?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            ?.let(minionOf)

    private fun maxMobs(minion: Minion, settings: SlayerSettings): Int =
        minion.state.definition.baseStats
            .evaluate(settings.maxMobs, minion.level)
            .coerceAtLeast(1)
}

private fun isOpenSpot(block: Block): Boolean =
    block.isPassable &&
        block.world.getBlockAt(block.x, block.y + 1, block.z).isPassable &&
        block.world.getBlockAt(block.x, block.y - 1, block.z).isSolidBlock
