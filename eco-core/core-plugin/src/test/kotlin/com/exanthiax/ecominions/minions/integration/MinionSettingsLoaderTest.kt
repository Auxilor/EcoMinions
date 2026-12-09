package com.exanthiax.ecominions.minions.integration

import com.exanthiax.ecominions.api.minion.MinionType
import com.exanthiax.ecominions.minions.model.DEFAULT_HOLOGRAM_BACKGROUND
import com.exanthiax.ecominions.minions.model.OverLimitMode
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.config.Config

class MinionSettingsLoaderTest {
    @Test
    @DisplayName("missing island keys fall back to the defaults")
    fun missingIslandKeysFallBack() {
        val config = mockk<Config>(relaxed = true) {
            every { getString("minion.regen-marker-fallback-block") } returns "air"
            every { getBoolOrNull(any()) } returns null
            every { getIntOrNull(any()) } returns null
        }

        val settings = MinionSettingsLoader(config).load()

        assertTrue(settings.islandPrivileges)
        assertFalse(settings.activeWhileMemberOnline)
        assertFalse(settings.islandLimitsEnabled)
        assertEquals(10, settings.defaultIslandLimit)
        assertTrue(settings.islandPermissionOverrides)
    }

    private fun config(
        overLimit: String? = null,
        types: Map<String,
        Int> = emptyMap()
    ) = mockk<Config>(relaxed = true) {
        every { getString("minion.regen-marker-fallback-block") } returns "air"
        every { getBoolOrNull(any()) } returns null
        every { getIntOrNull(any()) } returns null
        every { getStringOrNull("limits.over-limit") } returns overLimit
        every { getBoolOrNull("limits.per-type.enabled") } returns types.isNotEmpty()
        every { getSubsectionOrNull("limits.per-type.types") } returns mockk<Config> {
            every { getKeys(false) } returns types.keys.toList()
            types.forEach { (key, value) -> every { getInt(key) } returns value }
        }
    }

    @Test
    @DisplayName("over-limit defaults to prevent and type limits to off")
    fun overLimitDefaultsPreventType() {
        val settings = MinionSettingsLoader(config()).load()

        assertEquals(OverLimitMode.PREVENT, settings.overLimit)
        assertFalse(settings.typeLimitsEnabled)
        assertTrue(settings.typeLimitOverrides)
        assertEquals(emptyMap<MinionType, Int>(), settings.typeLimits)
    }

    @Test
    @DisplayName("over-limit reads inactive in any case")
    fun overLimitReadsInactiveAnyCase() {
        assertEquals(OverLimitMode.INACTIVE, MinionSettingsLoader(config(" Inactive ")).load().overLimit)
    }

    @Test
    @DisplayName("unknown over-limit falls back to prevent with a warning")
    fun unknownOverLimitFallsBack() {
        val warnings = mutableListOf<String>()

        val settings = MinionSettingsLoader(config("sometimes"), warnings::add).load()

        assertEquals(OverLimitMode.PREVENT, settings.overLimit)
        assertEquals(1, warnings.size)
    }

    @Test
    @DisplayName("type limits read per type and skip unknown types")
    fun typeLimitsReadPerTypeSkip() {
        val settings = MinionSettingsLoader(config(types = mapOf("miner" to 10, "farmer" to 4, "nonsense" to 2))).load()

        assertTrue(settings.typeLimitsEnabled)
        assertEquals(mapOf(MinionType.MINER to 10, MinionType.FARMER to 4), settings.typeLimits)
    }

    @Test
    fun `rename length defaults to 32`() {
        assertEquals(32, MinionSettingsLoader(config()).load().renameMaxLength)
    }

    @Test
    fun `rename length reads config`() {
        val config = config()
        every { config.getIntOrNull("rename.max-length") } returns 16

        assertEquals(16, MinionSettingsLoader(config).load().renameMaxLength)
    }

    private fun background(value: String?, warnings: MutableList<String> = mutableListOf()): Int {
        val config = config()
        every { config.getStringOrNull("minion.hologram-background") } returns value
        return MinionSettingsLoader(config, warnings::add).load().hologramBackground
    }

    @Test
    fun `background missing is default`() {
        val warnings = mutableListOf<String>()

        assertEquals(DEFAULT_HOLOGRAM_BACKGROUND, background(null, warnings))
        assertEquals(emptyList<String>(), warnings)
    }

    @Test
    fun `background reads keywords`() {
        assertEquals(DEFAULT_HOLOGRAM_BACKGROUND, background(" Default "))
        assertEquals(0, background("TRANSPARENT"))
    }

    @Test
    fun `background reads argb hex`() {
        assertEquals(0x80FF0000.toInt(), background("80ff0000"))
        assertEquals(0, background("00000000"))
    }

    @Test
    fun `bad background warns`() {
        listOf("0", "FF0000", "80FF00001", "+0000000", "red").forEach { value ->
            val warnings = mutableListOf<String>()

            assertEquals(DEFAULT_HOLOGRAM_BACKGROUND, background(value, warnings))
            assertEquals(1, warnings.size)
        }
    }
}
