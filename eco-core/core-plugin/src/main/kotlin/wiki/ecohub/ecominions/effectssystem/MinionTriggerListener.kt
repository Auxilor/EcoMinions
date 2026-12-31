package wiki.ecohub.ecominions.effectssystem

import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.rules.trigger.DispatchedTrigger

/**
 * Observes every trigger [MinionTriggerDispatch] sends.
 *
 * The composition root wires this up in the plugin's field initialisers.
 */
interface MinionTriggerListener {
    fun onTrigger(minion: Minion, dispatched: DispatchedTrigger)

    /** Ignores every dispatch, for the wiring that has nothing to observe. */
    object None : MinionTriggerListener {
        override fun onTrigger(minion: Minion, dispatched: DispatchedTrigger) = Unit
    }
}
