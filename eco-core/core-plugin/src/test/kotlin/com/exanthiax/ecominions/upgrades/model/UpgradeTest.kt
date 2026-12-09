package com.exanthiax.ecominions.upgrades.model

import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.rules.holder.Holder

class UpgradeTest {

    private fun tier(level: Int, holder: Holder?) = UpgradeTier(
        level = level,
        value = level.toDouble(),
        statDelta = "",
        costs = emptyList(),
        holder = holder
    )

    @Test
    @DisplayName("holderFor returns the holder compiled for that tier")
    fun holderForReturnsHolderCompiled() {
        val tierOne = mockk<Holder>()
        val tierTwo = mockk<Holder>()
        val upgrade = Upgrade(
            id = "speed",
            name = "Speed",
            iconLookup = "sugar",
            tiers = mapOf(1 to tier(1, tierOne), 2 to tier(2, tierTwo))
        )

        assertSame(tierOne, upgrade.holderFor(1))
        assertSame(tierTwo, upgrade.holderFor(2))
    }

    @Test
    @DisplayName("holderFor returns null for an unowned or unconfigured tier")
    fun holderForReturnsNullUnownedOr() {
        val upgrade = Upgrade(
            id = "speed",
            name = "Speed",
            iconLookup = "sugar",
            tiers = mapOf(1 to tier(1, mockk()))
        )

        assertNull(upgrade.holderFor(0))
        assertNull(upgrade.holderFor(2))
    }

    @Test
    @DisplayName("a tier with no effects block has no holder")
    fun tierNoEffectsBlockNoHolder() {
        val upgrade = Upgrade(
            id = "speed",
            name = "Speed",
            iconLookup = "sugar",
            tiers = mapOf(1 to tier(1, null))
        )

        assertNull(upgrade.holderFor(1))
    }
}
