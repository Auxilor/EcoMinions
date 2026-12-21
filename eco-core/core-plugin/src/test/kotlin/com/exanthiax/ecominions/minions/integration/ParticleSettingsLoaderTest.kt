package com.exanthiax.ecominions.minions.integration

import com.exanthiax.ecominions.minions.model.ParticleSettings
import com.willfp.eco.core.config.interfaces.Config
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ParticleSettingsLoaderTest {
    private val loader = ParticleSettingsLoader()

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

        assertEquals(ParticleSettings.DEFAULT.full, settings.full)
        assertNull(settings.idle)
        assertEquals(ParticleSettings.DEFAULT.blocked, settings.blocked)
    }

    private fun section(layer: Config): Config = mockk(relaxed = true) {
        every { getSubsection(any()) } returns layer
        every { getIntOrNull(any()) } returns null
    }
}
