package wiki.ecohub.ecominions.minions.integration

import io.mockk.every
import io.mockk.mockk
import org.bukkit.entity.ArmorStand
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.minions.MinionDefinitionFixture
import wiki.ecohub.ecominions.minions.model.ExperienceMode
import wiki.ecohub.ecominions.minions.model.MinionSettings
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.ecominions.minions.model.MinionStats
import wiki.ecohub.ecominions.minions.model.MinionStorage
import wiki.ecohub.ecominions.minions.model.OverLimitMode
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.provider.metrics.EcoMetricsChart

class MinionChartsTest {
    private val settings = mockk<MinionSettings> {
        every { offlineEnabled } returns true
        every { limitsEnabled } returns false
        every { sellPricing.autoFromEcoShop } returns true
        every { overLimit } returns OverLimitMode.INACTIVE
        every { experienceMode } returns ExperienceMode.ORB
    }

    private fun minion(
        type: MinionType = MinionType.MINER,
        level: Int = 1,
        upgrades: Map<String, Int> = emptyMap()
    ): Minion {
        val definition = MinionDefinitionFixture(type = type).build()
        val stats = MinionStats(definition.baseStats, level = 1)
        return Minion(
            state = MinionState(definition, storedLevel = level, upgrades = upgrades),
            entity = mockk<ArmorStand>(relaxed = true),
            storage = MinionStorage(stats.storageSize) { a, b -> a.type == b.type },
            stats = stats
        )
    }

    private fun charts(vararg minions: Minion, islands: List<String> = emptyList()) =
        MinionCharts({ minions.toList() }, SettingsHolder(settings)) { islands }.all().associateBy { it.id }

    private fun Map<String, EcoMetricsChart>.counts(id: String) =
        (getValue(id) as EcoMetricsChart.AdvancedPie).supplier()

    private fun Map<String, EcoMetricsChart>.label(id: String) =
        (getValue(id) as EcoMetricsChart.SimplePie).supplier()

    @Test
    fun countsMinionsByType() {
        val charts = charts(minion(), minion(), minion(MinionType.FISHING))

        assertEquals(3, (charts.getValue("loaded_minions") as EcoMetricsChart.SingleLine).supplier())
        assertEquals(mapOf("Miner" to 2, "Fishing" to 1), charts.counts("minion_types"))
    }

    @Test
    fun groupsLevelsIntoRanges() {
        val levels = listOf(1, 5, 6, 100, 101).map { minion(level = it) }.toTypedArray()

        assertEquals(
            mapOf("1-5" to 2, "6-10" to 1, "51-100" to 1, "101+" to 1),
            charts(*levels).counts("minion_levels")
        )
    }

    @Test
    fun hidesCustomUpgradeNames() {
        val upgraded = minion(upgrades = mapOf("auto_sell" to 2, "secret_perk" to 1, "speed" to 0))

        assertEquals(mapOf("Auto sell" to 1, "Custom" to 1), charts(upgraded).counts("installed_upgrades"))
    }

    @Test
    fun splitsFuelAndActivity() {
        val fuelled = minion().apply {
            burningFuelId = "coal"
            burningFuelEndsAt = Long.MAX_VALUE
            animation = Minion.AnimationState.MINING
        }
        val charts = charts(fuelled, minion())

        assertEquals(mapOf("Fuelled" to 1, "Not fuelled" to 1), charts.counts("minion_fuel"))
        assertEquals(mapOf("Working" to 1, "Waiting" to 1), charts.counts("minion_activity"))
    }

    @Test
    fun namesIslandPlugins() {
        assertEquals(mapOf("None" to 1), charts().counts("island_plugins"))
        assertEquals(mapOf("Lands" to 1), charts(islands = listOf("Lands")).counts("island_plugins"))
    }

    @Test
    fun reportsSettings() {
        val charts = charts()

        assertEquals("enabled", charts.label("offline_progress"))
        assertEquals("disabled", charts.label("placement_limits"))
        assertEquals("enabled", charts.label("ecoshop_pricing"))
        assertEquals("Place inactive", charts.label("over_limit_mode"))
        assertEquals("Orbs", charts.label("experience_mode"))
    }

    @Test
    fun emptyServerSendsNoCounts() {
        assertTrue(charts().counts("minion_types").orEmpty().isEmpty())
    }
}
