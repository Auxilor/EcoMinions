package wiki.ecohub.ecominions.upgrades.service

import wiki.ecohub.ecominions.api.minion.Minion as ApiMinion
import wiki.ecohub.ecominions.api.upgrade.Upgrade as ApiUpgrade
import wiki.ecohub.ecominions.core.registry.ConfigDrivenRegistry
import wiki.ecohub.ecominions.upgrades.model.Upgrade
import wiki.ecohub.ecominions.upgrades.model.UpgradeTier

/**
 * Queries over configured upgrades.
 *
 * Read-only by design: applying a purchase changes minion state, so it belongs to
 * the minions slice.
 */
class UpgradeService(
    private val upgrades: ConfigDrivenRegistry<Upgrade>
) {

    fun all(): Collection<Upgrade> = upgrades.all()

    fun getById(id: String): Upgrade? = upgrades.find(id)

    fun allowedFor(minion: ApiMinion): List<Upgrade> =
        minion.type.allowedUpgradeIds.mapNotNull { getById(it) }

    fun tierOf(minion: ApiMinion, upgrade: ApiUpgrade): Int =
        minion.upgradeLevels[upgrade.id] ?: 0

    fun effectValue(upgrade: ApiUpgrade, tier: Int): Double? =
        getById(upgrade.id)?.tier(tier)?.value

    /** @return The tier [minion] could buy next, or null if it is maxed out. */
    fun nextTier(minion: ApiMinion, upgrade: Upgrade): UpgradeTier? =
        upgrade.nextTier(tierOf(minion, upgrade))
}
