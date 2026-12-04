package com.exanthiax.ecominions.commands

import org.bukkit.entity.Player
import wiki.ecohub.core.command.EcoCommand
import wiki.ecohub.core.command.command
import wiki.ecohub.core.command.reloadSubcommand
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.ui.text.StringUtils

private const val CONSOLE_USAGE = "&eEcoMinions &7- give, reload, remove, info, open"

/** `/minions` - opens the type browser, or lists subcommands from the console. */
internal fun EcoPlugin.minionsCommand(
    services: CommandServices,
    minionTypeCount: () -> Int
): EcoCommand = command(name = "minions", permission = "ecominions.command.minions") {
    reloadSubcommand("ecominions.command.reload", "count" to minionTypeCount)
    openCommand(services.typeSelect)
    giveCommand(services.minions, services.items, services.messages)
    removeCommand(services.minions, services.placement, services.messages)
    infoCommand(services.minions, services.messages)

    executes {
        val player = sender as? Player

        if (player != null) {
            services.typeSelect.open(player)
        } else {
            sender.sendMessage(StringUtils.format(CONSOLE_USAGE))
        }
    }
}
