package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.core.config.SettingsHolder
import com.exanthiax.ecominions.libreforge.MinionTriggerDispatch
import com.exanthiax.ecominions.minions.MinionDefinitionFixture
import com.exanthiax.ecominions.minions.model.MinionBlock
import com.exanthiax.ecominions.minions.model.MinionSettings
import com.exanthiax.ecominions.minions.model.SellPricingSettings
import com.exanthiax.ecominions.testsupport.FakeWorld
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.block.data.Ageable
import org.bukkit.block.data.BlockData
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.game.block.lookup.TestableBlock

class RegenServiceTest {

    /** Block data for the regenerated block needs a running server to build. */
    @BeforeEach
    fun stubBlockData() {
        mockkStatic(Bukkit::class)
        every { Bukkit.createBlockData(any<Material>()) } returns mockk<BlockData>()
    }

    /** The static mock is global, so it must not outlive this class. */
    @AfterEach
    fun releaseBlockData() {
        unmockkStatic(Bukkit::class)
    }

    /** Bedrock read as a bug report; the marker is the stone the minion works in. */
    @Test
    @DisplayName("marks a broken block with the regen marker")
    fun marksBrokenBlockRegenMarker() {
        val world = FakeWorld()
        val minion = minion(world)

        service(showMarker = true).queue(minion, world.blockAt(x = 1, y = 0, z = 0), null, Material.COAL_ORE, now = 0L)

        assertEquals(RegenService.MARKER_BLOCK, world.typeAt(x = 1, y = 0, z = 0))
    }

    @Test
    @DisplayName("leaves a hole when the marker is turned off")
    fun leavesHoleMarkerTurnedOff() {
        val world = FakeWorld()
        val minion = minion(world)

        service(showMarker = false).queue(minion, world.blockAt(x = 1, y = 0, z = 0), null, Material.COAL_ORE, now = 0L)

        assertEquals(Material.AIR, world.typeAt(x = 1, y = 0, z = 0))
    }

    /** A custom block is drawn with a vanilla state, so its material alone would put back the wrong block. */
    @Test
    fun `places a custom block back`() {
        val world = FakeWorld()
        val minion = minion(world)
        val custom = mockk<TestableBlock>(relaxed = true)
        val definition = MinionBlock.regenDefault(id = "ruby_ore", lookup = "ecoitems:ruby_ore", block = custom)
        val service = service(showMarker = true)

        service.queue(minion, world.blockAt(x = 1, y = 0, z = 0), definition, Material.NOTE_BLOCK, now = 0L)
        service.process(minion, now = 60L)

        verify { custom.place(any()) }
        assertTrue(minion.mining.regenQueue.isEmpty())
    }

    /** A crop comes back ripe, from its own data rather than the marker or a seedling. */
    @Test
    fun `restores vanilla block data`() {
        val crop = mockk<Ageable>(relaxed = true) { every { maximumAge } returns 7 }
        every { Bukkit.createBlockData(Material.WHEAT) } returns crop
        val block = mockk<Block>(relaxed = true)
        every { block.location } returns mockk<Location>(relaxed = true).also { mock ->
            every { mock.block } returns block
        }
        val minion = minion(FakeWorld())
        val definition = MinionBlock.regenDefault(id = "wheat", lookup = "WHEAT", block = mockk<TestableBlock>())
            .copy(vanillaMaterial = Material.WHEAT)
        val service = service(showMarker = true)

        service.queue(minion, block, definition, Material.WHEAT, now = 0L)
        service.process(minion, now = 60L)

        verify { crop.age = 7 }
        verify { block.blockData = crop }
        assertTrue(minion.mining.regenQueue.isEmpty())
    }

    private fun service(showMarker: Boolean) = RegenService(
        SettingsHolder(settings(showMarker)),
        mockk<MinionTriggerDispatch>(relaxed = true)
    )

    private fun minion(world: FakeWorld): Minion = mockk<Minion>().also { minion ->
        every { minion.state } returns mockk {
            every { definition } returns MinionDefinitionFixture.build()
        }
        every { minion.stats } returns mockk { every { regenDelayTicks } returns 60 }
        every { minion.entity } returns world.stand()
        every { minion.mining } returns MiningState()
    }

    private fun settings(showMarker: Boolean) = MinionSettings(
        hologramOffset = 1.6,
        hologramRefreshTicks = 20,
        invulnerable = true,
        showRegenMarker = showMarker,
        regenMarkerFallback = Material.AIR,
        clearSeededOnPickup = false,
        hardSlotCap = 54,
        offlineEnabled = true,
        offlineEfficiency = 1.0,
        limitsEnabled = true,
        defaultLimit = 5,
        permissionOverrides = true,
        sellPricing = SellPricingSettings(autoFromEcoShop = false, multiplier = 1.0)
    )
}
