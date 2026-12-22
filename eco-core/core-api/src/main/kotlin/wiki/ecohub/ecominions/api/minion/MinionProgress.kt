package wiki.ecohub.ecominions.api.minion

/** How far a minion has come: its level, XP and purchased upgrades. */
interface MinionProgress {
    /**
     * The minion's level.
     *
     * XP-driven when the type is levellable; otherwise the sum of purchased
     * upgrade tiers, plus one.
     */
    val level: Int

    /** XP banked toward the next level. Always zero for a type that cannot level. */
    val xp: Double

    /** Purchased upgrade tiers, keyed by upgrade id. */
    val upgradeLevels: Map<String, Int>

    /** Ids of the owned upgrades switched off in the upgrade menu. They keep their tier but do nothing. */
    val disabledUpgrades: Set<String>
}
