package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.core.config.SettingsHolder
import com.exanthiax.ecominions.minions.model.MinionSettings
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import wiki.ecohub.core.platform.highestNumericalPermission

/** How many minions a player may place. Admins bypass the limit. */
class PlacementLimits(
    private val settings: SettingsHolder<MinionSettings>
) {
    fun limitFor(player: OfflinePlayer): Int {
        val current = settings.value
        return when {
            !current.limitsEnabled || player is Player && player.hasPermission(ADMIN_PERMISSION) -> UNLIMITED
            !current.permissionOverrides || player !is Player -> current.defaultLimit
            else -> player.highestNumericalPermission(LIMIT_PREFIX, current.defaultLimit.toDouble())
                .toInt()
                .coerceAtLeast(current.defaultLimit)
        }
    }

    companion object {
        const val UNLIMITED = Int.MAX_VALUE
        private const val LIMIT_PREFIX = "ecominions.limit"
        private const val ADMIN_PERMISSION = "ecominions.admin"
    }
}
