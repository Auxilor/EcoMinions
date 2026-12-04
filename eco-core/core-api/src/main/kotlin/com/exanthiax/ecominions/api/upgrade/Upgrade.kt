package com.exanthiax.ecominions.api.upgrade

/** A purchasable minion upgrade, e.g. `speed` or `capacity`. */
interface Upgrade {
    /** Config file name, without extension. */
    val id: String

    /** Formatted display name. */
    val name: String

    /** Highest tier defined in config. */
    val maxTier: Int

    /** Whether an owned tier can be switched off and on again in the upgrade menu. */
    val isToggleable: Boolean
}
