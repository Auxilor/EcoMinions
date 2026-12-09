package com.exanthiax.ecominions.fuel.service

import com.exanthiax.ecominions.api.event.MinionFuelEvent
import com.exanthiax.ecominions.api.minion.Minion as ApiMinion
import com.exanthiax.ecominions.core.event.RecordingEventDispatcher
import com.exanthiax.ecominions.fuel.model.Fuel
import com.exanthiax.ecominions.minions.MinionDefinitionFixture
import com.exanthiax.ecominions.minions.model.MinionDefinition
import com.exanthiax.ecominions.minions.model.MinionState
import com.exanthiax.ecominions.minions.model.MinionStats
import com.exanthiax.ecominions.minions.model.MinionStorage
import com.exanthiax.ecominions.minions.service.Minion
import com.exanthiax.ecominions.minions.service.MinionFuelService
import com.exanthiax.ecominions.minions.service.MinionResolver
import com.exanthiax.ecominions.minions.service.MinionService
import io.mockk.every
import io.mockk.mockk
import java.util.UUID
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class FuelsApiServiceTest {

    private val coal = Fuel(
        id = "coal",
        displayName = "Coal",
        itemLookup = "coal",
        durationTicks = 20L,
        speedMultiplier = 2.0
    )

    private val minion = Minion(
        state = MinionState(definition = MinionDefinitionFixture.build()),
        entity = mockk<ArmorStand>(relaxed = true),
        storage = MinionStorage(1),
        stats = MinionStats(
            MinionDefinition.BaseStats(
                speedTicks = "40",
                efficiencyTicks = "10",
                radius = "2",
                storageSlots = "1",
                maxStorageSlots = "54",
                hardSlotCap = 54,
                regenDelayTicks = "60"
            ),
            level = 1
        )
    )

    private val fuels = mockk<FuelService>(relaxed = true) { every { getById("coal") } returns coal }
    private val minions = mockk<MinionService> {
        every { getByUuid(minion.uuid) } returns minion
        every { getByUuid(neq(minion.uuid)) } returns null
    }

    private fun manager(events: RecordingEventDispatcher) = FuelsApiService(
        fuels,
        MinionFuelService(fuels, mockk(relaxed = true), mockk(relaxed = true), events),
        MinionResolver(minions)
    )

    @Test
    @DisplayName("one unit of fuel burns for its configured duration")
    fun oneUnitFuelBurnsConfigured() {
        val events = RecordingEventDispatcher()

        assertTrue(manager(events).applyFuel(minion, coal))

        assertEquals(1_000L, events.last<MinionFuelEvent>().durationMillis)
        assertNull(events.last<MinionFuelEvent>().player)
        assertEquals(1_000L, minion.burningFuelRemainingMillis)
    }

    @Test
    @DisplayName("a listener's duration is the one burnt")
    fun listenerDurationOneBurnt() {
        val events = RecordingEventDispatcher { (it as? MinionFuelEvent)?.durationMillis = 250L }

        manager(events).applyFuel(minion, coal, 500L)

        assertEquals(250L, minion.burningFuelRemainingMillis)
    }

    @Test
    @DisplayName("a cancelled fuelling burns nothing")
    fun cancelledFuellingBurnsNothing() {
        val applied = manager(RecordingEventDispatcher(allow = false)).applyFuel(minion, coal)

        assertFalse(applied)
        assertNull(minion.burningFuelId)
    }

    @Test
    fun `clearing puts the burn out`() {
        val manager = manager(RecordingEventDispatcher())
        manager.applyFuel(minion, coal)

        manager.clearFuel(minion)

        assertNull(minion.burningFuelId)
        assertEquals(0L, minion.burningFuelRemainingMillis)
    }

    @Test
    fun `an unloaded minion is refused`() {
        val stranger = mockk<ApiMinion> { every { uuid } returns UUID.randomUUID() }

        assertThrows<IllegalArgumentException> { manager(RecordingEventDispatcher()).applyFuel(stranger, coal) }
    }

    @Test
    fun `catalogue reads delegate`() {
        val item = mockk<ItemStack>()
        every { fuels.all() } returns listOf(coal)
        every { fuels.matching(item) } returns coal
        every { fuels.activeFuel(minion) } returns coal
        every { fuels.remainingMillis(minion) } returns 5L
        val manager = manager(RecordingEventDispatcher())

        assertEquals(listOf(coal), manager.all())
        assertEquals(coal, manager.getById("coal"))
        assertEquals(coal, manager.matching(item))
        assertEquals(coal, manager.activeFuel(minion))
        assertEquals(5L, manager.remainingMillis(minion))
    }

    @Test
    fun `no fuel item burns nothing`() {
        val player = mockk<Player>(relaxed = true)

        assertNull(manager(RecordingEventDispatcher()).applyFrom(player, minion))
    }
}
