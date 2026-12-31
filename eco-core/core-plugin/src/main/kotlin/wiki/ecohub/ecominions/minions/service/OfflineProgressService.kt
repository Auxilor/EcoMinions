package wiki.ecohub.ecominions.minions.service

import org.bukkit.inventory.ItemStack
import wiki.ecohub.ecominions.api.event.MinionOfflineProgressEvent
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.core.event.EventDispatcher
import wiki.ecohub.ecominions.effectssystem.DropSource
import wiki.ecohub.ecominions.effectssystem.MinionTriggerDispatch
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionMineBlock
import wiki.ecohub.ecominions.fuel.service.FuelService
import wiki.ecohub.ecominions.minions.model.MinionSettings
import wiki.ecohub.ecominions.minions.model.OfflineProgress
import wiki.ecohub.ecominions.minions.service.activity.MinionActivity
import wiki.ecohub.rules.trigger.DropCause

/** Credits a minion for the time it spent idle, and burns the fuel that took. */
class OfflineProgressService(
    private val settings: SettingsHolder<MinionSettings>,
    private val fuels: FuelService,
    private val dispatch: MinionTriggerDispatch,
    private val events: EventDispatcher,
    private val experience: ExperienceSink,
    private val activityOf: (MinionType) -> MinionActivity
) {
    /**
     * @param minion The minion to credit.
     * @param idleSince When the minion went idle.
     * @param now The current wall-clock time.
     */
    fun apply(minion: Minion, idleSince: Long, now: Long) {
        val activity = activityOf(minion.state.definition.type)
        if (!activity.hasWork(minion)) {
            return
        }

        val accumulated = mutableListOf<ItemStack>()
        var earned = 0
        val room = minion.storage.copy()

        val result = OfflineProgress.simulate(
            OfflineProgress.IdleWindow(
                elapsedMillis = now - idleSince,
                efficiency = settings.value.offlineEfficiency,
                stats = minion.stats,
                fuelRemainingMillis = minion.burningFuelRemainingMillis,
                fueledCycleTicks = fueledCycleTicksOf(minion)
            )
        ) {
            val cycle = activity.offlineCycle(minion)
            val stored = cycle != null && room.store(cycle.drops).isEmpty()
            if (stored) {
                accumulated += cycle.drops
                earned += cycle.experience
            }
            stored
        }

        val event = MinionOfflineProgressEvent(minion, now - idleSince, accumulated)
        if (!events.dispatch(event)) {
            return
        }

        experience.add(minion, earned + creditDrops(minion, event.drops))

        minion.burningFuelRemainingMillis =
            (minion.burningFuelRemainingMillis - result.fuelMillisConsumed).coerceAtLeast(0L)
    }

    // Fuel speed is read against the frozen remainder, so a minion that still has
    // fuel when it went idle mines at the fuelled rate for as long as it lasts.
    private fun fueledCycleTicksOf(minion: Minion): Int {
        val fuel = minion.burningFuelId?.let { fuels.getById(it) } ?: return minion.stats.cycleTicks
        return (fuel.applyTo(minion.stats.speedTicks) + minion.stats.efficiencyTicks).coerceAtLeast(1)
    }

    // Runs the whole window's drops through one trigger dispatch.
    //
    // One dispatch rather than one per cycle: the walk can credit up to
    // [OfflineProgress.MAX_SIMULATED_CYCLES] cycles on the login tick, and drop
    // effects are per-ItemStack modifiers, so they compose correctly over a batch.
    // The visible trade is that `chance:` rolls once per window - acceptable on a
    // path that is already scaled by offline-efficiency.
    private fun creditDrops(minion: Minion, drops: List<ItemStack>): Int {
        if (drops.isEmpty()) {
            return 0
        }

        val results = dispatch.drops(
            minion = minion,
            trigger = TriggerMinionMineBlock,
            drops = drops,
            source = DropSource(cause = DropCause.CUSTOM, location = minion.location),
            value = drops.size.toDouble()
        )

        dispatch.storeAndDispatchCollect(minion, results.results.map { (item, _) -> item })
        return results.results.sumOf { it.xp } + results.contributedExperience
    }
}
