package wiki.ecohub.ecominions.minions.service.activity

import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.block.Block
import org.bukkit.block.data.Levelled
import org.bukkit.entity.Player
import wiki.ecohub.ecominions.api.event.MinionCatchEvent
import wiki.ecohub.ecominions.core.world.isSolidBlock
import wiki.ecohub.ecominions.effectssystem.DropSource
import wiki.ecohub.ecominions.effectssystem.ownerPlayer
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionCatchFish
import wiki.ecohub.ecominions.minions.service.FishingLootRoller
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.service.MinionWorkArea
import wiki.ecohub.rules.trigger.DropCause
import kotlin.random.Random

/** Casts into water sources in its box. Self-seeding lays the pool one source at a time. */
class FishingActivity(
    private val roller: FishingLootRoller,
    private val services: ActivityServices,
    private val ownerOf: (Minion) -> Player? = { it.ownerPlayer() },
    private val pool: WaterAccess = WaterAccess(),
    private val random: Random = Random.Default,
    private val canWork: (Minion, Block) -> Boolean = { _, _ -> true }
) : MinionActivity {

    override fun onTick(minion: Minion, now: Long) {
        val water = minion.mining.pendingCatch ?: return
        if (now < minion.mining.breakAt) {
            return
        }
        minion.mining.pendingCatch = null
        if (pool.isSource(water)) {
            catch(minion, water)
        }
    }

    override fun act(minion: Minion, now: Long): ActivityResult {
        val settings = minion.state.definition.fishing
        val seeded = settings != null &&
            minion.state.definition.placement.selfSeed &&
            !minion.mining.seededLastCycle &&
            seed(minion)
        val water = if (settings == null || seeded) {
            null
        } else {
            waterOf(minion, settings.minWater).takeIf { it.size >= settings.minWater }?.random(random)
        }

        return when {
            settings == null -> {
                ActivityResult.BLOCKED
            }

            seeded -> {
                ActivityResult.SEEDED
            }

            water == null -> {
                minion.blockedReason = NO_WATER
                ActivityResult.BLOCKED
            }

            else -> {
                minion.mining.pendingCatch = water
                minion.mining.breakAt = now + minion.stats.efficiencyTicks
                pool.splash(water)
                ActivityResult.WORKED
            }
        }
    }

    override fun hasWork(minion: Minion): Boolean {
        val settings = minion.state.definition.fishing ?: return false
        return minion.state.definition.placement.selfSeed || scan(minion).size >= settings.minWater
    }

    override fun offlineCycle(minion: Minion): OfflineYield? {
        val settings = minion.state.definition.fishing ?: return null
        if (minion.mining.waterBlocks.isEmpty()) {
            minion.mining.waterBlocks = scan(minion)
        }
        val water = minion.mining.waterBlocks.takeIf { it.size >= settings.minWater }?.random(random)
        return water?.let { roller.roll(minion, it.location, null) }
    }

    private fun catch(minion: Minion, water: Block) {
        val roll = roller.roll(minion, water.location, ownerOf(minion))
        val event = MinionCatchEvent(minion, water, roll.drops.toMutableList(), roll.experience)
        if (services.isListening(MinionCatchEvent.getHandlerList()) && !services.events.dispatch(event)) {
            return
        }
        val result = services.dispatch.drops(
            minion = minion,
            trigger = TriggerMinionCatchFish,
            drops = event.drops,
            source = DropSource(cause = DropCause.CUSTOM, location = water.location, block = water)
        )
        services.dispatch.storeAndDispatchCollect(minion, result.results.map { (item, _) -> item })
        val earned = event.experience + result.results.sumOf { it.xp } + result.contributedExperience
        services.experience.add(minion, earned)
    }

    // Cached between rescans, except while short of water, so a pool built by hand is found on the next cycle.
    private fun waterOf(minion: Minion, minWater: Int): List<Block> {
        val mining = minion.mining
        if (mining.waterScanDue <= 0 || mining.waterBlocks.size < minWater) {
            mining.waterBlocks = scan(minion)
            mining.waterScanDue = RESCAN_CYCLES
        }
        mining.waterScanDue--
        return mining.waterBlocks
    }

    private fun scan(minion: Minion): List<Block> = MinionWorkArea.blocks(minion).filter(pool.isSource)

    private fun seed(minion: Minion): Boolean {
        val spot = MinionWorkArea.blocks(minion)
            .filter { block ->
                (block.type == Material.AIR || isFlowingWater(block)) &&
                    block.world.getBlockAt(block.x, block.y - 1, block.z).isSolidBlock &&
                    canWork(minion, block)
            }
            .randomOrNull(random)
            ?: return false
        spot.type = Material.WATER
        minion.mining.seeded += spot.location
        minion.mining.waterScanDue = 0
        return true
    }

    private companion object {
        const val NO_WATER = "no-water"
        const val RESCAN_CYCLES = 20
    }
}

/** How a fishing minion finds water and shows its cast. */
class WaterAccess(
    val isSource: (Block) -> Boolean = ::isStillWater,
    val splash: (Block) -> Unit = { block ->
        block.world.spawnParticle(Particle.SPLASH, block.location.add(BLOCK_CENTRE, 1.0, BLOCK_CENTRE), SPLASH_COUNT)
    }
)

private const val SPLASH_COUNT = 8
private const val BLOCK_CENTRE = 0.5

private fun isStillWater(block: Block): Boolean =
    block.type == Material.WATER && (block.blockData as? Levelled)?.level == 0

private fun isFlowingWater(block: Block): Boolean =
    block.type == Material.WATER && !isStillWater(block)
