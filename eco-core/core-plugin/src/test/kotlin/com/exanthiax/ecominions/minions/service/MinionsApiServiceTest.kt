package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.minions.MinionDefinitionFixture
import com.exanthiax.ecominions.minions.model.MinionState
import com.exanthiax.ecominions.minions.model.MinionStorage
import io.mockk.every
import io.mockk.mockk
import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.World
import org.bukkit.entity.ArmorStand
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class MinionsApiServiceTest {

    private val type = MinionDefinitionFixture.build()
    private val uuid = UUID.randomUUID()
    private val world = mockk<World>()
    private val stand = mockk<ArmorStand>(relaxed = true) {
        every { location } returns Location(this@MinionsApiServiceTest.world, 1.5, 64.0, 2.5)
    }
    private val minion = mockk<Minion>(relaxed = true) {
        every { uuid } returns this@MinionsApiServiceTest.uuid
        every { entity } returns stand
        every { state } returns MinionState(definition = this@MinionsApiServiceTest.type)
    }
    private val owner = mockk<OfflinePlayer>()
    private val minions = mockk<MinionService>(relaxed = true) {
        every { all() } returns listOf(minion)
        every { getByUuid(uuid) } returns minion
        every { getByEntity(stand) } returns minion
        every { ownedBy(owner) } returns listOf(minion)
        every { types() } returns listOf(type)
        every { getType(type.id) } returns type
    }
    private val activity = mockk<MinionActivityService> { every { isActive(minion) } returns true }
    private val manager = MinionsApiService(minions, activity, mockk(relaxed = true), MinionResolver(minions))

    @Test
    fun `lookups delegate`() {
        assertEquals(listOf(minion), manager.all())
        assertSame(minion, manager.getByUuid(uuid))
        assertSame(minion, manager.getByEntity(stand))
        assertEquals(listOf(minion), manager.ownedBy(owner))
    }

    @Test
    fun `location matches the block`() {
        assertSame(minion, manager.getByLocation(Location(world, 1.9, 64.2, 2.1)))
        assertNull(manager.getByLocation(Location(world, 3.0, 64.0, 2.0)))
    }

    @Test
    fun `activity comes from the rule`() {
        assertTrue(manager.isActive(minion))
    }

    @Test
    fun `storage is the minion's`() {
        every { minion.storage } returns MinionStorage(3)

        assertEquals(3, manager.storage(minion).size)
    }

    @Test
    fun `types delegate`() {
        assertEquals(listOf(type), manager.types())
        assertSame(type, manager.getType(type.id))
    }
}
