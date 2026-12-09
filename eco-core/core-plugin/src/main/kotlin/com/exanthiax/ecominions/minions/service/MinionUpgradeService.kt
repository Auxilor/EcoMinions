package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.api.event.MinionUpgradeEvent
import com.exanthiax.ecominions.api.event.MinionUpgradeToggleEvent
import com.exanthiax.ecominions.core.event.EventDispatcher
import com.exanthiax.ecominions.libreforge.MinionTriggerDispatch
import com.exanthiax.ecominions.libreforge.toDispatcher
import com.exanthiax.ecominions.upgrades.model.TierCost
import com.exanthiax.ecominions.upgrades.model.Upgrade
import com.exanthiax.ecominions.upgrades.model.UpgradeTier
import org.bukkit.entity.Player
import wiki.ecohub.rules.holder.EmptyProvidedHolder

/**
 * Buying an upgrade for a minion.
 *
 * Lives in the minions slice because it mutates minion state; the upgrades slice
 * only supplies the definitions and the cost.
 */
class MinionUpgradeService(
    private val minions: MinionService,
    private val triggers: MinionTriggerDispatch,
    private val events: EventDispatcher
) {
    enum class Result { PURCHASED, CANNOT_AFFORD, NOT_ALLOWED, CONDITIONS_NOT_MET, CANCELLED }

    fun purchase(
        player: Player,
        minion: Minion,
        upgrade: Upgrade,
        tier: UpgradeTier,
        cost: TierCost
    ): Result {
        val event = MinionUpgradeEvent(minion, player, upgrade, tier.level)
        val result = when {
            upgrade.id !in minion.state.definition.allowedUpgradeIds -> Result.NOT_ALLOWED
            tier.buyConditions.isNotEmpty() &&
                !tier.buyConditions.areMet(minion.toDispatcher(), EmptyProvidedHolder) -> Result.CONDITIONS_NOT_MET
            !cost.canAfford(player) -> Result.CANNOT_AFFORD
            !events.dispatch(event) -> Result.CANCELLED
            else -> Result.PURCHASED
        }

        if (result == Result.PURCHASED) {
            cost.pay(player)
            applyTier(minion, upgrade, event.tier)
            triggers.upgraded(minion, upgrade.id, minion.state.upgradeLevel(upgrade.id))
        }
        return result
    }

    /**
     * Sets [minion]'s tier of [upgrade] without charging anything.
     *
     * @return Whether the tier changed. False if [tier] is out of range or the
     *         event was cancelled.
     */
    fun setTier(minion: Minion, upgrade: Upgrade, tier: Int): Boolean {
        val event = MinionUpgradeEvent(minion, null, upgrade, tier)
        val applied = tier in 0..upgrade.maxTier && events.dispatch(event)
        if (applied) {
            applyTier(minion, upgrade, event.tier)
        }
        return applied
    }

    /**
     * Switches an owned [upgrade] on or off for [minion]. Its tier stays as it is.
     *
     * @return Whether it changed. False if the upgrade is not owned or cannot be switched off.
     */
    fun toggle(player: Player?, minion: Minion, upgrade: Upgrade): Boolean =
        setEnabled(player, minion, upgrade, minion.state.isUpgradeDisabled(upgrade.id))

    /**
     * Switches an owned [upgrade] on or off for [minion]. Fires `MinionUpgradeToggleEvent`.
     *
     * @return Whether it changed. False if the upgrade is not owned, cannot be
     *         switched off, is already [enabled], or the event was cancelled.
     */
    fun setEnabled(player: Player?, minion: Minion, upgrade: Upgrade, enabled: Boolean): Boolean {
        val owned = upgrade.isToggleable && minion.state.upgradeLevel(upgrade.id) > 0
        val unchanged = minion.state.isUpgradeDisabled(upgrade.id) != enabled
        if (!owned || unchanged || !events.dispatch(MinionUpgradeToggleEvent(minion, player, upgrade, enabled))) {
            return false
        }
        minions.updateState(minion, minion.state.withUpgradeDisabled(upgrade.id, !enabled))
        minions.onLevelChanged(minion)
        return true
    }

    private fun applyTier(minion: Minion, upgrade: Upgrade, tier: Int) {
        minions.updateState(
            minion,
            minion.state.withUpgrade(upgrade.id, tier.coerceIn(minimumValue = 0, maximumValue = upgrade.maxTier))
        )
        minions.onLevelChanged(minion)
    }
}
