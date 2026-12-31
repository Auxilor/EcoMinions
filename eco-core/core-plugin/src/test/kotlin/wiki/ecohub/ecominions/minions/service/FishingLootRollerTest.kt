package wiki.ecohub.ecominions.minions.service

import io.mockk.every
import io.mockk.mockk
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.minions.MinionDefinitionFixture
import wiki.ecohub.ecominions.minions.integration.items.EcoItemsIntegrationService
import wiki.ecohub.ecominions.minions.model.FishingSettings
import wiki.ecohub.ecominions.minions.model.MinionDropList
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.ecominions.minions.service.activity.OfflineYield
import kotlin.random.Random

class FishingLootRollerTest {
    private val ecoItems = mockk<EcoItemsIntegrationService>()
    private val location = mockk<Location>(relaxed = true)
    private val owner = mockk<Player>(relaxed = true)

    private fun minion(drops: MinionDropList = MinionDropList.EMPTY) = mockk<Minion> {
        every { state } returns MinionState(
            definition = MinionDefinitionFixture(type = MinionType.FISHING, fishing = FishingSettings(1, drops)).build()
        )
    }

    @Test
    fun `the drops list wins`() {
        val roller = FishingLootRoller(ecoItems, { _, _ -> error("vanilla not expected") }, Random(1))
        val drops = MinionDropList(listOf(MinionDropList.Entry(ItemStack(Material.DIAMOND), 1.0, 1..1, null)))

        assertEquals(Material.DIAMOND, roller.roll(minion(drops), location, owner).drops.single().type)
    }

    @Test
    @DisplayName("EcoItems is used for an online owner")
    fun ecoItemsUsedOnlineOwner() {
        every {
            ecoItems.rollFishing(location, owner)
        } returns OfflineYield(listOf(ItemStack(Material.NAUTILUS_SHELL)), 3)
        val roller = FishingLootRoller(ecoItems, { _, _ -> error("vanilla not expected") }, Random(1))

        val catch = roller.roll(minion(), location, owner)

        assertEquals(Material.NAUTILUS_SHELL, catch.drops.single().type)
        assertEquals(3, catch.experience)
    }

    @Test
    @DisplayName("vanilla is used offline, and the code table when vanilla gives nothing")
    fun vanillaUsedOfflineCodeTable() {
        val roller = FishingLootRoller(ecoItems, { _, _ -> null }, Random(1))

        val catch = roller.roll(minion(), location, null)

        assertEquals(1, catch.drops.size)
        assertTrue(catch.experience in 1..6)
    }
}
