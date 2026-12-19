package wiki.ecohub.ecominions.upgrades.integration

import wiki.ecohub.ecominions.core.placeholders.InternalPlaceholder
import wiki.ecohub.ecominions.core.placeholders.PlaceholderSource
import wiki.ecohub.ecominions.upgrades.model.Upgrade
import wiki.ecohub.ecominions.upgrades.model.UpgradeTier

/** The upgrades slice's internal placeholders. */
class UpgradePlaceholders : PlaceholderSource {

    override fun internalPlaceholders(): List<InternalPlaceholder> = listOf(
        InternalPlaceholder("upgrade_name") { it.get<Upgrade>(UPGRADE)?.name },
        InternalPlaceholder("max_tier") { it.get<Upgrade>(UPGRADE)?.run { maxTier.toString() } },
        InternalPlaceholder("delta") { it.get<UpgradeTier>(TIER)?.statDelta }
    )

    companion object {
        /** Context keys the upgrade placeholders resolve against. */
        const val UPGRADE = "upgrade"
        const val TIER = "tier_object"
    }
}
