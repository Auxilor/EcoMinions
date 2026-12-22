package wiki.ecohub.ecominions.levelling.integration

import wiki.ecohub.config.Config
import wiki.ecohub.config.section.separatorAmbivalent
import wiki.ecohub.ecominions.core.error.LoadContext
import wiki.ecohub.ecominions.levelling.model.LevellingSpec
import wiki.ecohub.ecominions.levelling.model.MinionCounter
import wiki.ecohub.math.evaluateExpression
import wiki.ecohub.modules.progression.curve.LevelCurve
import wiki.ecohub.modules.progression.curve.LevelCurves
import wiki.ecohub.modules.progression.level.LevelInjectable
import wiki.ecohub.rules.argument.EffectArguments
import wiki.ecohub.rules.chain.NormalExecutorFactory
import wiki.ecohub.rules.condition.Conditions
import wiki.ecohub.rules.effect.Effects
import wiki.ecohub.rules.filter.Filters
import wiki.ecohub.rules.trigger.DispatchedTrigger
import wiki.ecohub.rules.trigger.Triggers
import wiki.ecohub.ui.placeholder.placeholderContext

/**
 * Parses a minion definition's `levelling:` block.
 *
 * A broken levelling block degrades the type to non-levelling rather than
 * rejecting the file: the rest of the config is still valid and the minion
 * still mines. A levelling typo must not delete a working minion.
 */
class LevellingLoader {

    fun load(config: Config, context: LoadContext): LevellingSpec =
        if (config.has(SECTION) && config.getSubsection(SECTION).getBool("enabled")) {
            loadEnabled(config.getSubsection(SECTION), context.with(SECTION))
        } else {
            LevellingSpec.DISABLED
        }

    private fun loadEnabled(section: Config, scoped: LoadContext): LevellingSpec {
        val curve = readCurve(section, scoped)
        if (curve == null) {
            scoped.violation(
                param = "xp-formula",
                message = "levelling is enabled but no xp-formula or xp-requirements is set - " +
                    "the minion could never level, so levelling has been disabled for this type"
            )
            return LevellingSpec.DISABLED
        }

        return LevellingSpec(
            enabled = true,
            curve = curve,
            gainMethods = readGainMethods(section, scoped),
            conditions = Conditions.compile(
                section.getSubsections("conditions"),
                scoped.violationContext.with("conditions")
            ),
            levelUpEffects = Effects.compileChain(
                section.getSubsections("level-up-effects"),
                NormalExecutorFactory.create(),
                scoped.violationContext.with("level-up-effects")
            )
        )
    }

    // load() reports this case itself, with a message specific to a
    // levelling block that is enabled but has nothing to level from -
    // skip LevelCurves' generic problem so the existing violation
    // output is not duplicated.
    internal fun readCurve(section: Config, context: LoadContext): LevelCurve? {
        val maxLevel = section.getIntOrNull("max-level")
        val formula = section.getStringOrNull("xp-formula")
        val requirements = section.getDoublesOrNull("xp-requirements")

        val parsed = LevelCurves.parse(
            formula = formula,
            requirements = requirements,
            maxLevel = maxLevel,
            startLevel = 1,
            freeFirstLevel = false
        ) { expression, level ->
            evaluateExpression(
                expression,
                placeholderContext(injectable = LevelInjectable(level))
            )
        }

        if (parsed.curve is LevelCurve.None) {
            return null
        }

        for (problem in parsed.problems) {
            context.violation(param = problem.path, message = problem.message)
        }

        return parsed.curve
    }

    private fun readGainMethods(section: Config, context: LoadContext): List<MinionCounter> =
        section.getSubsections("xp-gain-methods").mapNotNull { raw ->
            readGainMethod(raw.separatorAmbivalent(), context.with("xp-gain-methods"))
        }

    private fun readGainMethod(config: Config, context: LoadContext): MinionCounter? {
        val triggerId = config.getStringOrNull("trigger")
        val trigger = triggerId?.let { Triggers[it] }
        val multiplier = config.getStringOrNull("multiplier")
        val value = config.getStringOrNull("value")
        val violations = context.violationContext

        return when {
            triggerId == null -> {
                context.required(
                    value = null,
                    param = "trigger",
                    message = "no trigger set - the method could never grant xp"
                )
            }

            trigger == null -> {
                context.unknown(param = "trigger", value = triggerId, known = Triggers.values().map { it.id })
            }

            multiplier != null && value != null -> {
                context.violation(param = "value", message = "cannot specify both multiplier and value")
                null
            }

            else -> {
                MinionCounter(
                    trigger = trigger,
                    config = config.getSubsection("args"),
                    requirements = MinionCounter.Requirements(
                        conditions = Conditions.compile(
                            config.getSubsections("conditions"),
                            violations.with("conditions")
                        ),
                        filters = Filters.compile(config.getSubsection("filters"), violations.with("filters")),
                        arguments = EffectArguments.compile(config.getSubsection("args"), violations.with("args"))
                    ),
                    amount = MinionCounter.Amount(
                        multiplierExpression = multiplier,
                        valueExpression = value,
                        evaluate = ::evaluateFor
                    )
                )
            }
        }
    }

    private fun evaluateFor(expression: String, dispatched: DispatchedTrigger): Double =
        evaluateExpression(
            expression,
            placeholderContext(player = dispatched.data.player)
        )

    private companion object {
        const val SECTION = "levelling"
    }
}
