package com.exanthiax.ecominions.libreforge

import com.exanthiax.ecominions.minions.service.Minion
import io.mockk.every
import io.mockk.mockk
import java.util.UUID
import org.bukkit.Location
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.rules.holder.get

class MinionDispatcherTest {

    @Test
    @DisplayName("dispatcher exposes the minion uuid and location")
    fun dispatcherExposesMinionUuid() {
        val id = UUID.randomUUID()
        val location = mockk<Location>()
        val minion = mockk<Minion>().also { mock ->
            every { mock.uuid } returns id
            every { mock.location } returns location
        }

        val dispatcher = minion.toDispatcher()

        assertEquals(id, dispatcher.uuid)
        assertSame(location, dispatcher.location)
    }

    @Test
    @DisplayName("dispatcher resolves back to the minion by type")
    fun dispatcherResolvesBackMinion() {
        val minion = mockk<Minion> {
            every { uuid } returns UUID.randomUUID()
            every { location } returns mockk()
        }

        val dispatcher = minion.toDispatcher()

        assertSame(minion, dispatcher.get<Minion>())
    }
}
