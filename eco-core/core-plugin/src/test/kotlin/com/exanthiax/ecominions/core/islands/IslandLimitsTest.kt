package com.exanthiax.ecominions.core.islands

import com.exanthiax.ecominions.core.config.SettingsHolder
import com.exanthiax.ecominions.minions.model.MinionSettings
import com.exanthiax.ecominions.minions.model.SellPricingSettings
import com.exanthiax.ecominions.testsupport.FakeIsland
import io.mockk.every
import io.mockk.mockk
import java.util.UUID
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.permissions.PermissionAttachmentInfo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class IslandLimitsTest {
    private val ownerId = UUID.randomUUID()
    private val island = FakeIsland(provider = "fake", id = "island", owner = ownerId)
    private var minionEntries = emptyList<String>()
    private var limitEntries = emptyList<String>()
    private val index = IslandMinionIndex(
        { minionEntries }, { minionEntries = it },
        { limitEntries }, { limitEntries = it }
    )
    private val enabledSettings = MinionSettings(
        hologramOffset = 1.6,
        hologramRefreshTicks = 20,
        invulnerable = true,
        showRegenMarker = true,
        regenMarkerFallback = Material.AIR,
        clearSeededOnPickup = false,
        hardSlotCap = 54,
        offlineEnabled = true,
        offlineEfficiency = 1.0,
        limitsEnabled = true,
        defaultLimit = 5,
        permissionOverrides = true,
        sellPricing = SellPricingSettings(autoFromEcoShop = false, multiplier = 1.0),
        islandLimitsEnabled = true,
        defaultIslandLimit = 10
    )
    private val settings = SettingsHolder(enabledSettings)
    private var owner: Player? = null
    private val limits = IslandLimits(settings, index) { owner }

    private fun ownerWith(vararg permissions: String): Player = mockk<Player> {
        every { effectivePermissions } returns permissions.map { granted ->
            mockk<PermissionAttachmentInfo> {
                every { permission } returns granted
                every { value } returns true
            }
        }.toSet()
    }

    @Test
    @DisplayName("island limits off means unlimited")
    fun islandLimitsOffMeansUnlimited() {
        settings.update(enabledSettings.copy(islandLimitsEnabled = false))

        assertEquals(Int.MAX_VALUE, limits.limitFor(island))
        assertFalse(limits.isFull(island))
    }

    @Test
    @DisplayName("the default applies with no overrides")
    fun defaultAppliesNoOverrides() {
        owner = ownerWith()

        assertEquals(10, limits.limitFor(island))
    }

    @Test
    @DisplayName("the owner's highest island-limit permission wins")
    fun ownerHighestIslandLimit() {
        owner = ownerWith("ecominions.island-limit.15", "ecominions.island-limit.25")

        assertEquals(25, limits.limitFor(island))
    }

    @Test
    @DisplayName("permission overrides off keeps the default")
    fun permissionOverridesOffKeeps() {
        settings.update(enabledSettings.copy(islandPermissionOverrides = false))
        owner = ownerWith("ecominions.island-limit.25")

        assertEquals(10, limits.limitFor(island))
    }

    @Test
    @DisplayName("an offline owner uses the cached limit")
    fun offlineOwnerUsesCachedLimit() {
        owner = ownerWith("ecominions.island-limit.25")
        limits.limitFor(island)
        owner = null

        assertEquals(25, limits.limitFor(island))
    }

    @Test
    @DisplayName("an offline owner with no cache uses the default")
    fun offlineOwnerNoCacheUsesDefault() {
        assertEquals(10, limits.limitFor(island))
    }

    @Test
    @DisplayName("an island is full once it holds its limit")
    fun islandFullOnceHoldsLimit() {
        owner = ownerWith()
        repeat(9) { index.record(island, UUID.randomUUID()) }
        assertFalse(limits.isFull(island))

        index.record(island, UUID.randomUUID())

        assertTrue(limits.isFull(island))
    }
}
