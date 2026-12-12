package com.exanthiax.ecominions.islands

import com.exanthiax.ecominions.islands.providers.BentoBoxIslandProvider
import com.exanthiax.ecominions.islands.providers.IridiumSkyblockIslandProvider
import com.exanthiax.ecominions.islands.providers.LandsIslandProvider
import com.exanthiax.ecominions.islands.providers.SuperiorSkyblockIslandProvider
import org.bukkit.Bukkit
import org.bukkit.plugin.Plugin

/**
 * Hooks the island and land plugins into [registry]: privileges and providers that must exist
 * before those plugins enable go in [load], the rest in [enable].
 */
class IslandIntegrations(
    private val plugin: Plugin,
    private val registry: IslandRegistry,
    private val warn: (String) -> Unit,
    private val privilegesEnabled: () -> Boolean
) {
    private var superiorSkyblockPrivilegesRegistered = false
    private var landsProvider: LandsIslandProvider? = null

    fun load() {
        if (Bukkit.getPluginManager().getPlugin(SUPERIOR_SKYBLOCK) != null) {
            runCatching { SuperiorSkyblockIslandProvider.registerPrivileges() }
                .onSuccess { superiorSkyblockPrivilegesRegistered = true }
                .onFailure { disabled("SuperiorSkyblock2", it) }
        }
        if (Bukkit.getPluginManager().getPlugin(LANDS) != null) {
            runCatching { landsProvider = LandsIslandProvider.create(plugin, warn) }
                .onFailure { disabled("Lands", it) }
        }
    }

    fun enable() {
        if (superiorSkyblockPrivilegesRegistered && Bukkit.getPluginManager().isPluginEnabled(SUPERIOR_SKYBLOCK)) {
            runCatching {
                registry.register(SuperiorSkyblockIslandProvider(warn, privilegesEnabled))
                SuperiorSkyblockIslandProvider.listenForNewIslands(plugin, privilegesEnabled)
            }.onFailure { disabled("SuperiorSkyblock2", it) }
        }
        if (Bukkit.getPluginManager().isPluginEnabled(BENTO_BOX)) {
            runCatching {
                registry.register(BentoBoxIslandProvider(warn).also(BentoBoxIslandProvider::register))
            }.onFailure { disabled("BentoBox", it) }
        }
        if (Bukkit.getPluginManager().isPluginEnabled(IRIDIUM_SKYBLOCK)) {
            runCatching {
                registry.register(IridiumSkyblockIslandProvider(warn).also(IridiumSkyblockIslandProvider::register))
            }.onFailure { disabled("IridiumSkyblock", it) }
        }
        landsProvider?.takeIf { Bukkit.getPluginManager().isPluginEnabled(LANDS) }?.let { provider ->
            runCatching {
                registry.register(provider)
                provider.listenForNewLands(plugin)
            }.onFailure { disabled("Lands", it) }
        }
    }

    private fun disabled(integration: String, error: Throwable) {
        warn("$integration support disabled: ${error.message ?: "null"}")
    }

    private companion object {
        const val SUPERIOR_SKYBLOCK = "SuperiorSkyblock2"
        const val BENTO_BOX = "BentoBox"
        const val IRIDIUM_SKYBLOCK = "IridiumSkyblock"
        const val LANDS = "Lands"
    }
}
