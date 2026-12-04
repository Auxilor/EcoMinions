package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.api.minion.DestroyCause
import com.exanthiax.ecominions.api.minion.MinionType
import com.exanthiax.ecominions.api.minion.PickUpResult
import com.exanthiax.ecominions.api.minion.PlaceResult
import com.exanthiax.ecominions.core.islands.MinionAccess
import com.exanthiax.ecominions.minions.MinionDefinitionFixture
import com.exanthiax.ecominions.minions.model.MinionState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class MinionPlacementApiServiceTest {

    private val type = MinionDefinitionFixture.build()
    private val uuid = UUID.randomUUID()
    private val minion = mockk<Minion>(relaxed = true) {
        every { uuid } returns this@MinionPlacementApiServiceTest.uuid
        every { state } returns MinionState(definition = this@MinionPlacementApiServiceTest.type)
    }
    private val minions = mockk<MinionService>(relaxed = true) {
        every { getByUuid(uuid) } returns minion
        every { getType(type.id) } returns type
    }
    private val placement = mockk<PlacementService>(relaxed = true)
    private val itemFactory = mockk<MinionItemFactory>(relaxed = true)
    private val access = mockk<MinionAccess>(relaxed = true)
    private val player = mockk<Player>(relaxed = true)
    private val manager =
        MinionPlacementApiService(minions, placement, itemFactory, access, MinionResolver(minions))

    @Test
    fun `an empty item is refused`() {
        every { itemFactory.read(any()) } returns null

        val result = manager.place(mockk<ItemStack>(), mockk<Location>(), null)

        assertEquals(PlaceResult.Status.INVALID_ITEM, result.status)
        verify(exactly = 0) { placement.placeUnattended(any(), any(), any()) }
    }

    @Test
    fun `an item places unattended`() {
        val state = MinionState(definition = type)
        every { itemFactory.read(any()) } returns state
        every { placement.placeUnattended(state, any(), null) } returns PlacementService.PlaceResult.Placed(minion)

        assertEquals(PlaceResult.Status.PLACED, manager.place(mockk<ItemStack>(), mockk(), null).status)
    }

    @Test
    fun `place results map`() {
        val location = mockk<Location>()
        val cases = mapOf(
            PlacementService.PlaceResult.Placed(minion) to PlaceResult.Status.PLACED,
            PlacementService.PlaceResult.WorldDisabled to PlaceResult.Status.WORLD_DISABLED,
            PlacementService.PlaceResult.LimitReached(3) to PlaceResult.Status.LIMIT_REACHED,
            PlacementService.PlaceResult.IslandLimitReached(3) to PlaceResult.Status.ISLAND_LIMIT_REACHED,
            PlacementService.PlaceResult.TypeLimitReached(MinionType.MINER, 3) to PlaceResult.Status.TYPE_LIMIT_REACHED,
            PlacementService.PlaceResult.MinionLimitReached(type, 3) to PlaceResult.Status.MINION_LIMIT_REACHED,
            PlacementService.PlaceResult.Protected to PlaceResult.Status.PROTECTED,
            PlacementService.PlaceResult.NoIslandPermission to PlaceResult.Status.NO_ISLAND_PERMISSION,
            PlacementService.PlaceResult.Cancelled to PlaceResult.Status.CANCELLED
        )

        for ((internal, expected) in cases) {
            every { placement.place(player, any(), location) } returns internal
            assertEquals(expected, manager.place(player, type, 1, location).status)
        }
    }

    @Test
    fun `a limit carries its cap`() {
        every { placement.place(any(), any(), any()) } returns PlacementService.PlaceResult.LimitReached(3)

        assertEquals(3, manager.place(player, type, 1, mockk()).limit)
    }

    @Test
    fun `pickup results map`() {
        val item = mockk<ItemStack>()
        val cases = mapOf(
            PlacementService.PickUpResult.PickedUp(item) to PickUpResult.Status.PICKED_UP,
            PlacementService.PickUpResult.NotOwner to PickUpResult.Status.NOT_OWNER,
            PlacementService.PickUpResult.NoIslandPermission to PickUpResult.Status.NO_ISLAND_PERMISSION,
            PlacementService.PickUpResult.Cancelled to PickUpResult.Status.CANCELLED
        )

        for ((internal, expected) in cases) {
            every { placement.pickUp(player, minion) } returns internal
            assertEquals(expected, manager.pickUp(player, minion).status)
        }
    }

    @Test
    fun `a cancelled pickup is empty`() {
        every { placement.pickUp(player, minion) } returns PlacementService.PickUpResult.Cancelled

        assertNull(manager.pickUp(player, minion).item)
        verify(exactly = 0) { player.inventory.addItem(*anyVararg()) }
    }

    @Test
    fun `destroying passes the cause`() {
        every { placement.destroy(minion, DestroyCause.API, false) } returns true
        every { placement.destroy(minion, DestroyCause.COMMAND, true) } returns true

        assertTrue(manager.destroy(minion, DestroyCause.API))
        assertTrue(manager.destroy(minion, DestroyCause.COMMAND, true))
    }

    @Test
    fun `an unloaded minion stays`() {
        every { minions.getByUuid(uuid) } returns null

        assertFalse(manager.destroy(minion, DestroyCause.API, false))
    }

    @Test
    fun `destroying all counts removed`() {
        val owner = mockk<OfflinePlayer> { every { uniqueId } returns UUID.randomUUID() }
        every { minions.ownedMinions(owner.uniqueId) } returns listOf(minion, minion)
        every { placement.destroy(minion, DestroyCause.COMMAND, false) } returnsMany listOf(true, false)

        assertEquals(1, manager.destroyAllOwnedBy(owner, DestroyCause.COMMAND))
    }

    @Test
    fun `access comes from islands`() {
        every { access.canUse(player, minion) } returns true
        every { access.canPickUp(player, minion) } returns false

        assertTrue(manager.canUse(player, minion))
        assertFalse(manager.canPickUp(player, minion))
    }
}
