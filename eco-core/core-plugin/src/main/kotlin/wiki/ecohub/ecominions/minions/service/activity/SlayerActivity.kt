package wiki.ecohub.ecominions.minions.service.activity

import org.bukkit.entity.ArmorStand
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.entity.Tameable
import org.bukkit.event.entity.EntityDeathEvent
import wiki.ecohub.core.platform.Platform
import wiki.ecohub.ecominions.api.event.MinionKillEvent
import wiki.ecohub.ecominions.effectssystem.DropSource
import wiki.ecohub.ecominions.effectssystem.ownerPlayer
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionKillMob
import wiki.ecohub.ecominions.minions.model.KillRecord
import wiki.ecohub.ecominions.minions.model.KillSample
import wiki.ecohub.ecominions.minions.model.SlayerSettings
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.rules.trigger.DropCause
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

/**
 * Kills mobs in its box, and spawns frozen ones to kill when it self-seeds.
 *
 * A kill is `health = 0`, not damage: no damage event means eco never builds an
 * `EntityDeathByEntityEvent`, so eco does not add mob loot a second time.
 */
class SlayerActivity(
    val mobs: SlayerMobs,
    private val services: ActivityServices,
    private val ownerOf: (Minion) -> Player? = { it.ownerPlayer() },
    private val rewardOf: (LivingEntity) -> Int = { entity ->
        if (Platform.current.isPaper) (entity as? Mob)?.possibleExperienceReward ?: 0 else 0
    },
    private val random: Random = Random.Default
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
        mobs.hasRoom(minion, settings) && mobs.spawn(minion, settings) -> ActivityResult.SEEDED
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
        if (services.isListening(MinionKillEvent.getHandlerList()) && !services.events.dispatch(kill)) {
            return
        }

        val result = services.dispatch.drops(
            minion = minion,
            trigger = TriggerMinionKillMob,
            drops = kill.drops,
            source = DropSource(cause = DropCause.ENTITY, location = entity.location, entity = entity)
        )
        services.dispatch.storeAndDispatchCollect(minion, result.results.map { (item, _) -> item })
        services.experience.add(minion, kill.experience + result.results.sumOf { it.xp } + result.contributedExperience)
        minion.state = minion.state.withKillSample(
            KillSample.append(minion.state.killSample, KillRecord(kill.drops.map { it.clone() }, kill.experience))
        )
    }

    /** Drops a tagged mob that died or left the world some other way, so its slayer spawns again. */
    fun forget(entity: Entity, minionOf: (UUID) -> Minion?) {
        if (entity.uniqueId !in pendingDeaths) {
            mobs.forget(entity, minionOf)
        }
    }

    private fun targets(minion: Minion, settings: SlayerSettings): List<LivingEntity> =
        mobs.nearby(minion).filter { isTarget(minion, it, settings) }

    private fun isTarget(minion: Minion, entity: LivingEntity, settings: SlayerSettings): Boolean {
        return entity.isValid &&
            !entity.isDead &&
            entity.uniqueId !in pendingDeaths &&
            entity !is Player &&
            entity !is ArmorStand &&
            !entity.isOwnedPet() &&
            !mobs.isClaimedElsewhere(minion, entity) &&
            settings.targets.any { it.matches(entity) } &&
            mobs.isReachable(minion, entity)
    }

    private fun LivingEntity.isOwnedPet(): Boolean = this is Tameable && owner != null

    private companion object {
        const val NO_MOBS = "no-mobs"
    }
}
