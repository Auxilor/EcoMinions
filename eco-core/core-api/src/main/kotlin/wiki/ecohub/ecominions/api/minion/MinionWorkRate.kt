package wiki.ecohub.ecominions.api.minion

/** How fast and how far a minion works, with upgrades and effects applied. */
interface MinionWorkRate {
    /** Ticks between mining actions, with upgrades and effects applied but not fuel. */
    val speedTicks: Int

    /** Ticks a single break takes, with upgrades and effects applied. */
    val efficiencyTicks: Int

    /** How far out from itself the minion works, in blocks. */
    val radius: Int

    /** How many blocks tall the minion's work area is. */
    val height: Int

    /** Ticks a broken block takes to grow back. */
    val regenDelayTicks: Int
}
