package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.api.event.MinionOwnerChangeEvent
import com.exanthiax.ecominions.api.event.MinionRenameEvent
import com.exanthiax.ecominions.core.event.RecordingEventDispatcher
import com.exanthiax.ecominions.minions.MinionDefinitionFixture
import com.exanthiax.ecominions.minions.model.MinionState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.bukkit.OfflinePlayer
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class MinionIdentityServiceTest {

    private val state = MinionState(definition = MinionDefinitionFixture.build())
    private val minion = mockk<Minion>(relaxed = true) { every { state } returns this@MinionIdentityServiceTest.state }
    private val minions = mockk<MinionService>(relaxed = true)

    private fun service(events: RecordingEventDispatcher = RecordingEventDispatcher()) =
        MinionIdentityService(minions, events) { id -> mockk<OfflinePlayer> { every { uniqueId } returns id } }

    @Test
    fun `a cancelled owner change`() {
        assertFalse(service(RecordingEventDispatcher(allow = false)).setOwner(minion, null))
        verify(exactly = 0) { minions.changeOwner(any(), any()) }
    }

    @Test
    fun `a listener picks the owner`() {
        val redirected = UUID.randomUUID()
        val events = RecordingEventDispatcher { event ->
            (event as? MinionOwnerChangeEvent)?.newOwner = mockk { every { uniqueId } returns redirected }
        }

        assertTrue(service(events).setOwner(minion, null))
        verify { minions.changeOwner(minion, redirected) }
    }

    @Test
    fun `a cancelled rename`() {
        assertFalse(service(RecordingEventDispatcher(allow = false)).rename(null, minion, "Bob"))
        verify(exactly = 0) { minions.updateState(any(), any()) }
    }

    @Test
    fun `a listener picks the name`() {
        val events = RecordingEventDispatcher { (it as? MinionRenameEvent)?.name = "Steve" }

        assertTrue(service(events).rename(null, minion, "Bob"))
        verify { minions.updateState(minion, state.copy(customName = "Steve")) }
    }
}
