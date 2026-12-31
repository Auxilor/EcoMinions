package wiki.ecohub.ecominions.levelling.model

import wiki.ecohub.config.Config
import wiki.ecohub.config.ConfigurableElement
import wiki.ecohub.rules.argument.EffectArgumentList
import wiki.ecohub.rules.condition.ConditionList
import wiki.ecohub.rules.filter.FilterList
import wiki.ecohub.rules.trigger.DispatchedTrigger
import wiki.ecohub.rules.trigger.Trigger
import java.util.UUID

/**
 * One `xp-gain-method`, evaluated against a minion.
 *
 * Deliberately mirrors libreforge's own `Counter`/`BoundCounter` pair rather
 * than reusing it: `BoundCounter.accept` opens with
 * `trigger.dispatcher.get<Player>() ?: return`, and a minion dispatcher wraps a
 * Minion, so every minion dispatch would return immediately. `BoundCounters` is
 * internal, so the binding registry cannot be driven from here either.
 *
 * Evaluation order matches `BoundCounter` exactly, so admin config behaves the
 * same on a minion as it does on a player.
 */
class MinionCounter(
    val trigger: Trigger,
    override val config: Config,
    private val requirements: Requirements,
    private val amount: Amount
) : ConfigurableElement {
    /** What has to hold for the method to apply. */
    data class Requirements(
        val conditions: ConditionList,
        val filters: FilterList,
        val arguments: EffectArgumentList
    )

    /** How much XP the method grants: a fixed value, a multiple of the trigger's value, or that value itself. */
    data class Amount(
        val multiplierExpression: String?,
        val valueExpression: String?,
        val evaluate: (String, DispatchedTrigger) -> Double
    )

    override val uuid: UUID = UUID.randomUUID()

    /** @return The XP this method grants, or null if it does not apply at all. */
    fun amountFor(dispatched: DispatchedTrigger): Double? {
        val applies = dispatched.trigger == trigger &&
            requirements.filters.isMet(dispatched.data) &&
            requirements.conditions.areMetAndTrigger(dispatched)
        return if (applies && argumentsMet(dispatched)) valueFor(dispatched) else null
    }

    private fun argumentsMet(dispatched: DispatchedTrigger): Boolean {
        for (filter in requirements.filters) {
            filter.config.addInjectablePlaceholder(dispatched.placeholders)
        }
        for (condition in requirements.conditions) {
            condition.config.addInjectablePlaceholder(dispatched.placeholders)
        }
        config.addInjectablePlaceholder(dispatched.placeholders)

        val (argumentsMet, met, notMet) = requirements.arguments.checkMet(this, dispatched)
        if (argumentsMet) {
            met.forEach { it.ifMet(this, dispatched) }
        } else {
            notMet.forEach { it.ifNotMet(this, dispatched) }
        }
        return argumentsMet
    }

    private fun valueFor(dispatched: DispatchedTrigger): Double {
        val data = dispatched.data
        val (multiplierExpression, valueExpression, evaluate) = amount
        return when {
            valueExpression != null -> evaluate(valueExpression, dispatched)
            multiplierExpression != null -> data.value * evaluate(multiplierExpression, dispatched)
            else -> data.value
        }
    }
}
