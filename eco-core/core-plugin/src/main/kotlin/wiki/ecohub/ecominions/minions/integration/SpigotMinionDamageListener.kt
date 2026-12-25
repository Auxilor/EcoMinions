package wiki.ecohub.ecominions.minions.integration

import org.bukkit.entity.ArmorStand
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.EntityDamageEvent.DamageCause
import wiki.ecohub.core.plugin.startup.Prerequisite
import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.minions.model.MinionSettings
import wiki.ecohub.ecominions.minions.service.MinionService

/**
 * Keeps minions from being damaged on Spigot, where their stand is not made invulnerable so that hitting it still
 * fires an event. Only register when [isNeeded].
 */
class SpigotMinionDamageListener(
    private val minions: MinionService,
    private val settings: SettingsHolder<MinionSettings>
) : Listener {
    @EventHandler(ignoreCancelled = true)
    fun onDamage(event: EntityDamageEvent) {
        val stand = event.entity as? ArmorStand ?: return
        val canProtect = settings.value.invulnerable && event.cause !in UNSTOPPABLE_CAUSES

        if (canProtect && minions.live.getByEntity(stand) != null) {
            event.isCancelled = true
        }
    }

    companion object {
        private val UNSTOPPABLE_CAUSES = setOf(DamageCause.KILL, DamageCause.VOID)

        val isNeeded: Boolean
            get() = !Prerequisite.HAS_PAPER.isMet
    }
}
