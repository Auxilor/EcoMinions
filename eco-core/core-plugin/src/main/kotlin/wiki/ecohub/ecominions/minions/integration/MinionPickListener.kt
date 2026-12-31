package wiki.ecohub.ecominions.minions.integration

import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryCreativeEvent
import wiki.ecohub.ecominions.minions.service.MinionService

/**
 * Stops creative pick-block on a minion handing out a plain armor stand.
 *
 * Spigot (and Paper before 1.21.4) has no pick event, so this catches the
 * resulting creative slot update instead. Newer Paper and its forks are handled
 * by [PaperMinionPickListener].
 */
class MinionPickListener(
    private val minions: MinionService
) : Listener {

    @EventHandler(ignoreCancelled = true)
    fun onCreativePick(event: InventoryCreativeEvent) {
        val player = (event.whoClicked as? Player)?.takeIf { event.cursor.type == Material.ARMOR_STAND }
        val stand = player?.targetedArmorStand(PICK_RANGE)
        if (stand != null && minions.live.getByEntity(stand) != null) {
            event.isCancelled = true
        }
    }

    private companion object {
        const val PICK_RANGE = 6.0
    }
}
