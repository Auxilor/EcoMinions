package wiki.ecohub.ecominions.minions.service

import wiki.ecohub.ecominions.api.event.MinionFuelExpireEvent
import wiki.ecohub.ecominions.core.event.EventDispatcher
import wiki.ecohub.ecominions.effectssystem.MinionTriggerDispatch
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionFuelExpire
import wiki.ecohub.ecominions.fuel.service.FuelService

/**
 * Fires the expiry of a fuel that ran out since the last check.
 *
 * Fuel expiry is never announced - it is inferred from the clock - so it has to be checked every
 * tick, and before new fuel goes in: a feeder can refuel a minion before that minion's own tick.
 */
internal fun Minion.checkFuelExpiry(fuels: FuelService, dispatch: MinionTriggerDispatch, events: EventDispatcher) {
    val burning = fuels.activeFuelOf(this) != null

    if (mining.wasBurningFuel && !burning) {
        dispatch.trigger(this, TriggerMinionFuelExpire)
        burningFuelId?.let { fuels.getById(it) }?.let { events.dispatch(MinionFuelExpireEvent(this, it)) }
    }

    mining.wasBurningFuel = burning
}
