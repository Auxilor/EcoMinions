package wiki.ecohub.ecominions.minions.service

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.ecominions.api.event.MinionSellEvent
import wiki.ecohub.ecominions.core.event.EventDispatcher
import wiki.ecohub.ecominions.minions.integration.shop.ShopIntegrationService
import wiki.ecohub.provider.economy.ExternalEconomyService
import java.math.BigDecimal
import java.util.UUID

/**
 * Sells a minion's storage to its owner.
 *
 * Only ever runs for an active minion, so the owner is online and EcoShop's
 * player-scoped pricing, limits and multipliers all apply normally.
 */
class SellService(
    private val pricing: SellPricingService,
    private val shop: ShopIntegrationService,
    private val events: EventDispatcher,
    /** Whether [ItemStack] feeds one of the minion's active compactor recipes, so it is left to compact. */
    private val isCompactorInput: (Minion, ItemStack) -> Boolean
) {
    /**
     * Empties every sellable stack and pays the owner.
     *
     * Quotes every stack before selling any, so the sell event sees the whole
     * sale and cancelling it leaves storage untouched. A stack an active
     * compactor recipe takes is kept back, or selling would drain it before a
     * full batch could build up.
     *
     * @return How much was paid: the server economy payout plus what EcoShop
     *         paid in its own currencies.
     */
    fun sellStorage(minion: Minion): Double {
        val owner = minion.state.owner
        val player = owner?.let { Bukkit.getPlayer(it) }
        val sales = if (player != null) salesOf(minion) else emptyList()
        return if (owner == null || player == null || sales.isEmpty()) 0.0 else sell(minion, owner, player, sales)
    }

    private fun salesOf(minion: Minion): List<Pair<Int, SellPricingService.Quote>> {
        val type = minion.state.definition
        return (0 until minion.storage.size).mapNotNull { slot ->
            val item = minion.storage.getItem(slot)?.takeUnless { isCompactorInput(minion, it) }
            item?.let { pricing.quote(type, it, it.amount) }?.let { quote -> slot to quote }
        }
    }

    private fun sell(
        minion: Minion,
        owner: UUID,
        player: Player,
        sales: List<Pair<Int, SellPricingService.Quote>>
    ): Double {
        val event = MinionSellEvent(
            minion,
            sales.sumOf { (_, quote) -> (quote as? SellPricingService.Quote.Configured)?.totalValue ?: 0.0 },
            sales.mapNotNull { (slot, _) -> minion.storage.getItem(slot)?.clone() },
            sales.sumOf { (slot, quote) ->
                val item = minion.storage.getItem(slot)
                if (quote is SellPricingService.Quote.Shop && item != null) {
                    shop.valueOf(player, item, quote.units, quote.multiplier) ?: 0.0
                } else {
                    0.0
                }
            }
        )
        if (!events.dispatch(event)) {
            return 0.0
        }

        var shopPaid = 0.0
        for ((slot, quote) in sales) {
            when (quote) {
                is SellPricingService.Quote.Configured -> {
                    minion.storage.setItem(slot, null)
                }

                is SellPricingService.Quote.Shop -> {
                    val paid = minion.storage.getItem(slot)
                        ?.let { shop.sell(player, it, quote.units, quote.multiplier) }
                    if (paid != null) {
                        shopPaid += paid
                        minion.storage.setItem(slot, null)
                    }
                }
            }
        }

        if (event.total > 0.0) {
            ExternalEconomyService.giveMoney(Bukkit.getOfflinePlayer(owner), BigDecimal.valueOf(event.total))
        }
        return event.total + shopPaid
    }
}
