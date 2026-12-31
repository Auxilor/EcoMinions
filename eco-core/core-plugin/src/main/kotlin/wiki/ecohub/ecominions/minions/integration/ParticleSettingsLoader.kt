package wiki.ecohub.ecominions.minions.integration

import wiki.ecohub.config.Config
import wiki.ecohub.ecominions.core.error.LoadContext
import wiki.ecohub.ecominions.minions.model.ParticleSettings
import wiki.ecohub.game.particle.EmptyParticle
import wiki.ecohub.game.particle.Particles

/** Parses the `particles` section of a minion definition. */
class ParticleSettingsLoader(private val defaults: () -> ParticleSettings = { ParticleSettings.DEFAULT }) {

    fun load(section: Config?, context: LoadContext): ParticleSettings {
        if (section == null) {
            return defaults()
        }

        val default = defaults()

        return ParticleSettings(
            full = layer(section, "full", default.full, context),
            fullPlayerRadius = section.getIntOrNull("full.nearby-player-radius") ?: DEFAULT_RADIUS,
            idle = layer(section, "idle", default.idle, context),
            idlePlayerRadius = section.getIntOrNull("idle.nearby-player-radius") ?: DEFAULT_RADIUS,
            blocked = layer(section, "blocked", default.blocked, context),
            blockedPlayerRadius = section.getIntOrNull("blocked.nearby-player-radius") ?: DEFAULT_RADIUS
        )
    }

    // Returns the configured layer, null when it is explicitly disabled, or [default]
    // when the section is absent or its particle is invalid.
    private fun layer(
        section: Config,
        name: String,
        default: ParticleSettings.Layer?,
        context: LoadContext
    ): ParticleSettings.Layer? {
        val layer = section.getSubsection(name)

        return if (!layer.has("enabled")) {
            default
        } else if (layer.getBool("enabled")) {
            readLayer(layer, context.with("particles.$name")) ?: default
        } else {
            null
        }
    }

    // `particle` is an eco particle string, so a type can use any particle eco
    // knows: `flame`, `dust:ff5050`, `dust_transition:ff0000:0000ff`.
    private fun readLayer(section: Config, context: LoadContext): ParticleSettings.Layer? {
        val name = section.getString("particle")
        val particle = Particles.lookup(name)
        if (particle is EmptyParticle) {
            return context.invalid(param = "particle", value = name, expected = "a particle eco recognises")
        }

        return ParticleSettings.Layer(
            particle = particle,
            intervalTicks = section.getIntOrNull("interval-ticks") ?: DEFAULT_INTERVAL,
            count = section.getIntOrNull("count") ?: 1,
            offset = section.getDoubleOrNull("offset") ?: DEFAULT_OFFSET
        )
    }

    private companion object {
        const val DEFAULT_RADIUS = 16
        const val DEFAULT_INTERVAL = 10
        const val DEFAULT_OFFSET = 0.2
    }
}
