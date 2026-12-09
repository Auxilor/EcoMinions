package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.core.config.SettingsHolder
import com.exanthiax.ecominions.minions.model.MinionDefinition
import com.exanthiax.ecominions.minions.model.SellPricingSettings
import org.bukkit.inventory.ItemStack

/**
 * Decides what a minion's drop is worth, and which economy pays for it.
 *
 * The EcoShop lookup is injected as a function so this class carries no EcoShop
 * types: the boundary lives in ShopIntegrationService, and this stays testable
 * without either plugin present.
 */
class SellPricingService(
    private val settings: SettingsHolder<SellPricingSettings>,
    /** @return How many shop units [item] sells for, or null if EcoShop won't sell it. */
    private val shopUnitsFor: (ItemStack) -> Int?
) {
    /** What a stack is worth, and who settles it. */
    sealed interface Quote {
        /** A price from the minion's own config, paid through the server economy. */
        data class Configured(val totalValue: Double) : Quote

        /** A price from EcoShop, settled in whatever currency that shop item names. */
        data class Shop(val units: Int, val multiplier: Double) : Quote
    }

    /**
     * @param definition The minion type whose prices apply.
     * @param item The stack as it is, not its material: a custom drop only
     * answers to a test against the whole stack.
     * @param amount How many of [item] to price.
     */
    fun quote(definition: MinionDefinition, item: ItemStack, amount: Int): Quote? {
        val configured = if (amount > 0) definition.prices.priceOf(item) else null
        val current = settings.value
        return when {
            amount <= 0 -> null
            configured != null -> Quote.Configured(configured * amount)
            current.autoFromEcoShop && shopUnitsFor(item) != null ->
                Quote.Shop(units = amount, multiplier = current.multiplier)
            else -> null
        }
    }

    /** @return Whether [item] has a price from either source. */
    fun isSellable(definition: MinionDefinition, item: ItemStack): Boolean {
        if (definition.prices.priceOf(item) != null) {
            return true
        }
        return settings.value.autoFromEcoShop && shopUnitsFor(item) != null
    }
}
