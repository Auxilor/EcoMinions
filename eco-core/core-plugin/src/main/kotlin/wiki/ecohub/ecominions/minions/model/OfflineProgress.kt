package wiki.ecohub.ecominions.minions.model

/**
 * How much a minion is credited with mining while it was idle.
 *
 * A minion is idle whenever its owner is offline or its chunk is unloaded. The
 * window is walked one cycle at a time rather than divided, because fuel is
 * consumed by the walk and a fuelled cycle is shorter than an unfuelled one.
 */
object OfflineProgress {

    private const val MILLIS_PER_TICK = 50L

    /**
     * Ceiling on how many cycles one walk may credit.
     *
     * The walk is O(cycles), so an absurd elapsed time - a clock jump, a world
     * restored from an old backup - must not be allowed to stall the tick that
     * triggered it. A minion's storage fills long before this in practice.
     */
    const val MAX_SIMULATED_CYCLES = 1_000_000

    /**
     * @property cycles How many mine cycles to credit.
     * @property fuelMillisConsumed How much of the remaining fuel the walk burned.
     */
    data class Result(
        val cycles: Int,
        val fuelMillisConsumed: Long
    )

    /**
     * The time a minion was idle for, and how fast it would have worked.
     *
     * @property elapsedMillis Wall-clock time the minion was idle for.
     * @property efficiency Fraction of the live rate credited while idle; 1.0 is parity.
     * @property stats The minion's stats, for its cycle length without fuel.
     * @property fuelRemainingMillis Fuel left when the minion went idle; 0 for none.
     * @property fueledCycleTicks Cycle length in ticks while that fuel burns.
     */
    data class IdleWindow(
        val elapsedMillis: Long,
        val efficiency: Double,
        val stats: MinionStats,
        val fuelRemainingMillis: Long,
        val fueledCycleTicks: Int
    )

    /**
     * Walks [window], calling [onCycle] once per credited cycle.
     *
     * [onCycle] returns false to stop early, which is how a full storage ends the
     * walk without spending the fuel the remaining cycles would have used.
     *
     * @param window The idle time to walk.
     * @param onCycle Credits one cycle; false stops the walk.
     */
    fun simulate(window: IdleWindow, onCycle: () -> Boolean): Result {
        if (window.elapsedMillis <= 0 || window.efficiency <= 0.0) {
            return Result(0, 0L)
        }

        var budget = (window.elapsedMillis * window.efficiency).toLong()
        val baseCycleMillis = (window.stats.cycleTicks * MILLIS_PER_TICK).coerceAtLeast(1L)
        val fueledCycleMillis = (window.fueledCycleTicks * MILLIS_PER_TICK).coerceAtLeast(1L)

        var cycles = 0
        var fuelUsed = 0L

        while (cycles < MAX_SIMULATED_CYCLES) {
            val fuelLeft = window.fuelRemainingMillis - fuelUsed
            val cycleMillis = if (fuelLeft > 0) fueledCycleMillis else baseCycleMillis

            if (cycleMillis > budget || !onCycle()) {
                break
            }

            budget -= cycleMillis
            cycles++
            if (fuelLeft > 0) {
                fuelUsed += minOf(a = cycleMillis, b = fuelLeft)
            }
        }

        return Result(cycles, fuelUsed)
    }
}
