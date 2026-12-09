package com.exanthiax.ecominions.minions.service.behaviour

import com.exanthiax.ecominions.minions.model.MinionBlock
import com.exanthiax.ecominions.minions.service.Minion
import com.exanthiax.ecominions.minions.service.RegenService
import com.exanthiax.ecominions.minions.service.SeedingService
import com.exanthiax.ecominions.testsupport.FakeBlockLookup
import com.exanthiax.ecominions.testsupport.FakeWorld
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.bukkit.Material
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class FarmerBehaviourTest {

    private val regen = mockk<RegenService>(relaxed = true)
    private val seeding = mockk<SeedingService>()
    private val behaviour = FarmerBehaviour(regen, seeding)
    private val minion = mockk<Minion>()

    private val wheat = MinionBlock.regenDefault(
        id = "wheat",
        lookup = "WHEAT",
        block = FakeBlockLookup.testable(Material.WHEAT)
    )
        .copy(plant = FakeBlockLookup.testable(Material.WHEAT))

    @Test
    @DisplayName("replants the crop rather than queueing a regen")
    fun replantsCropRatherQueueing() {
        val world = FakeWorld()
        val block = world.blockAt(0, 0, 0)
        block.type = Material.AIR

        behaviour.onBlockBroken(minion, block, wheat, Material.WHEAT, now = 100L)

        assertEquals(Material.WHEAT, block.type, "the crop should be replanted immediately")
        verify(exactly = 0) { regen.queue(any(), any(), any(), any(), any()) }
    }

    @Test
    @DisplayName("regenerates when the block names nothing to plant")
    fun regeneratesBlockNamesNothing() {
        val bare = MinionBlock.regenDefault(
            id = "stone",
            lookup = "STONE",
            block = FakeBlockLookup.testable(Material.STONE)
        )
        val block = FakeWorld().blockAt(0, 0, 0)

        behaviour.onBlockBroken(minion, block, bare, Material.STONE, now = 100L)

        verify { regen.queue(minion, block, bare, Material.STONE, 100L) }
    }

    @Test
    @DisplayName("regenerates when nothing defines the block at all")
    fun regeneratesNothingDefinesBlock() {
        val block = FakeWorld().blockAt(0, 0, 0)

        behaviour.onBlockBroken(minion, block, null, Material.STONE, now = 100L)

        verify { regen.queue(minion, block, null, Material.STONE, 100L) }
    }

    /** Seeding takes the cycle, so the crop it just planted is not harvested on the same one. */
    @Test
    fun `takes the cycle when it seeded`() {
        every { seeding.tick(minion) } returns true

        assertTrue(behaviour.onBeforeMine(minion, now = 0L))
    }

    @Test
    @DisplayName("leaves the cycle to mining when nothing is left to seed")
    fun leavesCycleMiningNothingLeft() {
        every { seeding.tick(minion) } returns false

        assertFalse(behaviour.onBeforeMine(minion, now = 0L))
    }

    @Test
    @DisplayName("is busy while a seed is still on the way")
    fun busyWhileSeedStillWay() {
        every { seeding.isPending(minion) } returns true

        assertTrue(behaviour.onIdle(minion, now = 0L))
    }

    @Test
    @DisplayName("is blocked when there is nothing left to seed")
    fun blockedThereNothingLeftSeed() {
        every { seeding.isPending(minion) } returns false

        assertFalse(behaviour.onIdle(minion, now = 0L))
    }
}
