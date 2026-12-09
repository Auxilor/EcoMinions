package com.exanthiax.ecominions.libreforge

import com.exanthiax.ecominions.minions.service.Minion
import com.exanthiax.ecominions.upgrades.model.Upgrade
import wiki.ecohub.core.stdlib.NamedValue
import wiki.ecohub.rules.holder.get
import wiki.ecohub.rules.holder.registerPlaceholderProvider

/**
 * Binds `%tier_value%` and `%tier%` inside an upgrade holder's effect arguments.
 *
 * Resolved from the minion rather than baked into the compiled config, so one
 * authored `effects:` block serves every rung of the ladder.
 */
class UpgradePlaceholderProvider(
    private val upgrades: () -> Collection<Upgrade>
) {
    fun register() {
        registerPlaceholderProvider { holder, dispatcher ->
            val minion = dispatcher.get<Minion>()
            val key = holder.holder.id.key
            val upgrade = minion?.let { found ->
                upgrades().firstOrNull { key == "upgrade_${it.id}_${found.state.upgradeLevel(it.id)}" }
            }
            if (minion == null || upgrade == null) {
                emptyList()
            } else {
                val tier = minion.state.upgradeLevel(upgrade.id)
                val value = upgrade.tier(tier)?.value ?: 0.0
                listOf(
                    NamedValue("tier_value", if (value % 1.0 == 0.0) value.toInt() else value),
                    NamedValue("tier", tier)
                )
            }
        }
    }
}
