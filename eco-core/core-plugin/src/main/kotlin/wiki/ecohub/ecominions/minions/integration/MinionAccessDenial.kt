package wiki.ecohub.ecominions.minions.integration

import org.bukkit.entity.Player
import wiki.ecohub.ecominions.api.island.IslandPrivilege
import wiki.ecohub.ecominions.core.islands.MinionAccess
import wiki.ecohub.ecominions.core.text.Messages
import wiki.ecohub.ecominions.minions.service.Minion

/** @return The message telling [player] why they cannot use [minion]. */
fun Messages.useDenial(access: MinionAccess, player: Player, minion: Minion): String =
    if (access.deniedByIsland(player, minion, IslandPrivilege.USE)) {
        line("messages.no-island-permission")
    } else {
        line("messages.not-owner")
    }
