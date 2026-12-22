package wiki.ecohub.ecominions.minions.service

import wiki.ecohub.ecominions.api.event.MinionFuelExpireEvent
import wiki.ecohub.ecominions.api.event.MinionStorageFullEvent
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.core.event.EventDispatcher
import wiki.ecohub.ecominions.core.world.WorldSettings
import wiki.ecohub.ecominions.fuel.service.FuelService
import wiki.ecohub.ecominions.libreforge.MinionTriggerDispatch
import wiki.ecohub.ecominions.libreforge.toDispatcher
import wiki.ecohub.ecominions.libreforge.triggers.TriggerGroupMinionStatic
import wiki.ecohub.ecominions.libreforge.triggers.TriggerMinionFuelExpire
import wiki.ecohub.ecominions.libreforge.triggers.TriggerMinionStorageFull
import wiki.ecohub.ecominions.libreforge.triggers.TriggerMinionTick
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.service.activity.ActivityResult
import wiki.ecohub.ecominions.minions.service.activity.MinionActivity
import wiki.ecohub.rules.holder.updateEffects
import wiki.ecohub.rules.trigger.Trigger

/**
 * Drives one minion for a single tick.
 *
 * Holds no state of its own: everything that varies per minion lives in that
 * minion's [MiningState], so one instance serves every minion on the server.
 */
class MinionTicker(
    private val worlds: WorldSettings,
    private val fuels: FuelService,
    private val dispatch: MinionTriggerDispatch,
    private val events: EventDispatcher,
    private val work: TypeWork,
    private val polling: Polling = Polling()
) {
    /** What each minion type does with its turn. */
    data class TypeWork(
        val activityOf: (MinionType) -> MinionActivity,
        /** Feeders and breeders keep working with full storage: it holds their input, not their output. */
        val takesInput: (MinionDefinition) -> Boolean = { false }
    )

    /** What libreforge needs run for a minion, as it never polls one itself. */
    data class Polling(
        /** A lambda, not a reference: libreforge is not on the classpath yet when the plugin is constructed. */
        val dueTriggers: (Long) -> List<Trigger> = { TriggerGroupMinionStatic.dueOn(it) },
        val updateConditions: (Minion) -> Unit = { it.toDispatcher().updateEffects() }
    )

    fun tick(minion: Minion, now: Long) {
        if (minion.entity.isDead || worlds.isDisabled(minion.entity.world)) {
            return
        }

        checkFuelExpiry(minion)
        pollConditions(minion, now)

        val activity = work.activityOf(minion.state.definition.type)
        activity.onTick(minion, now)
        dispatch.trigger(minion, TriggerMinionTick)
        for (trigger in polling.dueTriggers(now)) {
            dispatch.trigger(minion, trigger)
        }

        if (now >= minion.mining.nextActionAt) {
            act(minion, activity, now)
        }
    }

    private fun act(minion: Minion, activity: MinionActivity, now: Long) {
        if (minion.isStorageFull && !work.takesInput(minion.state.definition)) {
            minion.animation = Minion.AnimationState.FULL
            if (!minion.mining.wasFull) {
                minion.mining.wasFull = true
                events.dispatch(MinionStorageFullEvent(minion))
            }
            dispatch.trigger(minion, TriggerMinionStorageFull)
            minion.mining.nextActionAt = now + FULL_RETRY_TICKS
        } else {
            minion.mining.wasFull = false
            minion.blockedReason = Minion.NO_TARGET
            apply(minion, activity.act(minion, now), now)
        }
    }

    private fun apply(minion: Minion, result: ActivityResult, now: Long) {
        val speed = fuels.effectiveSpeedTicks(minion, minion.stats.speedTicks)
        minion.mining.seededLastCycle = result == ActivityResult.SEEDED
        when (result) {
            ActivityResult.WORKED -> {
                minion.animation = Minion.AnimationState.MINING
                minion.mining.nextActionAt = now + speed + minion.stats.efficiencyTicks
            }
            ActivityResult.SEEDED, ActivityResult.BUSY -> {
                minion.animation = Minion.AnimationState.IDLE
                minion.mining.nextActionAt = now + speed
            }
            ActivityResult.BLOCKED -> {
                minion.animation = Minion.AnimationState.BLOCKED
                minion.mining.nextActionAt = now + speed
            }
        }
    }

    // Fuel expiry is never announced - it is inferred from the clock - so the
    // transition has to be spotted by comparing against the previous tick.
    private fun checkFuelExpiry(minion: Minion) {
        val burning = fuels.activeFuelOf(minion) != null

        if (minion.mining.wasBurningFuel && !burning) {
            dispatch.trigger(minion, TriggerMinionFuelExpire)
            minion.burningFuelId?.let { fuels.getById(it) }?.let { events.dispatch(MinionFuelExpireEvent(minion, it)) }
        }

        minion.mining.wasBurningFuel = burning
    }

    // libreforge never polls a custom dispatcher, so conditions that read
    // minion state (fuel, upgrades, storage, level) are re-evaluated here on
    // the same interval libreforge uses for players.
    private fun pollConditions(minion: Minion, now: Long) {
        if (now - minion.mining.conditionsPolledAt < CONDITION_POLL_TICKS) {
            return
        }
        minion.mining.conditionsPolledAt = now
        polling.updateConditions(minion)
    }

    private companion object {
        const val FULL_RETRY_TICKS = 20L
        const val CONDITION_POLL_TICKS = 20L
    }
}
