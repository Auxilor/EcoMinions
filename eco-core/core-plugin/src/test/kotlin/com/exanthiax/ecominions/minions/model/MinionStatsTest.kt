package com.exanthiax.ecominions.minions.model

import com.exanthiax.ecominions.api.minion.MinionType
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class MinionStatsTest {

    private val base = MinionDefinition.BaseStats(
        speedTicks = "40",
        efficiencyTicks = "10",
        radius = "2",
        storageSlots = "1",
        maxStorageSlots = "54",
        hardSlotCap = 54,
        regenDelayTicks = "60"
    )

    // Base stats scaled by level, with plain arithmetic standing in for eco's evaluator.
    private fun stats(level: Int) = MinionStats(
        base = MinionDefinition.BaseStats(
            speedTicks = "60 - %level%",
            efficiencyTicks = "10",
            radius = "3",
            storageSlots = "1",
            maxStorageSlots = "54",
            hardSlotCap = 54,
            regenDelayTicks = "100"
        ) { expression, atLevel ->
            expression.replace(oldValue = "%level%", newValue = atLevel.toString())
                .split(" - ")
                .map { it.trim().toInt() }
                .reduce(Int::minus)
        },
        level = level
    )

    @Test
    @DisplayName("no contributions leaves base stats untouched")
    fun noContributionsLeavesBaseStats() {
        val stats = MinionStats(base, level = 1)

        assertEquals(40, stats.speedTicks)
        assertEquals(10, stats.efficiencyTicks)
        assertEquals(2, stats.radius)
        assertEquals(1, stats.storageSize)
        assertEquals(60, stats.regenDelayTicks)
    }

    @Test
    @DisplayName("stats built without a type fall back to a three-block box")
    fun statsBuiltWithoutTypeFallBack() {
        val stats = MinionStats(base, level = 1)

        assertEquals(3, stats.height)
    }

    @Test
    @DisplayName("an unset height defaults by type")
    fun unsetHeightDefaultsType() {
        assertEquals("1", MinionDefinition.defaultHeight(MinionType.MINER))
        assertEquals("1", MinionDefinition.defaultHeight(MinionType.FARMER))
        assertEquals("5", MinionDefinition.defaultHeight(MinionType.WOODCUTTER))
    }

    // The box tops out at height - 1 above the minion; a sapling may sit one above it.
    /** Otherwise the woodcutter default leaves the top log of every tree standing. */
    @Test
    @DisplayName("the woodcutter default reaches the top of a tree")
    fun woodcutterDefaultReachesTop() {
        val height = MinionDefinition.defaultHeight(MinionType.WOODCUTTER).toInt()
        assertTrue(height - 1 >= TreeShape.MAX_REACHABLE_TRUNK)
    }

    @Test
    @DisplayName("height never drops below one block")
    fun heightNeverDropsBelowOneBlock() {
        val stats = MinionStats(base, level = 1)
        stats.contribute(MinionStat.HEIGHT, UUID.randomUUID(), -999)

        assertEquals(1, stats.height)
    }

    @Test
    @DisplayName("base stats are evaluated at the minion's level")
    fun baseStatsEvaluatedAtMinion() {
        assertEquals(59, stats(level = 1).speedTicks)
        assertEquals(50, stats(level = 10).speedTicks)
    }

    @Test
    @DisplayName("changing level recomputes the base")
    fun changingLevelRecomputesBase() {
        val stats = stats(level = 1)
        stats.level = 20

        assertEquals(40, stats.speedTicks)
    }

    @Test
    @DisplayName("contributions layer on top of the level-scaled base")
    fun contributionsLayerTopLevel() {
        val stats = stats(level = 10)
        stats.contribute(MinionStat.SPEED_TICKS, UUID.randomUUID(), -5)

        assertEquals(45, stats.speedTicks)
    }

    @Test
    @DisplayName("clamping still applies after level scaling")
    fun clampingStillAppliesAfterLevel() {
        val stats = stats(level = 10)
        stats.contribute(MinionStat.SPEED_TICKS, UUID.randomUUID(), -1000)

        assertEquals(MinionStat.SPEED_TICKS.min, stats.speedTicks)
    }

    @Test
    @DisplayName("contributions sum onto the base")
    fun contributionsSumOntoBase() {
        val stats = MinionStats(base, level = 1)
        stats.contribute(MinionStat.SPEED_TICKS, UUID.randomUUID(), -15)
        stats.contribute(MinionStat.SPEED_TICKS, UUID.randomUUID(), -5)

        assertEquals(20, stats.speedTicks)
    }

    @Test
    @DisplayName("removing a contribution reverses it exactly")
    fun removingContributionReverses() {
        val stats = MinionStats(base, level = 1)
        val id = UUID.randomUUID()

        stats.contribute(MinionStat.RADIUS, id, 3)
        assertEquals(5, stats.radius)

        stats.remove(MinionStat.RADIUS, id)
        assertEquals(2, stats.radius)
    }

    @Test
    @DisplayName("re-contributing under the same id replaces rather than stacks")
    fun reContributingUnderSameId() {
        val stats = MinionStats(base, level = 1)
        val id = UUID.randomUUID()

        stats.contribute(MinionStat.RADIUS, id, 3)
        stats.contribute(MinionStat.RADIUS, id, 3)

        assertEquals(5, stats.radius)
    }

    @Test
    @DisplayName("speed clamps to one and efficiency clamps to zero")
    fun speedClampsOneEfficiencyClamps() {
        val stats = MinionStats(base, level = 1)
        stats.contribute(MinionStat.SPEED_TICKS, UUID.randomUUID(), -999)
        stats.contribute(MinionStat.EFFICIENCY_TICKS, UUID.randomUUID(), -999)

        assertEquals(1, stats.speedTicks)
        assertEquals(0, stats.efficiencyTicks)
    }

    @Test
    @DisplayName("inventory slots clamp to the type maximum")
    fun inventorySlotsClampTypeMaximum() {
        val stats = MinionStats(base, level = 1)
        stats.contribute(MinionStat.INVENTORY_SLOTS, UUID.randomUUID(), 999)

        assertEquals(54, stats.storageSize)
    }

    @Test
    @DisplayName("clamping happens on read so contribution order does not matter")
    fun clampingHappensReadSo() {
        val forwards = MinionStats(base, level = 1)
        forwards.contribute(MinionStat.SPEED_TICKS, UUID.randomUUID(), -100)
        forwards.contribute(MinionStat.SPEED_TICKS, UUID.randomUUID(), 70)

        val backwards = MinionStats(base, level = 1)
        backwards.contribute(MinionStat.SPEED_TICKS, UUID.randomUUID(), 70)
        backwards.contribute(MinionStat.SPEED_TICKS, UUID.randomUUID(), -100)

        assertEquals(10, forwards.speedTicks)
        assertEquals(forwards.speedTicks, backwards.speedTicks)
    }

    @Test
    @DisplayName("cycle ticks are speed plus efficiency, never below one")
    fun cycleTicksSpeedPlusEfficiency() {
        val stats = MinionStats(base, level = 1)

        assertEquals(50, stats.cycleTicks)
    }

    @Test
    @DisplayName("clearing removes every contribution")
    fun clearingRemovesEvery() {
        val stats = MinionStats(base, level = 1)
        stats.contribute(MinionStat.RADIUS, UUID.randomUUID(), 5)
        stats.contribute(MinionStat.SPEED_TICKS, UUID.randomUUID(), -20)

        stats.clearContributions()

        assertEquals(2, stats.radius)
        assertEquals(40, stats.speedTicks)
    }

    @Test
    @DisplayName("rebasing swaps the base and keeps contributions")
    fun rebasingSwapsBaseKeeps() {
        val stats = MinionStats(base, level = 1)
        stats.contribute(MinionStat.RADIUS, UUID.randomUUID(), 3)

        stats.rebase(base.copy(radius = "4", speedTicks = "20"), level = 1)

        assertEquals(7, stats.radius)
        assertEquals(20, stats.speedTicks)
    }
}
