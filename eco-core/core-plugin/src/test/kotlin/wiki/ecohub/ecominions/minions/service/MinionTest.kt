package wiki.ecohub.ecominions.minions.service

import io.mockk.mockk
import org.bukkit.Material
import org.bukkit.entity.ArmorStand
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.ecominions.minions.MinionDefinitionFixture
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.ecominions.minions.model.MinionStats
import wiki.ecohub.ecominions.minions.model.MinionStorage
import wiki.ecohub.ecominions.minions.model.PlacementSettings

class MinionTest {

    private fun base(radius: String = "2", storageSlots: String = "3") = MinionDefinition.BaseStats(
        speedTicks = "40",
        efficiencyTicks = "10",
        radius = radius,
        storageSlots = storageSlots,
        maxStorageSlots = "54",
        hardSlotCap = 54,
        regenDelayTicks = "60"
    )

    // FakeItemStack does not fake isSimilar, so compare by material.
    private fun minion(definition: MinionDefinition): Minion {
        val stats = MinionStats(definition.baseStats, level = 1)
        return Minion(
            state = MinionState(definition = definition),
            entity = mockk<ArmorStand>(relaxed = true),
            storage = MinionStorage(stats.storageSize) { a, b -> a.type == b.type },
            stats = stats
        )
    }

    @Test
    @DisplayName("rebinding picks up a reloaded definition")
    fun rebindingPicksUpReloaded() {
        val subject = minion(MinionDefinitionFixture(baseStats = base()).build())
        val reloaded = MinionDefinitionFixture(
            baseStats = base(radius = "5", storageSlots = "9"),
            placement = PlacementSettings(false, null, selfSeed = true, seedBlocks = listOf(mockk()))
        ).build()

        val overflow = subject.rebind(reloaded)

        assertSame(reloaded, subject.state.definition)
        assertTrue(subject.state.definition.placement.selfSeed)
        assertEquals(5, subject.stats.radius)
        assertEquals(9, subject.storageSize)
        assertTrue(overflow.isEmpty())
    }

    @Test
    @DisplayName("rebinding to a smaller type hands back what no longer fits")
    fun rebindingSmallerTypeHandsBack() {
        val subject = minion(MinionDefinitionFixture(baseStats = base(storageSlots = "3")).build())
        subject.storage.add(ItemStack(Material.COBBLESTONE, 64))
        subject.storage.add(ItemStack(Material.DIRT, 64))
        subject.storage.add(ItemStack(Material.SAND, 64))

        val overflow = subject.rebind(MinionDefinitionFixture(baseStats = base(storageSlots = "1")).build())

        assertEquals(1, subject.storageSize)
        assertEquals(2, overflow.size)
    }
}
