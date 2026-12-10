package com.exanthiax.ecominions.api

import com.exanthiax.ecominions.api.fuel.FuelsManager
import com.exanthiax.ecominions.api.island.IslandsManager
import com.exanthiax.ecominions.api.menu.MenusManager
import com.exanthiax.ecominions.api.minion.MinionActionsManager
import com.exanthiax.ecominions.api.minion.MinionItemsManager
import com.exanthiax.ecominions.api.minion.MinionLimitsManager
import com.exanthiax.ecominions.api.minion.MinionPlacementManager
import com.exanthiax.ecominions.api.minion.MinionsManager
import com.exanthiax.ecominions.api.upgrade.UpgradesManager
import org.bukkit.Bukkit

/**
 * Entry point of the EcoMinions API.
 *
 * Obtain an instance with [EcoMinionsApi.instance] or [EcoMinionsApi.get]. The
 * implementation is registered with Bukkit's services manager when the plugin
 * enables, so calls made before that point will throw.
 */
interface EcoMinionsApi {
    /**
     * Gets the manager for placed minions and configured minion types.
     *
     * @return The minions manager.
     */
    fun minions(): MinionsManager

    /**
     * Gets the manager for placement limits.
     *
     * @return The limits manager.
     */
    fun limits(): MinionLimitsManager

    /**
     * Gets the manager for placeable minion items.
     *
     * @return The items manager.
     */
    fun items(): MinionItemsManager

    /**
     * Gets the manager for placing, picking up and removing minions.
     *
     * @return The placement manager.
     */
    fun placement(): MinionPlacementManager

    /**
     * Gets the manager for actions on placed minions.
     *
     * @return The actions manager.
     */
    fun actions(): MinionActionsManager

    /**
     * Gets the manager for upgrades.
     *
     * @return The upgrades manager.
     */
    fun upgrades(): UpgradesManager

    /**
     * Gets the manager for fuels.
     *
     * @return The fuels manager.
     */
    fun fuels(): FuelsManager

    /**
     * Gets the manager that opens EcoMinions menus.
     *
     * @return The menus manager.
     */
    fun menus(): MenusManager

    /** The island providers minions consult for island privileges and limits. */
    fun islands(): IslandsManager

    /**
     * Static access to the registered API implementation.
     */
    companion object {
        /**
         * The registered API implementation.
         *
         * @throws IllegalStateException If EcoMinions is not enabled.
         */
        @JvmStatic
        val instance: EcoMinionsApi
            get() = get()

        /**
         * @return The registered API implementation.
         * @throws IllegalStateException If EcoMinions is not enabled.
         */
        @JvmStatic
        fun get(): EcoMinionsApi = getOrNull() ?: error("EcoMinions is not enabled")

        /** @return The registered API implementation, or null if EcoMinions is not enabled. */
        @JvmStatic
        fun getOrNull(): EcoMinionsApi? = Bukkit.getServicesManager()
            .getRegistration(EcoMinionsApi::class.java)
            ?.provider
    }
}
