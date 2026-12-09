package com.exanthiax.ecominions.core.islands

import com.exanthiax.ecominions.core.islands.providers.BentoBoxIslandProvider
import com.exanthiax.ecominions.core.islands.providers.IridiumSkyblockIslandProvider
import com.exanthiax.ecominions.core.islands.providers.LandsIslandProvider
import com.exanthiax.ecominions.core.islands.providers.SuperiorSkyblockIslandProvider
import org.bukkit.Bukkit
import wiki.ecohub.core.plugin.EcoPlugin

/**
 * Hooks the built-in island providers into [IslandRegistry].
 *
 * Each hook is optional: a missing plugin is skipped, and one that fails is
 * logged and skipped so the others still register.
 */
class IslandProviderRegistrar(
    private val plugin: EcoPlugin,
    private val registry: IslandRegistry,
    private val privilegesEnabled: () -> Boolean
) {
    private var superiorSkyblockPrivilegesRegistered = false
    private var landsProvider: LandsIslandProvider? = null

    /** Registers what must exist before the island plugins enable. Runs on load. */
    fun prepare() {
        if (Bukkit.getPluginManager().getPlugin(SUPERIOR_SKYBLOCK) != null) {
            runCatching { SuperiorSkyblockIslandProvider.registerPrivileges() }
                .onSuccess { superiorSkyblockPrivilegesRegistered = true }
                .onFailure { plugin.logger.warning("SuperiorSkyblock2 support disabled: ${it.message.orEmpty()}") }
        }
        if (Bukkit.getPluginManager().getPlugin(LANDS) != null) {
            runCatching { landsProvider = LandsIslandProvider.create(plugin, plugin.logger::warning) }
                .onFailure { plugin.logger.warning("Lands support disabled: ${it.message.orEmpty()}") }
        }
    }

    /** Registers a provider for every enabled island plugin. Runs on enable. */
    fun registerAll() {
        val pluginManager = Bukkit.getPluginManager()
        if (superiorSkyblockPrivilegesRegistered && pluginManager.isPluginEnabled(SUPERIOR_SKYBLOCK)) {
            runCatching {
                registry.register(SuperiorSkyblockIslandProvider(plugin.logger::warning, privilegesEnabled))
                SuperiorSkyblockIslandProvider.listenForNewIslands(plugin, privilegesEnabled)
            }.onFailure { plugin.logger.warning("SuperiorSkyblock2 support disabled: ${it.message.orEmpty()}") }
        }
        if (pluginManager.isPluginEnabled(BENTO_BOX)) {
            runCatching {
                registry.register(BentoBoxIslandProvider(plugin.logger::warning).also(BentoBoxIslandProvider::register))
            }.onFailure { plugin.logger.warning("BentoBox support disabled: ${it.message.orEmpty()}") }
        }
        if (pluginManager.isPluginEnabled(IRIDIUM_SKYBLOCK)) {
            runCatching {
                registry.register(
                    IridiumSkyblockIslandProvider(plugin.logger::warning).also(IridiumSkyblockIslandProvider::register)
                )
            }.onFailure { plugin.logger.warning("IridiumSkyblock support disabled: ${it.message.orEmpty()}") }
        }
        landsProvider?.takeIf { pluginManager.isPluginEnabled(LANDS) }?.let { provider ->
            runCatching {
                registry.register(provider)
                provider.listenForNewLands(plugin)
            }.onFailure { plugin.logger.warning("Lands support disabled: ${it.message.orEmpty()}") }
        }
    }

    private companion object {
        const val SUPERIOR_SKYBLOCK = "SuperiorSkyblock2"
        const val BENTO_BOX = "BentoBox"
        const val IRIDIUM_SKYBLOCK = "IridiumSkyblock"
        const val LANDS = "Lands"
    }
}
