package com.exanthiax.ecominions.minions.integration

import com.exanthiax.ecominions.api.minion.MinionType
import com.exanthiax.ecominions.core.error.LoadContext
import com.exanthiax.ecominions.minions.model.MinionDefinition
import wiki.ecohub.config.Config
import wiki.ecohub.math.evaluateExpression
import wiki.ecohub.math.evaluateExpressionOrNull
import wiki.ecohub.modules.progression.level.LevelInjectable
import wiki.ecohub.ui.placeholder.placeholderContext
import kotlin.math.roundToInt

/** Reads and checks a minion's `base-stats` section. */
class BaseStatsLoader(
    /** config.yml's ceiling on any type's declared slots. Read per load, so reloads apply. */
    private val hardSlotCap: () -> Int
) {
    /**
     * Checks every `base-stats` value at level 1 and at the type's top level.
     *
     * A value that does not evaluate rejects the type: it would read as 0, and a
     * speed of 0 is clamped to mining every tick. A value out of range only warns,
     * because reads clamp it as they always have. Every value is checked before
     * rejecting, so one reload reports every problem in the file.
     */
    fun validate(config: Config, maxLevel: Int, context: LoadContext): Boolean {
        val stats = context.with("base-stats")
        val levels = setOf(1, maxLevel)
        val evaluated = BASE_STAT_MINIMUMS.mapValues { (key, _) ->
            val raw = config.getStringOrNull("base-stats.$key")?.takeIf { it.isNotBlank() }
            if (raw == null && key != "height") {
                stats.violation(param = key, message = "is not set")
            }
            if (raw == null) emptyList() else evaluateLevels(key, raw, levels, stats)
        }
        for ((key, values) in evaluated) {
            val minimum = BASE_STAT_MINIMUMS.getValue(key)
            values.orEmpty().firstOrNull { it < minimum }?.let { value ->
                stats.violation(
                    param = key,
                    message = "evaluates to ${value.toInt()}, below the minimum of $minimum - it is raised to $minimum"
                )
            }
        }

        val slots = evaluated.getValue("storage-slots").orEmpty()
        val maxSlots = evaluated.getValue("max-storage-slots").orEmpty()
        slots.zip(maxSlots).firstOrNull { (current, max) -> current > max }?.let { (current, max) ->
            stats.violation(
                param = "storage-slots",
                message = "${current.toInt()} is above max-storage-slots (${max.toInt()}) - it is lowered to " +
                    "${max.toInt()}"
            )
        }
        maxSlots.firstOrNull { it > hardSlotCap() }?.let { slots ->
            stats.violation(
                param = "max-storage-slots",
                message = "${slots.toInt()} is above minion.hard-slot-cap (${hardSlotCap()}) - it is lowered to " +
                    "${hardSlotCap()}"
            )
        }
        return evaluated.values.none { it == null }
    }

    /**
     * `max-storage-slots`, like every other stat here, may be a `%level%`
     * expression - it is just rounded rather than truncated, and always clamped
     * to `minion.hard-slot-cap` on every read, in [MinionDefinition.BaseStats.maxStorageSlotsAt].
     */
    fun load(config: Config, type: MinionType, floorOffset: Int): MinionDefinition.BaseStats =
        MinionDefinition.BaseStats(
            speedTicks = config.getString("base-stats.speed-ticks"),
            efficiencyTicks = config.getString("base-stats.efficiency-ticks"),
            radius = config.getString("base-stats.radius"),
            height = config.getStringOrNull("base-stats.height")?.takeIf { it.isNotBlank() }
                ?: MinionDefinition.defaultHeight(type),
            floorOffset = floorOffset,
            storageSlots = config.getString("base-stats.storage-slots"),
            maxStorageSlots = config.getString("base-stats.max-storage-slots"),
            regenDelayTicks = config.getString("base-stats.regen-delay-ticks"),
            hardSlotCap = hardSlotCap(),
            evaluate = { expression, level ->
                evaluateExpression(
                    expression,
                    placeholderContext(injectable = LevelInjectable(level))
                ).toInt()
            },
            evaluateRounded = { expression, level ->
                evaluateExpression(
                    expression,
                    placeholderContext(injectable = LevelInjectable(level))
                ).roundToInt()
            }
        )

    private companion object {
        val BASE_STAT_MINIMUMS = mapOf(
            "speed-ticks" to 1,
            "efficiency-ticks" to 0,
            "radius" to 1,
            "height" to 1,
            "storage-slots" to 1,
            "max-storage-slots" to 1,
            "regen-delay-ticks" to 1
        )
    }

    // Null, once reported, when any level does not evaluate.
    private fun evaluateLevels(key: String, raw: String, levels: Set<Int>, stats: LoadContext): List<Double>? {
        val values = levels.map { level ->
            evaluateExpressionOrNull(raw, placeholderContext(injectable = LevelInjectable(level)))
        }
        return if (values.any { it == null }) {
            stats.invalid(param = key, value = raw, expected = "a number or %level% expression")
        } else {
            values.filterNotNull()
        }
    }
}
