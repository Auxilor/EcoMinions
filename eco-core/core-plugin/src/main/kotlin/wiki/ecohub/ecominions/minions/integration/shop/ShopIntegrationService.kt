package wiki.ecohub.ecominions.minions.integration.shop

import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.minions.model.MinionSettings
import wiki.ecohub.ecoshop.api.EcoShopApi
import wiki.ecohub.ecoshop.api.sell.SaleRequest
import wiki.ecohub.ecoshop.api.sell.SaleStacks
import wiki.ecohub.ecoshop.api.sell.SellSource
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

/**
 * The only place EcoShop is called from.
 *
 * EcoShop's API moves often, so keeping every reference in one file means a
 * breaking change upstream costs one file rather than a sweep. Every method is
 * safe to call when EcoShop is absent.
 */
class ShopIntegrationService(
    private val settings: SettingsHolder<MinionSettings>
) {
    @Volatile
    private var pluginAvailable = false

    fun init() {
        pluginAvailable = Bukkit.getPluginManager().isPluginEnabled("EcoShop")
    }

    fun isEnabled(): Boolean = pluginAvailable && settings.value.sellPricing.autoFromEcoShop

    /**
     * @return 1 if [item] is sellable through EcoShop, else null.
     *
     * Takes the stack rather than its material, so a custom item is offered to
     * EcoShop as itself instead of as the vanilla block it happens to look like.
     *
     * Sell prices are per item, so one unit is one item; the count only matters
     * at payment time.
     */
    fun unitsFor(item: ItemStack): Int? =
        if (isEnabled() && EcoShopApi.get().items.getItem(item.withAmount(1))?.isSellable == true) 1 else null

    /**
     * What [units] of [item] would pay [player] at EcoShop's price, in the shop
     * item's own currency, or null if EcoShop would not buy it.
     *
     * A price read only: permissions, conditions and sell limits are not checked.
     */
    fun valueOf(player: Player, item: ItemStack, units: Int, multiplier: Double): Double? =
        if (isEnabled() && units > 0) {
            quote(player, item, units, multiplier, priceOnly = true).lines.singleOrNull()?.value
        } else {
            null
        }

    /**
     * Pays [player] for [units] of [item] at EcoShop's price.
     *
     * Sells a copy of the stack rather than the player's inventory, which is
     * irrelevant to a minion's storage. Permissions, conditions, limits, events
     * and effects apply as they do in the shop.
     *
     * @return What was paid, in the shop item's own currency, or null if the sale did not go through.
     */
    fun sell(player: Player, item: ItemStack, units: Int, multiplier: Double): Double? {
        val quote = if (isEnabled() && units > 0) quote(player, item, units, multiplier, priceOnly = false) else null
        val line = quote?.lines?.singleOrNull()?.takeIf { it.units == units && !quote.hasUnsold }
            ?: return null

        return line.value.takeIf { EcoShopApi.get().selling.sell(quote).soldUnits == units }
    }

    private fun quote(player: Player, item: ItemStack, units: Int, multiplier: Double, priceOnly: Boolean) =
        EcoShopApi.get().selling.quote(
            SaleRequest(
                player = player,
                source = SellSource.ADAPTER,
                stacks = SaleStacks.Loose(listOf(item.withAmount(units))),
                multiplier = multiplier,
                priceOnly = priceOnly
            )
        )
}

private fun ItemStack.withAmount(amount: Int): ItemStack = clone().also { it.amount = amount }
