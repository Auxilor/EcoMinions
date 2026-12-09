package com.exanthiax.ecominions.minions.service.activity

import com.exanthiax.ecominions.api.event.MinionKillEvent
import com.exanthiax.ecominions.api.minion.MinionType
import com.exanthiax.ecominions.core.event.EventDispatcher
import com.exanthiax.ecominions.core.world.isSolidBlock
import com.exanthiax.ecominions.libreforge.MinionTriggerDispatch
import com.exanthiax.ecominions.libreforge.ownerPlayer
import com.exanthiax.ecominions.libreforge.triggers.TriggerMinionKillMob
import com.exanthiax.ecominions.minions.model.KillRecord
import com.exanthiax.ecominions.minions.model.KillSample
import com.exanthiax.ecominions.minions.model.SlayerSettings
import com.exanthiax.ecominions.minions.service.ExperienceSink
import com.exanthiax.ecominions.minions.service.Minion
import com.exanthiax.ecominions.minions.service.MinionWorkArea
import com.exanthiax.ecominions.minions.service.WorkAreaEntities
import org.bukkit.Location
import org.bukkit.NamespacedKey
import org.bukkit.block.Block
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.entity.Tameable
import org.bukkit.event.HandlerList
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.persistence.PersistentDataType
import wiki.ecohub.core.platform.Platform
import wiki.ecohub.game.entity.lookup.TestableEntity
import wiki.ecohub.rules.trigger.DropCause
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

/**
 * Kills mobs in its box, and spawns frozen ones to kill when it self-seeds.
 *
 * A kill is `health = 0`, not damage: no damage event means eco never builds an
 * `EntityDeathByEntityEvent`, so libreforge does not add mob loot a second time.
 */
