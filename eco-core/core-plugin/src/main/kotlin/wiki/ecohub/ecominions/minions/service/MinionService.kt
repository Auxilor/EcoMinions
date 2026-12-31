package wiki.ecohub.ecominions.minions.service

import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.core.plugin.startup.Prerequisite
import wiki.ecohub.ecominions.core.registry.ConfigDrivenRegistry
import wiki.ecohub.ecominions.libreforge.toDispatcher
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.game.entity.runOwned
import wiki.ecohub.rules.holder.HolderStates
import wiki.ecohub.rules.holder.updateEffects
import java.util.UUID

/**
 * Keeps every minion in step: who owns it, what it has bought, its level and its effects.
 */
class MinionService(
    val types: ConfigDrivenRegistry<MinionDefinition>,
    /** Every minion each owner has placed, loaded or not, from the owner's saved data. */
    val placed: PlacedMinionRegistry,
    private val repository: MinionStateRepository,
    private val activity: MinionActivityService,
    private val plugin: EcoPlugin,
    private val hooks: Hooks = Hooks()
) {
    /** What else happens when minions come, go or change hands. */
    data class Hooks(
        val onRegister: (Minion) -> Unit = {},
        val onRetire: (Minion) -> Unit = {},
        val onPlacedChanged: (UUID) -> Unit = {}
    )

    val live = LiveMinions()

    fun isActive(minion: Minion): Boolean = activity.isActive(minion)

    /** Also records the minion in its owner's data, which backfills minions placed before the registry existed. */
    fun register(minion: Minion): Minion {
        live.add(minion)
        minion.state.owner?.let { owner ->
            placed.add(owner, minion.uuid, minion.state.definition.id)
            hooks.onPlacedChanged(owner)
        }
        hooks.onRegister(minion)
        return minion
    }

    /** Unregisters a minion that is leaving the world for good, so its owner no longer counts it. */
    fun retire(minion: Minion) {
        minion.state.owner?.let { previous ->
            placed.remove(owner = previous, minion = minion.uuid)
            hooks.onPlacedChanged(previous)
        }
        hooks.onRetire(minion)
        unregister(minion)
    }

    /**
     * Forgets every minion [owner] placed except [keep]; any still in the world
     * record themselves again when they load.
     */
    fun forgetPlaced(owner: UUID, keep: Set<UUID> = emptySet()) {
        placed.clear(owner, keep)
        hooks.onPlacedChanged(owner)
    }

    fun unregister(minion: Minion) {
        live.remove(minion)
        minion.hologram?.remove()
        minion.hologram = null
    }

    /** Moves [minion] to [owner], or makes it unowned, keeping the owner index in step. */
    fun changeOwner(minion: Minion, owner: UUID?) {
        live.moveTo(minion, owner)
        minion.state.owner?.let { previous ->
            placed.remove(owner = previous, minion = minion.uuid)
            hooks.onPlacedChanged(previous)
        }
        owner?.let { ownerId ->
            placed.add(owner = ownerId, minion = minion.uuid, typeId = minion.state.definition.id)
            hooks.onPlacedChanged(ownerId)
        }
        updateState(minion, minion.state.copy(owner = owner))

        if (activity.isActive(minion)) {
            activity.resume(minion)
        } else {
            activity.markIdle(minion)
        }
    }

    /**
     * Applies a state change and routes it through [refreshEffects], so any holder
     * whose active/inactive status changed as a result has its stat contributions
     * updated via libreforge's enable/disable lifecycle.
     */
    fun updateState(minion: Minion, state: MinionState) {
        minion.state = state
        repository.save(minion)
        refreshEffects(minion)
    }

    /**
     * Brings every live minion in step with reloaded configs: its type
     * definition first, then its active holders, letting libreforge's
     * enable/disable lifecycle bring stat contributions back in step.
     *
     * A minion whose type no longer exists keeps the definition it has, so it
     * carries on until the next restart rather than breaking mid-session.
     *
     * Each minion is refreshed on the region that owns its stand.
     */
    fun refreshAll() {
        for (minion in live.all()) {
            minion.entity.runOwned(plugin) { refresh(minion) }
        }
    }

    private fun refresh(minion: Minion) {
        val reloaded = types.find(minion.state.definition.id)
        if (reloaded != null && reloaded !== minion.state.definition) {
            for (item in minion.rebind(reloaded)) {
                minion.entity.world.dropItemNaturally(minion.entity.location, item)
            }
        }
        refreshEffects(minion)
    }

    /**
     * Recomputes which holders and effects apply.
     *
     * Called explicitly because libreforge only polls players, entities and the
     * global dispatcher - a minion dispatcher is never swept automatically.
     * Conditions are re-evaluated too, as unchanged holders keep their old
     * results, and the change is applied now so a trigger fired straight
     * after (such as minion_place) already sees the holders. Folia can only
     * apply it a few ticks later, so such a trigger belongs in [onApplied].
     */
    fun refreshEffects(minion: Minion, onApplied: () -> Unit = {}) {
        minion.toDispatcher().apply {
            HolderStates.forceMarkAllProviders(this)
            updateEffects()
            HolderStates.flushNow(this)
        }

        if (Prerequisite.HAS_FOLIA.isMet) {
            plugin.scheduler.onEntity(minion.entity).runLater(EFFECT_DELAY_TICKS) { onApplied() }
        } else {
            onApplied()
        }
    }

    /**
     * Brings everything derived from level back in step after a level change.
     *
     * Base stats are level-scaled, so storage capacity can move, which is
     * structural rather than merely numeric - the same resize path
     * `EffectMinionCapacity` uses applies here.
     *
     * Runs on the region that owns the minion's stand, as the overflow is dropped there.
     */
    fun onLevelChanged(minion: Minion) {
        minion.entity.runOwned(plugin) {
            minion.stats.level = minion.state.level

            val overflow = minion.resizeStorage(minion.stats.storageSize)
            for (item in overflow) {
                minion.entity.world.dropItemNaturally(minion.entity.location, item)
            }

            refreshEffects(minion)
        }
    }

    private companion object {
        const val EFFECT_DELAY_TICKS = 3L
    }
}
