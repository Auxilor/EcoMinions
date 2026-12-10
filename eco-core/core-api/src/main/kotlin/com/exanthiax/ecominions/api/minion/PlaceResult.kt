package com.exanthiax.ecominions.api.minion

/** What an attempt to place a minion did. */
data class PlaceResult(
    /**
     * What happened.
     */
    val status: Status,
    /** The placed minion, or null unless [status] is [Status.PLACED]. */
    val minion: Minion?,
    /**
     * The limit that was hit, or 0 unless [status] is one of the `*_LIMIT_REACHED` statuses:
     * the owner's limit, the island's, the owner's limit for the type, or for the minion.
     */
    val limit: Int
) {
    /**
     * The outcome of a place attempt.
     */
    enum class Status {
        /**
         * The minion was placed.
         */
        PLACED,
        /**
         * Minions are disabled in the target world.
         */
        WORLD_DISABLED,
        /**
         * The owner has as many minions as they may.
         */
        LIMIT_REACHED,

        /** The island the minion would stand on holds as many minions as it may. */
        ISLAND_LIMIT_REACHED,

        /** The owner has as many minions of this [MinionType] as they may. */
        TYPE_LIMIT_REACHED,

        /** The owner has as many of this minion as they may. */
        MINION_LIMIT_REACHED,

        /** The player lacks the island privilege to place a minion there. */
        NO_ISLAND_PERMISSION,

        /** The player cannot build where the minion would stand. */
        PROTECTED,

        /** The item given to place from does not carry a minion. */
        INVALID_ITEM,
        /**
         * A listener cancelled the placement.
         */
        CANCELLED
    }

    /**
     * Whether the minion was placed.
     */
    val isSuccess: Boolean
        get() = status == Status.PLACED
}
