package com.exanthiax.ecominions.fuel.integration

import com.exanthiax.ecominions.core.error.LoadContext
import com.exanthiax.ecominions.core.registry.ConfigLoader
import com.exanthiax.ecominions.fuel.model.Fuel
import wiki.ecohub.config.Config

/** Parses one file in `fuels/` into a [Fuel]. */
class FuelLoader : ConfigLoader<Fuel> {

    override fun load(id: String, config: Config, context: LoadContext): Fuel? {
        val itemLookup = config.getStringOrNull("item")
        val duration = config.getIntOrNull("duration-ticks")?.toLong() ?: DEFAULT_DURATION_TICKS
        val multiplier = config.getDoubleOrNull("speed-multiplier") ?: DEFAULT_MULTIPLIER
        return when {
            itemLookup.isNullOrBlank() -> {
                context.violation(param = "item", message = "no item configured - the fuel could never be consumed")
                null
            }

            duration <= 0 -> {
                context.violation(param = "duration-ticks", message = "must be positive, was $duration")
                null
            }

            multiplier <= 0.0 -> {
                context.violation(param = "speed-multiplier", message = "must be positive, was $multiplier")
                null
            }

            else -> {
                Fuel(
                    id = id,
                    displayName = config.getFormattedString("name"),
                    itemLookup = itemLookup,
                    durationTicks = duration,
                    speedMultiplier = multiplier
                )
            }
        }
    }

    private companion object {
        const val DEFAULT_DURATION_TICKS = 12_000L
        const val DEFAULT_MULTIPLIER = 1.25
    }
}