class SlayerActivity(
    private val entities: WorkAreaEntities,
    private val spawner: (TestableEntity, Location) -> LivingEntity?,
    private val dispatch: MinionTriggerDispatch,
    private val events: EventDispatcher,
    private val experience: ExperienceSink,
    private val spawnedByKey: NamespacedKey,
    private val ownerOf: (Minion) -> Player? = { it.ownerPlayer() },
    private val listening: (HandlerList) -> Boolean = { it.registeredListeners.isNotEmpty() },
    private val rewardOf: (LivingEntity) -> Int = { entity ->
        if (Platform.current.isPaper) (entity as? Mob)?.possibleExperienceReward ?: 0 else 0
    },
    private val random: Random = Random.Default,
    private val canWork: (Minion, Block) -> Boolean = { _, _ -> true }
) : MinionActivity {

    private val pendingDeaths: MutableMap<UUID, Minion> = ConcurrentHashMap()

    override fun onTick(minion: Minion, now: Long) {
        val target = minion.mining.pendingKill
        if (target == null || now < minion.mining.breakAt) {
            return
        }
        minion.mining.pendingKill = null
        if (target.isValid && !target.isDead) {
            pendingDeaths[target.uniqueId] = minion
            if (minion.state.definition.slayer?.creditOwner == true && Platform.current.isPaper) {
                ownerOf(minion)?.let(target::setKiller)
            }
            target.health = 0.0
        }
    }

    override fun act(minion: Minion, now: Long): ActivityResult {
        val settings = minion.state.definition.slayer
        val target = settings?.let { targets(minion, it).randomOrNull(random) }
        return when {
            settings == null -> {
                ActivityResult.BLOCKED
            }

            target != null -> {
                minion.mining.pendingKill = target
                minion.mining.breakAt = now + minion.stats.efficiencyTicks
                ActivityResult.WORKED
            }

            else -> {
                minion.blockedReason = NO_MOBS
                replenish(minion, settings)
            }
        }
    }

    private fun replenish(minion: Minion, settings: SlayerSettings): ActivityResult = when {
        !minion.state.definition.placement.selfSeed -> ActivityResult.BLOCKED
        minion.mining.spawnedMobs.size < maxMobs(minion, settings) && spawn(minion, settings) -> ActivityResult.SEEDED
        else -> ActivityResult.BUSY
    }

    override fun hasWork(minion: Minion): Boolean {
        val settings = minion.state.definition.slayer ?: return false
        return minion.state.definition.placement.selfSeed || targets(minion, settings).isNotEmpty()
    }

    override fun offlineCycle(minion: Minion): OfflineYield? =
        minion.state.killSample.randomOrNull(random)?.let { record ->
            OfflineYield(record.drops.map { it.clone() }, record.experience)
        }

    /** @return true if this was a minion kill, which this call has now stored. */
    fun onDeath(event: EntityDeathEvent): Boolean {
        val entity = event.entity
        val minion = pendingDeaths.remove(entity.uniqueId) ?: return false
        minion.mining.spawnedMobs -= entity.uniqueId
        minion.state.definition.slayer?.let { settings -> creditKill(event, minion, settings) }
        return true
    }

    private fun creditKill(event: EntityDeathEvent, minion: Minion, settings: SlayerSettings) {
        val entity = event.entity
        val configured = settings.drops.takeUnless { it.isEmpty }?.roll(random)
        val kill = MinionKillEvent(
            minion,
            entity,
            (configured?.drops ?: event.drops.map { it.clone() }).toMutableList(),
            configured?.experience ?: event.droppedExp.takeIf { it > 0 } ?: rewardOf(entity)
        )
        event.drops.clear()
        event.droppedExp = 0
        if (listening(MinionKillEvent.getHandlerList()) && !events.dispatch(kill)) {
            return
        }

        val result = dispatch.drops(
            minion = minion,
            trigger = TriggerMinionKillMob,
            drops = kill.drops,
            block = null,
            location = entity.location,
            cause = DropCause.ENTITY,
            entity = entity
        )
        dispatch.storeAndDispatchCollect(minion, result.results.map { (item, _) -> item })
        experience.add(minion, kill.experience + result.results.sumOf { it.xp } + result.contributedExperience)
        minion.state = minion.state.withKillSample(
            KillSample.append(minion.state.killSample, KillRecord(kill.drops.map { it.clone() }, kill.experience))
        )
    }

    /** Rebuilds [minion]'s live count from the tagged mobs in its box. */
    fun recount(minion: Minion) {
        if (minion.state.definition.type != MinionType.SLAYER) {
            return
        }
        val own = minion.uuid.toString()
        minion.mining.spawnedMobs.clear()
        minion.mining.spawnedMobs += entities.find(minion, LivingEntity::class.java)
            .filter { it.persistentDataContainer.get(spawnedByKey, PersistentDataType.STRING) == own }
            .map { it.uniqueId }
    }

    /** Drops a tagged mob that died or left the world some other way, so its slayer spawns again. */
    fun forget(entity: Entity, minionOf: (UUID) -> Minion?) {
        if (entity.uniqueId in pendingDeaths) {
            return
        }
        spawnerOf(entity, minionOf)?.run { mining.spawnedMobs.remove(entity.uniqueId) }
    }

    /** Counts a tagged mob that came back into the world with its chunk. */
    fun track(entity: Entity, minionOf: (UUID) -> Minion?) {
        spawnerOf(entity, minionOf)?.run { mining.spawnedMobs.add(entity.uniqueId) }
    }

    fun isSpawned(entity: Entity): Boolean = entity.persistentDataContainer.has(spawnedByKey)

    private fun spawnerOf(entity: Entity, minionOf: (UUID) -> Minion?): Minion? =
        entity.persistentDataContainer.get(spawnedByKey, PersistentDataType.STRING)
            ?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            ?.let(minionOf)

    private fun targets(minion: Minion, settings: SlayerSettings): List<LivingEntity> =
        entities.find(minion, LivingEntity::class.java).filter { isTarget(minion, it, settings) }

    private fun isTarget(minion: Minion, entity: LivingEntity, settings: SlayerSettings): Boolean {
        return entity.isValid &&
            !entity.isDead &&
            entity.uniqueId !in pendingDeaths &&
            entity !is Player &&
            entity !is ArmorStand &&
            !entity.isOwnedPet() &&
            !isClaimedElsewhere(minion, entity) &&
            settings.targets.any { it.matches(entity) } &&
            canWork(minion, entity.location.block)
    }

    // A mob another minion spawned, or a named mob no minion spawned.
    private fun isClaimedElsewhere(minion: Minion, entity: LivingEntity): Boolean {
        val spawnedBy = entity.persistentDataContainer.get(spawnedByKey, PersistentDataType.STRING)
        return if (spawnedBy == null) entity.customName != null else spawnedBy != minion.uuid.toString()
    }

    private fun LivingEntity.isOwnedPet(): Boolean = this is Tameable && owner != null

    private fun maxMobs(minion: Minion, settings: SlayerSettings): Int =
        minion.state.definition.baseStats
            .evaluate(settings.maxMobs, minion.level)
            .coerceAtLeast(1)

    private fun spawn(minion: Minion, settings: SlayerSettings): Boolean {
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

    private fun isOpenSpot(block: Block): Boolean =
        block.isPassable &&
            block.world.getBlockAt(block.x, block.y + 1, block.z).isPassable &&
            block.world.getBlockAt(block.x, block.y - 1, block.z).isSolidBlock

    private companion object {
        const val NO_MOBS = "no-mobs"
    }
}
