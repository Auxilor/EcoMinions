package wiki.ecohub.ecominions.minions.integration

import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import wiki.ecohub.config.Config
import wiki.ecohub.ecominions.minions.model.ParticleSettings

class ParticleSettingsLoaderTest {
    private val layer = ParticleSettings.Layer(particle = mockk(), intervalTicks = 20, count = 1, offset = 0.0)
    private val defaults = ParticleSettings(
        full = layer,
        fullPlayerRadius = 16,
        idle = null,
        idlePlayerRadius = 16,
        blocked = layer.copy(count = 2),
        blockedPlayerRadius = 16
    )
    private val loader = ParticleSettingsLoader { defaults }

    @Test
    fun `disabled layers emit nothing`() {
        val disabled = mockk<Config>(relaxed = true) {
            every { has("enabled") } returns true
            every { getBool("enabled") } returns false
        }
        val settings = loader.load(section(disabled), mockk(relaxed = true))

        assertNull(settings.full)
        assertNull(settings.idle)
        assertNull(settings.blocked)
    }

    @Test
    fun `absent layers use defaults`() {
        val absent = mockk<Config>(relaxed = true) { every { has("enabled") } returns false }
        val settings = loader.load(section(absent), mockk(relaxed = true))

        assertEquals(defaults.full, settings.full)
        assertNull(settings.idle)
        assertEquals(defaults.blocked, settings.blocked)
    }

    private fun section(layer: Config): Config = mockk(relaxed = true) {
        every { getSubsection(any()) } returns layer
        every { getIntOrNull(any()) } returns null
    }
}
