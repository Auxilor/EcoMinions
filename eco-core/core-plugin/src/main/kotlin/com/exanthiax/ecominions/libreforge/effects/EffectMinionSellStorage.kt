package com.exanthiax.ecominions.libreforge.effects

import com.exanthiax.ecominions.libreforge.ownerPlayer
import com.exanthiax.ecominions.libreforge.toDispatcher
import com.exanthiax.ecominions.libreforge.triggers.TriggerMinionSell
import com.exanthiax.ecominions.minions.service.Minion
import com.exanthiax.ecominions.minions.service.SellService
import wiki.ecohub.config.Config
import wiki.ecohub.core.registry.NoCompileData
import wiki.ecohub.rules.effect.Effect
import wiki.ecohub.rules.holder.get
import wiki.ecohub.rules.trigger.TriggerData
import wiki.ecohub.rules.trigger.TriggerParameter

/**
 * Sells everything in a minion's storage.
 *
 * Bespoke rather than stock because a minion's storage is a private inventory
 * that no stock effect can reach - stock inventory effects all target a player.
 */
class EffectMinionSellStorage(
    private val selling: SellService
) : Effect<NoCompileData>("minion_sell_storage") {
    override val description = "Sells the entire contents of a minion's storage."
    override val categories = setOf("minion", "economy")
    override val additionalInfo = listOf(
        "Only works on minions: in a minion type's effects, an upgrade's effects, or level-up-effects. Anywhere else " +
            "it does nothing.",
        "Only sells items with a price, from the minion's sell-prices or EcoShop. Fires minion_sell when it earns " +
            "anything."
    )

    override val parameters = setOf(TriggerParameter.LOCATION)

    override fun onTrigger(config: Config, data: TriggerData, compileData: NoCompileData): Boolean {
        val minion = data.dispatcher.get<Minion>()

        val earned = minion?.let { selling.sellStorage(it) } ?: 0.0
        if (minion == null || earned <= 0.0) {
            return false
        }

        TriggerMinionSell.dispatch(
            minion.toDispatcher(),
            TriggerData(
                dispatcher = minion.toDispatcher(),
                player = minion.ownerPlayer(),
                location = minion.location,
                value = earned
            )
        )

        return true
    }
}
