package wiki.ecohub.ecominions.minions.integration

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent
import org.bukkit.entity.ArmorStand
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import wiki.ecohub.core.plugin.startup.Prerequisite
import wiki.ecohub.ecominions.minions.service.MinionService

/**
 * Opens a minion when it is hit. An invulnerable stand never fires a damage event, so
 * this listens before the attack lands. Spigot never loads [PrePlayerAttackEntityEvent];
 * only register when [isSupported].
 */
class PaperMinionAttackListener(
    private val minions: MinionService,
    private val placementListener: MinionPlacementListener
) : Listener {

    @EventHandler(ignoreCancelled = true)
    fun onAttack(event: PrePlayerAttackEntityEvent) {
        val stand = event.attacked as? ArmorStand ?: return
        val minion = minions.live.getByEntity(stand) ?: return

        event.isCancelled = true
        placementListener.openIfAllowed(event.player, minion)
    }

    companion object {
        val isSupported: Boolean
            get() = Prerequisite.HAS_PAPER.isMet
    }
}
