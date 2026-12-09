package com.exanthiax.ecominions.levelling.integration

import com.exanthiax.ecominions.core.placeholders.DynamicInternalPlaceholder
import com.exanthiax.ecominions.core.placeholders.InternalPlaceholder
import com.exanthiax.ecominions.core.placeholders.PlaceholderSource
import com.exanthiax.ecominions.core.placeholders.TemplateContext
import com.exanthiax.ecominions.minions.integration.MinionPlaceholders
import com.exanthiax.ecominions.minions.model.MinionState
import com.exanthiax.ecominions.minions.service.Minion
import wiki.ecohub.math.toNumeral
import wiki.ecohub.modules.progression.placeholder.ProgressionPlaceholders

private const val PERCENT = 100
/**
 * The levelling slice's internal placeholders.
 *
 * Resolves against the same context key the minion placeholders use, so these
 * work anywhere `%level%` already does - hologram lines, the main menu title,
 * and spawn-item lore.
 */
class LevellingPlaceholders(
    private val infinityText: () -> String
) : PlaceholderSource {

    override fun internalPlaceholders(): List<InternalPlaceholder> = listOf(
        InternalPlaceholder("xp") { it.state()?.run { xp.toInt().toString() } },
        InternalPlaceholder("xp_required") { context ->
            context.state()?.let(::requiredText)
        },
        InternalPlaceholder("progress") { context ->
            context.state()?.let { state -> progressOf(state) }
        },
        InternalPlaceholder("max_level") { it.state()?.run { definition.levelling.maxLevel.toString() } },
        InternalPlaceholder("level_numeral") { it.state()?.run { level.toNumeral() } },
        InternalPlaceholder("previous_level") { it.state()?.let { state -> (state.level - 1).toString() } },
        InternalPlaceholder("previous_level_numeral") { it.state()?.let { state -> (state.level - 1).toNumeral() } }
    )

    /**
     * `%level_2%`, `%level_-1_numeral%` and so on, relative to the minion's current level.
     *
     * Every other levelling plugin already offered this in its lore; minions did not, which
     * made them the odd one out for no reason other than nobody having copied the regex here.
     * It now comes from the same shared resolver in eco that the others use.
     */
    override fun dynamicPlaceholders(): List<DynamicInternalPlaceholder> = listOf(
        DynamicInternalPlaceholder { key, context ->
            context.state()?.let { state ->
                ProgressionPlaceholders.resolveOffset(args = key, type = "level", value = state.level)
            }
        }
    )

    // Returns XP needed for the next level, or null when there is no next level.
    private fun requiredFor(state: MinionState): Double? {
        val levelling = state.definition.levelling
        val curve = levelling.curve?.takeIf { levelling.enabled && !state.isAtMaxLevel }
        return curve?.run { xpToReach(state.level + 1).takeIf { it.isFinite() && it > 0.0 } }
    }

    private fun requiredText(state: MinionState): String {
        val required = requiredFor(state) ?: return infinityText()
        return required.toInt().toString()
    }

    private fun progressOf(state: MinionState): String {
        val required = requiredFor(state) ?: return PERCENT.toString()
        return (state.xp / required * PERCENT).toInt().coerceIn(minimumValue = 0, maximumValue = PERCENT).toString()
    }

    private fun TemplateContext.state(): MinionState? =
        get<Minion>(MinionPlaceholders.MINION)?.state ?: get(MinionPlaceholders.STATE)
}
