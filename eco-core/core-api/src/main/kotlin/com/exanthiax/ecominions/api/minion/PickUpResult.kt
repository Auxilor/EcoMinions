package com.exanthiax.ecominions.api.minion

import org.bukkit.inventory.ItemStack

/** What an attempt to pick a minion up did. */
data class PickUpResult(
    /**
     * What happened.
     */
    val status: Status,
    /** The item given to the player, or null unless [status] is [Status.PICKED_UP]. */
    val item: ItemStack?
) {
    /**
     * The outcome of a pickup attempt.
     */
    enum class Status {
        /**
         * The minion was picked up and its item given.
         */
        PICKED_UP,
        /**
         * The player does not own the minion.
         */
        NOT_OWNER,

        /** The player lacks the island privilege to pick the minion up. */
        NO_ISLAND_PERMISSION,
        /**
         * A listener cancelled the pickup.
         */
        CANCELLED
    }

    /**
     * Whether the minion was picked up.
     */
    val isSuccess: Boolean
        get() = status == Status.PICKED_UP
}
