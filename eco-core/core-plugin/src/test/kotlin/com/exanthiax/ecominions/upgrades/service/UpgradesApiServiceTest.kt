package com.exanthiax.ecominions.upgrades.service

import com.exanthiax.ecominions.api.upgrade.PurchaseResult
import com.exanthiax.ecominions.minions.MinionDefinitionFixture
import com.exanthiax.ecominions.minions.model.MinionState
import com.exanthiax.ecominions.minions.service.Minion
import com.exanthiax.ecominions.minions.service.MinionResolver
import com.exanthiax.ecominions.minions.service.MinionService
import com.exanthiax.ecominions.minions.service.MinionUpgradeService
import com.exanthiax.ecominions.upgrades.model.TierCost
import com.exanthiax.ecominions.upgrades.model.Upgrade
import com.exanthiax.ecominions.upgrades.model.UpgradeTier
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.util.UUID
import org.bukkit.entity.Player
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class UpgradesApiServiceTest {

    private val cheap = mockk<TierCost> { every { canAfford(any()) } returns false }
    private val dear = mockk<TierCost> { every { canAfford(any()) } returns true }

    private fun tier(level: Int, costs: List<TierCost>) =
        UpgradeTier(level = level, value = 1.0, statDelta = "", costs = costs, holder = null)

    private val speed = Upgrade(
        id = "speed",
        name = "Speed",
        iconLookup = "sugar",
        tiers = mapOf(1 to tier(1, listOf(cheap, dear)), 2 to tier(2, emptyList()))
    )

    private val uuid = UUID.randomUUID()
    private var state = MinionState(definition = MinionDefinitionFixture.build(allowedUpgradeIds = listOf("speed")))
    private val minion = mockk<Minion>(relaxed = true) {
        every { uuid } returns this@UpgradesApiServiceTest.uuid
        every { state } answers { this@UpgradesApiServiceTest.state }
        every { upgradeLevels } answers { this@UpgradesApiServiceTest.state.upgrades }
        every { type } answers { this@UpgradesApiServiceTest.state.definition }
    }
    private val upgrades = UpgradeService(
        mockk(relaxed = true) {
            every { find("speed") } returns speed
            every { all() } returns listOf(speed)
        }
    )
    private val purchases = mockk<MinionUpgradeService>(relaxed = true)
    private val minions = mockk<MinionService> {
        every { getByUuid(uuid) } returns minion
        every { types() } returns emptyList()
    }
    private val manager =
        UpgradesApiService(upgrades, UpgradeCatalogue(upgrades, minions), purchases, MinionResolver(minions))
    private val player = mockk<Player>()

    @Test
    @DisplayName("only the next tier up can be bought")
    fun onlyNextTierUpCanBought() {
        assertEquals(PurchaseResult.INVALID_TIER, manager.purchase(player, minion, speed, 2))
        verify(exactly = 0) { purchases.purchase(any(), any(), any(), any(), any()) }
    }

    @Test
    @DisplayName("a tier with no cost cannot be bought")
    fun tierNoCostCannotBought() {
        state = state.withUpgrade("speed", 1)

        assertEquals(PurchaseResult.NOT_ALLOWED, manager.purchase(player, minion, speed, 2))
    }

    @Test
    @DisplayName("the first affordable cost is charged")
    fun firstAffordableCostCharged() {
        every { purchases.purchase(any(), any(), any(), any(), any()) } returns MinionUpgradeService.Result.PURCHASED

        assertEquals(PurchaseResult.PURCHASED, manager.purchase(player, minion, speed, 1))
        verify { purchases.purchase(player, minion, speed, speed.tier(1)!!, dear) }
    }

    @Test
    @DisplayName("every internal purchase result maps to a public one")
    fun everyInternalPurchaseResult() {
        val cases = mapOf(
            MinionUpgradeService.Result.PURCHASED to PurchaseResult.PURCHASED,
            MinionUpgradeService.Result.CANNOT_AFFORD to PurchaseResult.CANNOT_AFFORD,
            MinionUpgradeService.Result.NOT_ALLOWED to PurchaseResult.NOT_ALLOWED,
            MinionUpgradeService.Result.CONDITIONS_NOT_MET to PurchaseResult.CONDITIONS_NOT_MET,
            MinionUpgradeService.Result.CANCELLED to PurchaseResult.CANCELLED
        )

        for ((internal, expected) in cases) {
            every { purchases.purchase(any(), any(), any(), any(), any()) } returns internal
            assertEquals(expected, manager.purchase(player, minion, speed, 1))
        }
    }

    @Test
    @DisplayName("resetting sets every owned upgrade back to zero")
    fun resettingSetsEveryOwnedUpgrade() {
        state = state.withUpgrade("speed", 2)

        manager.resetUpgrades(minion)

        verify { purchases.setTier(minion, speed, 0) }
    }

    @Test
    fun `catalogue reads delegate`() {
        state = state.withUpgrade("speed", 1)

        assertEquals(listOf(speed), manager.all())
        assertEquals(speed, manager.getById("speed"))
        assertEquals(listOf(speed), manager.allowedFor(minion))
        assertEquals(1, manager.tierOf(minion, speed))
        assertEquals(1.0, manager.effectValue(speed, 1))
    }

    @Test
    fun `setting a tier is free`() {
        every { purchases.setTier(minion, speed, 2) } returns true

        assertTrue(manager.setTier(minion, speed, 2))
    }

    @Test
    fun `switching off fires no player`() {
        every { purchases.setEnabled(null, minion, speed, false) } returns true

        assertTrue(manager.setEnabled(minion, speed, false))
    }
}
