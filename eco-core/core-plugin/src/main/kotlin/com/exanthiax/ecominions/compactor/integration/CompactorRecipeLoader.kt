package com.exanthiax.ecominions.compactor.integration

import com.exanthiax.ecominions.compactor.model.CompactorRecipe
import com.exanthiax.ecominions.compactor.model.CompactorRecipeDefinition
import com.exanthiax.ecominions.core.error.LoadContext
import com.exanthiax.ecominions.core.registry.ConfigLoader
import com.exanthiax.ecominions.upgrades.integration.ConfiguredPriceCost
import com.exanthiax.ecominions.upgrades.model.TierCost
import com.exanthiax.ecominions.upgrades.model.Upgrade
import com.exanthiax.ecominions.upgrades.model.UpgradeTier
import wiki.ecohub.config.Config
import wiki.ecohub.core.price.ConfiguredPrice
import wiki.ecohub.core.price.PriceFree
import wiki.ecohub.rules.condition.ConditionList
import wiki.ecohub.rules.condition.Conditions

/** Parses one file in `compactor-recipes/` into a compaction rule and the [Upgrade] that unlocks it. */
class CompactorRecipeLoader : ConfigLoader<CompactorRecipeDefinition> {

    override fun load(id: String, config: Config, context: LoadContext): CompactorRecipeDefinition? {
        val violations = context.violationContext
        val conditions = Conditions.compile(config.getSubsections("conditions"), violations.with("conditions"))
        val recipe = readRecipe(id, config, context, conditions)
        val costs = if (recipe != null) readCosts(config, context) else emptyList()
        if (recipe == null || costs.isEmpty()) {
            if (recipe != null) {
                context.violation(
                    param = "cost-options",
                    message = "no valid prices - this recipe could never be bought"
                )
            }
            return null
        }

        val buyConditions = Conditions.compile(
            config.getSubsections("buy-conditions"),
            violations.with("buy-conditions")
        )

        val upgrade = Upgrade(
            id = "compactor_$id",
            name = config.getFormattedString("name"),
            iconLookup = config.getStringOrNull("display.icon") ?: DEFAULT_ICON,
            tiers = mapOf(
                1 to UpgradeTier(
                    level = 1,
                    value = 1.0,
                    statDelta = "Enabled",
                    costs = costs,
                    holder = null,
                    buyConditions = buyConditions
                )
            ),
            isToggleable = config.getBoolOrNull("toggleable") != false
        )

        return CompactorRecipeDefinition(recipe, upgrade)
    }

    /** Exposed for testing: [conditions] pre-compiled so a test can pass an empty [ConditionList]. */
    fun readRecipe(id: String, config: Config, context: LoadContext, conditions: ConditionList): CompactorRecipe? {
        val input = config.getStringOrNull("input")
        val output = config.getStringOrNull("output")
        val inputAmount = config.getInt("input-amount")
        val outputAmount = config.getInt("output-amount")
        val problem = when {
            input.isNullOrBlank() -> "input" to "no input item configured"
            output.isNullOrBlank() -> "output" to "no output item configured"
            inputAmount < 1 -> "input-amount" to "must be at least 1, was $inputAmount"
            outputAmount < 1 -> "output-amount" to "must be at least 1, was $outputAmount"
            output.equals(input, ignoreCase = true) || outputAmount >= inputAmount ->
                "output" to "output must differ from input and input-amount must be more than output-amount, " +
                    "or the recipe loops"
            else -> null
        }
        if (problem != null || input == null || output == null) {
            problem?.let { (param, message) -> context.violation(param = param, message = message) }
            return null
        }

        return CompactorRecipe(
            id = id,
            inputLookup = input,
            inputAmount = inputAmount,
            outputLookup = output,
            outputAmount = outputAmount,
            conditions = conditions,
            higherLevelOf = config.getStringOrNull("higher-level-of")?.takeIf { it.isNotBlank() }
        )
    }

    private fun readCosts(config: Config, context: LoadContext): List<TierCost> =
        config.getSubsections("cost-options").mapNotNull { costConfig ->
            if (!costConfig.has("display")) {
                context.violation(param = "cost-options", message = "every cost option needs a display")
                return@mapNotNull null
            }
            val price = ConfiguredPrice.create(costConfig)
            if (price == null || price.price is PriceFree) {
                context.violation(
                    param = "cost-options",
                    message = "could not read a price from '${costConfig.getStringOrNull("type").orEmpty()}' - " +
                        "expected a registered price type such as coins, a material, or a currency id"
                )
                return@mapNotNull null
            }
            ConfiguredPriceCost(price)
        }

    private companion object {
        const val DEFAULT_ICON = "furnace"
    }
}
