package wiki.ecohub.ecominions.upgrades.integration

import org.bukkit.entity.Player
import wiki.ecohub.core.price.ConfiguredPrice
import wiki.ecohub.ecominions.upgrades.model.TierCost

/** Adapts eco's price system to the slice's [TierCost] port. */
class ConfiguredPriceCost(
    private val price: ConfiguredPrice
) : TierCost {
    override fun canAfford(player: Player): Boolean = price.canAfford(player)

    override fun pay(player: Player) {
        price.pay(player)
    }

    override fun display(player: Player): String = price.getDisplay(player)
}
