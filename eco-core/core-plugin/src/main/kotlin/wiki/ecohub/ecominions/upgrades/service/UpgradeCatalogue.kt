package wiki.ecohub.ecominions.upgrades.service

import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.service.MinionService
import wiki.ecohub.ecominions.upgrades.model.Upgrade

/**
 * Every upgrade a minion can own: the registry's, plus the compactor recipe
 * upgrades that belong to minion types rather than the registry.
 */
class UpgradeCatalogue(
    private val upgrades: UpgradeService,
    private val minions: MinionService
) {
    fun all(): List<Upgrade> = upgrades.all() + compactorUpgrades()

    fun getById(id: String): Upgrade? = upgrades.getById(id) ?: compactorUpgrades().firstOrNull { it.id == id }

    /** @return The upgrade [id] names for [minion], searching its own compactor recipes. */
    fun find(minion: Minion, id: String): Upgrade? =
        upgrades.getById(id) ?: compactorUpgradesOf(minion).firstOrNull { it.id == id }

    fun compactorUpgradesOf(minion: Minion): List<Upgrade> =
        minion.state.definition.compactorRecipes.map { it.upgrade }

    private fun compactorUpgrades(): List<Upgrade> =
        minions.types.all().flatMap { type -> type.compactorRecipes.map { it.upgrade } }.distinctBy { it.id }
}
