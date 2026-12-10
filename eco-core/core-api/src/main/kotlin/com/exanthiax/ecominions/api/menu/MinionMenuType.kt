package com.exanthiax.ecominions.api.menu

/** Which minion menu an open or close event is about. */
enum class MinionMenuType {
    /**
     * The minion's main menu.
     */
    MAIN,
    /**
     * The list of upgrades a minion can buy.
     */
    UPGRADE_LIST,
    /**
     * A single upgrade's tier menu.
     */
    UPGRADE,
    /**
     * The menu for choosing how to pay for an upgrade tier.
     */
    COST_SELECT
}
