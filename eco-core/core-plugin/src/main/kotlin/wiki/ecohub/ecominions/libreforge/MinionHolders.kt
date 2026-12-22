package wiki.ecohub.ecominions.libreforge

import wiki.ecohub.ecominions.core.world.WorldSettings
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.upgrades.model.Upgrade
import wiki.ecohub.rules.holder.ProvidedHolder
import wiki.ecohub.rules.holder.SimpleProvidedHolder
import wiki.ecohub.rules.holder.registerSpecificHolderProvider

/**
 * Everything that gives a minion effects: its type, and each purchased upgrade at
 * the tier actually owned.
 *
 * Tier holders are pre-compiled per rung, so buying tier 3 swaps holder `..._2`
 * out for `..._3` and libreforge's own diffing disables and enables the right
 * permanent effects. There is no bespoke bookkeeping here on purpose.
 */
class MinionHolders(
    private val upgradeById: (String) -> Upgrade?
) {
    fun holdersFor(minion: Minion): List<ProvidedHolder> {
        val state = minion.state
        val allowed = state.definition.allowedUpgradeIds.toSet()
        val upgradeHolders = state.upgrades.filterKeys { it in allowed }.mapNotNull { (upgradeId, tier) ->
            upgradeById(upgradeId)?.takeIf { it.isActiveIn(state) }?.holderFor(tier)
        }

        return (listOfNotNull(state.definition.holder) + upgradeHolders).map { SimpleProvidedHolder(it) }
    }

    fun register(worlds: WorldSettings) {
        registerSpecificHolderProvider<Minion> {
            if (worlds.isDisabled(it.entity.world)) emptyList() else holdersFor(it)
        }
    }
}
