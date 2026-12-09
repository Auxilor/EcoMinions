package com.exanthiax.ecominions.minions.ui

import com.exanthiax.ecominions.core.config.SettingsHolder
import com.exanthiax.ecominions.core.lifecycle.MinionClock
import com.exanthiax.ecominions.core.lifecycle.Tickable
import com.exanthiax.ecominions.minions.model.MinionSettings
import com.exanthiax.ecominions.minions.model.ParticleSettings
import com.exanthiax.ecominions.minions.service.Minion
import com.exanthiax.ecominions.minions.service.MinionActivityService
import com.exanthiax.ecominions.minions.service.MinionService
import com.exanthiax.ecominions.minions.service.MinionWorkArea
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.entity.Player
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.game.entity.isReachable
import wiki.ecohub.game.entity.runOwned

/**
 * Draws every live minion from one repeating task: pose, hologram and the
 * storage-full or idle particles.
 *
 * As with mining, the loop runs on the global region and hands each minion to the
 * region that owns its stand.
 */
class MinionRenderLoop(
    private val minions: MinionService,
    private val animator: MinionAnimator,
    private val hologram: MinionHologram,
    private val particles: ParticleEmitter,
    private val settings: SettingsHolder<MinionSettings>,
    private val activity: MinionActivityService,
    private val plugin: EcoPlugin
) : Tickable {

    override val tickInterval = RENDER_INTERVAL_TICKS

    override fun tick() {
        val now = MinionClock.now
        val hologramInterval = settings.value.hologramRefreshTicks

        for (minion in minions.all()) {
            minion.entity.runOwned(plugin) { render(minion, now, hologramInterval) }
        }
    }

    // An idle minion keeps its nameplate so it does not look broken, but
    // it must not bob, swing or emit its full-storage particles - it is
    // doing nothing. It gets its own idle particles instead.
    private fun render(minion: Minion, now: Long, hologramInterval: Int) {
        if (minion.entity.isDead) {
            return
        }

        val active = activity.isActive(minion)
        if (active) {
            animator.apply(minion, now)
        } else {
            animator.rest(minion)
        }

        if (now % hologramInterval < RENDER_INTERVAL_TICKS) {
            hologram.refresh(minion)
        }

        if (active) {
            emitFullParticles(minion, now)
            emitBoundaryBox(minion, now)
        } else {
            emitIdleParticles(minion, now)
        }
    }

    // Only drawn while storage is full, and only when someone is there to see it.
    private fun emitFullParticles(minion: Minion, now: Long) {
        if (minion.animation != Minion.AnimationState.FULL) {
            return
        }
        val layer = minion.state.definition.particles.full ?: return
        emitNearby(minion, now, layer, minion.state.definition.particles.fullPlayerRadius)
    }

    // Only drawn while the minion is idle, and only when someone is there to see it.
    private fun emitIdleParticles(minion: Minion, now: Long) {
        val layer = minion.state.definition.particles.idle ?: return
        emitNearby(minion, now, layer, minion.state.definition.particles.idlePlayerRadius)
    }

    // Outlines the mining box while the minion has nothing to mine, so its owner
    // can see the area that needs clearing. Only the owner sees it: a stalled farm
    // would otherwise blanket every passer-by in outlines.
    private fun emitBoundaryBox(minion: Minion, now: Long) {
        val layer = if (minion.animation == Minion.AnimationState.BLOCKED) {
            minion.state.definition.particles.blocked
                ?.takeIf { now % it.intervalTicks.coerceAtLeast(1) < RENDER_INTERVAL_TICKS }
        } else {
            null
        }
        val corner = layer?.let { minion.entity.location.block.location }
        val owner = corner?.let { boundaryWatcher(minion, it) }
        if (layer == null || corner == null || owner == null) {
            return
        }

        val edges = BoundaryBox.edges(
            radius = minion.stats.radius,
            height = minion.stats.height,
            floorOffset = MinionWorkArea.floorOffset(minion)
        )
        for (offset in edges) {
            particles.emitTo(owner, corner.clone().add(offset), layer)
        }
    }

    // The owner, when online, reachable and close enough to the corner to see the box.
    private fun boundaryWatcher(minion: Minion, corner: Location): Player? {
        val particles = minion.state.definition.particles
        val watchRadius = particles.blockedPlayerRadius.toDouble()
        return minion.state.owner?.let { Bukkit.getPlayer(it) }?.takeIf { owner ->
            owner.isReachable() &&
                owner.world == corner.world &&
                owner.location.distanceSquared(corner) <= watchRadius * watchRadius
        }
    }

    private fun emitNearby(minion: Minion, now: Long, layer: ParticleSettings.Layer, radius: Int) {
        if (now % layer.intervalTicks.coerceAtLeast(1) >= RENDER_INTERVAL_TICKS) {
            return
        }

        val watchRadius = radius.toDouble()
        val watched = minion.entity.world
            .getNearbyEntities(minion.entity.location, watchRadius, watchRadius, watchRadius)
            .any { it is Player }
        if (!watched) {
            return
        }

        particles.emit(minion.entity.location.clone().add(0.0, PARTICLE_HEIGHT, 0.0), layer)
    }

    private companion object {
        const val RENDER_INTERVAL_TICKS = 5L
        const val PARTICLE_HEIGHT = 1.6
    }
}
