package wiki.ecohub.ecominions.minions.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class OfflineProgressTest {

    // 50 ticks per cycle, so 2500ms of wall clock per unfuelled cycle.
    private val stats = MinionStats(
        MinionDefinition.BaseStats(
            speedTicks = "40",
            efficiencyTicks = "10",
            radius = "2",
            storageSlots = "1",
            maxStorageSlots = "54",
            hardSlotCap = 54,
            regenDelayTicks = "60"
        ),
        level = 1
    )

    // A doubled-speed fuel: 20 speed ticks + 10 efficiency = 30, so 1500ms per cycle.
    private val fueledCycleTicks = 30

    private fun simulate(
        elapsedMillis: Long,
        efficiency: Double = 1.0,
        fuelRemainingMillis: Long = 0L,
        stopAfter: Int = Int.MAX_VALUE
    ): OfflineProgress.Result {
        var run = 0
        return OfflineProgress.simulate(
            OfflineProgress.IdleWindow(
                elapsedMillis = elapsedMillis,
                efficiency = efficiency,
                stats = stats,
                fuelRemainingMillis = fuelRemainingMillis,
                fueledCycleTicks = fueledCycleTicks
            )
        ) {
            run++
            run <= stopAfter
        }
    }

    @Test
    @DisplayName("unfuelled full efficiency credits one cycle per cycle length")
    fun unfuelledFullEfficiencyCredits() {
        assertEquals(4, simulate(elapsedMillis = 10_000).cycles)
    }

    @Test
    @DisplayName("reduced efficiency credits proportionally fewer cycles")
    fun reducedEfficiencyCredits() {
        assertEquals(2, simulate(elapsedMillis = 10_000, efficiency = 0.5).cycles)
    }

    @Test
    @DisplayName("partial cycles are not credited")
    fun partialCyclesNotCredited() {
        assertEquals(0, simulate(elapsedMillis = 2_499).cycles)
    }

    @Test
    @DisplayName("a clock that went backwards credits nothing")
    fun clockWentBackwardsCredits() {
        assertEquals(0, simulate(elapsedMillis = -5_000).cycles)
    }

    @Test
    @DisplayName("disabling efficiency credits nothing")
    fun disablingEfficiencyCredits() {
        assertEquals(0, simulate(elapsedMillis = 10_000, efficiency = 0.0).cycles)
    }

    // 6000ms of window, 1500ms per fuelled cycle, 6000ms of fuel.
    @Test
    @DisplayName("fuel covering the whole window runs every cycle at the fuelled rate")
    fun fuelCoveringWholeWindowRuns() {
        val result = simulate(elapsedMillis = 6_000, fuelRemainingMillis = 6_000)

        assertEquals(4, result.cycles)
        assertEquals(6_000L, result.fuelMillisConsumed)
    }

    // 3000ms of fuel buys two 1500ms cycles, then 4000ms of window remains
    // at 2500ms per cycle, buying one more with 1500ms left over.
    @Test
    @DisplayName("fuel running out mid window falls back to the base rate")
    fun fuelRunningOutMidWindowFalls() {
        val result = simulate(elapsedMillis = 7_000, fuelRemainingMillis = 3_000)

        assertEquals(3, result.cycles)
        assertEquals(3_000L, result.fuelMillisConsumed)
    }

    @Test
    @DisplayName("fuel outlasting the window is only partly consumed")
    fun fuelOutlastingWindowOnlyPartly() {
        val result = simulate(elapsedMillis = 3_000, fuelRemainingMillis = 60_000)

        assertEquals(2, result.cycles)
        assertEquals(3_000L, result.fuelMillisConsumed)
    }

    // Storage fills after one cycle; only that cycle's fuel is consumed.
    @Test
    @DisplayName("stopping early leaves the remaining fuel unspent")
    fun stoppingEarlyLeavesRemaining() {
        val result = simulate(elapsedMillis = 60_000, fuelRemainingMillis = 60_000, stopAfter = 1)

        assertEquals(1, result.cycles)
        assertEquals(1_500L, result.fuelMillisConsumed)
    }

    @Test
    @DisplayName("an implausibly long absence is capped rather than walked forever")
    fun implausiblyLongAbsenceCapped() {
        val result = OfflineProgress.simulate(
            OfflineProgress.IdleWindow(
                elapsedMillis = Long.MAX_VALUE / 2,
                efficiency = 1.0,
                stats = stats,
                fuelRemainingMillis = 0L,
                fueledCycleTicks = fueledCycleTicks
            )
        ) { true }

        assertEquals(OfflineProgress.MAX_SIMULATED_CYCLES, result.cycles)
    }
}
