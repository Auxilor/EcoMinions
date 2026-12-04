package com.exanthiax.ecominions.upgrades.service

import com.exanthiax.ecominions.api.upgrade.PurchaseResult
import com.exanthiax.ecominions.api.upgrade.UpgradesManager
import com.exanthiax.ecominions.minions.service.Minion
import com.exanthiax.ecominions.minions.service.MinionResolver
import com.exanthiax.ecominions.minions.service.MinionUpgradeService
import com.exanthiax.ecominions.upgrades.model.Upgrade
import org.bukkit.entity.Player
import com.exanthiax.ecominions.api.minion.Minion as ApiMinion
import com.exanthiax.ecominions.api.upgrade.Upgrade as ApiUpgrade

/** The public upgrades API, over the upgrade registry and the purchase flow. */
class UpgradesApiService(
    private val upgrades: UpgradeService,
    private val catalogue: UpgradeCatalogue,
    private val purchases: MinionUpgradeService,
    private val resolver: MinionResolver
) : UpgradesManager {

    override fun all(): Collection<ApiUpgrade> = catalogue.all()

    override fun getById(id: String): ApiUpgrade? = catalogue.getById(id)

    override fun allowedFor(minion: ApiMinion): List<ApiUpgrade> =
        upgrades.allowedFor(minion) + catalogue.compactorUpgradesOf(resolver.minion(minion))

    override fun tierOf(minion: ApiMinion, upgrade: ApiUpgrade): Int = upgrades.tierOf(minion, upgrade)

    override fun effectValue(upgrade: ApiUpgrade, tier: Int): Double? = upgrades.effectValue(upgrade, tier)

    override fun setTier(minion: ApiMinion, upgrade: ApiUpgrade, tier: Int): Boolean {
        val resolved = resolver.minion(minion)
        return purchases.setTier(resolved, resolve(resolved, upgrade), tier)
    }

    override fun purchase(player: Player, minion: ApiMinion, upgrade: ApiUpgrade, tier: Int): PurchaseResult {
        val resolved = resolver.minion(minion)
        val internal = resolve(resolved, upgrade)
        if (tier != upgrades.tierOf(resolved, internal) + 1) {
            return PurchaseResult.INVALID_TIER
        }
        val next = internal.tier(tier) ?: return PurchaseResult.INVALID_TIER
        if (next.costs.isEmpty()) {
            return PurchaseResult.NOT_ALLOWED
        }

        val cost = next.costs.firstOrNull { it.canAfford(player) } ?: next.costs.first()
        return when (purchases.purchase(player, resolved, internal, next, cost)) {
            MinionUpgradeService.Result.PURCHASED -> PurchaseResult.PURCHASED
            MinionUpgradeService.Result.CANNOT_AFFORD -> PurchaseResult.CANNOT_AFFORD
            MinionUpgradeService.Result.NOT_ALLOWED -> PurchaseResult.NOT_ALLOWED
            MinionUpgradeService.Result.CONDITIONS_NOT_MET -> PurchaseResult.CONDITIONS_NOT_MET
            MinionUpgradeService.Result.CANCELLED -> PurchaseResult.CANCELLED
        }
    }

    override fun resetUpgrades(minion: ApiMinion) {
        val resolved = resolver.minion(minion)
        resolved.state.upgrades
            .filterValues { it > 0 }
            .keys
            .mapNotNull { catalogue.find(resolved, it) }
            .forEach { purchases.setTier(resolved, it, 0) }
    }

    override fun setEnabled(minion: ApiMinion, upgrade: ApiUpgrade, enabled: Boolean): Boolean {
        val resolved = resolver.changing(minion)
        return purchases.setEnabled(null, resolved, resolve(resolved, upgrade), enabled)
    }

    private fun resolve(minion: Minion, upgrade: ApiUpgrade): Upgrade =
        catalogue.find(minion, upgrade.id)
            ?: throw IllegalArgumentException("Unknown upgrade: ${upgrade.id}")
}
