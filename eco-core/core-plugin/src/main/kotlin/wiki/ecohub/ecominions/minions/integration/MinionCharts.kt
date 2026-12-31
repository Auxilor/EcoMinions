package wiki.ecohub.ecominions.minions.integration

import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.minions.model.ExperienceMode
import wiki.ecohub.ecominions.minions.model.MinionSettings
import wiki.ecohub.ecominions.minions.model.OverLimitMode
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.provider.metrics.EcoMetricsChart

/**
 * The bStats charts about loaded minions and how the server has set them up.
 *
 * bStats may read these off the main thread, so they only use values already held in memory and
 * never touch the world. Upgrades a server made itself are counted as "Custom", as their names
 * are not ours to publish.
 */
class MinionCharts(
    private val minions: () -> Collection<Minion>,
    private val settings: SettingsHolder<MinionSettings>,
    private val islandProviders: () -> List<String>
) {
    fun all(): List<EcoMetricsChart> = listOf(
        EcoMetricsChart.SingleLine("loaded_minions") { minions().size },
        EcoMetricsChart.AdvancedPie("minion_types") { countBy { titleOf(it.state.definition.type.name) } },
        EcoMetricsChart.AdvancedPie("minion_activity") { countBy { activityOf(it.animation) } },
        EcoMetricsChart.AdvancedPie("minion_levels") { countBy { levelRangeOf(it.level) } },
        EcoMetricsChart.AdvancedPie("minion_fuel") { countBy { if (it.isBurningFuel) "Fuelled" else "Not fuelled" } },
        EcoMetricsChart.AdvancedPie("installed_upgrades") { installedUpgrades() },
        EcoMetricsChart.AdvancedPie("island_plugins") {
            islandProviders().ifEmpty { listOf("None") }.associateWith { 1 }
        },
        toggle("offline_progress") { it.offlineEnabled },
        toggle("placement_limits") { it.limitsEnabled },
        toggle("ecoshop_pricing") { it.sellPricing.autoFromEcoShop },
        EcoMetricsChart.SimplePie("over_limit_mode") {
            when (settings.value.overLimit) {
                OverLimitMode.PREVENT -> "Prevent placing"
                OverLimitMode.INACTIVE -> "Place inactive"
            }
        },
        EcoMetricsChart.SimplePie("experience_mode") {
            when (settings.value.experienceMode) {
                ExperienceMode.STORE -> "Stored"
                ExperienceMode.ORB -> "Orbs"
            }
        }
    )

    private fun toggle(id: String, isEnabled: (MinionSettings) -> Boolean) =
        EcoMetricsChart.SimplePie(id) { if (isEnabled(settings.value)) "enabled" else "disabled" }

    private fun countBy(label: (Minion) -> String): Map<String, Int> = minions().groupingBy(label).eachCount()

    private fun installedUpgrades(): Map<String, Int> = minions()
        .flatMap { minion -> minion.state.upgrades.filterValues { it > 0 }.keys }
        .groupingBy { if (it in DEFAULT_UPGRADES) titleOf(it) else "Custom" }
        .eachCount()

    private fun activityOf(state: Minion.AnimationState): String = when (state) {
        Minion.AnimationState.MINING -> "Working"
        Minion.AnimationState.IDLE -> "Waiting"
        Minion.AnimationState.FULL -> "Storage full"
        Minion.AnimationState.BLOCKED -> "Blocked"
        Minion.AnimationState.OFFLINE -> "Offline"
    }

    private fun levelRangeOf(level: Int): String =
        LEVEL_RANGES.firstOrNull { level in it }?.let { "${it.first}-${it.last}" } ?: "${LEVEL_RANGES.last().last + 1}+"

    private fun titleOf(id: String): String =
        id.lowercase().replace(oldChar = '_', newChar = ' ').replaceFirstChar(Char::uppercase)

    private companion object {
        val LEVEL_RANGES = listOf(1..5, 6..10, 11..25, 26..50, 51..100)
        val DEFAULT_UPGRADES = setOf(
            "auto_sell", "auto_smelt", "capacity", "efficiency", "experience", "fortune", "height", "radius", "speed"
        )
    }
}
