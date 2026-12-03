package com.exanthiax.ecominions.commands

import com.exanthiax.ecominions.minions.ui.TypeSelectMenu
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import wiki.ecohub.core.command.CommandBuilder

/** `/minions open` - the type browser. */
internal fun CommandBuilder<CommandSender>.openCommand(
    typeSelect: TypeSelectMenu
) = subcommand(name = "open", permission = "ecominions.command.open") {
    executes {
        (sender as? Player)?.let { typeSelect.open(it) }
    }
}
