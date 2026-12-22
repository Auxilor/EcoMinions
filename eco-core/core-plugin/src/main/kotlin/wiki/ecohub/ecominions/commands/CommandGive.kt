package wiki.ecohub.ecominions.commands

import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.ecominions.core.placeholders.TemplateContext
import wiki.ecohub.ecominions.core.text.Messages
import wiki.ecohub.ecominions.minions.service.MinionItemService
import wiki.ecohub.ecominions.minions.service.MinionService
import wiki.ecohub.game.entity.runOwned

private const val USAGE = "&cUsage: /minions give <player> <type>"

/**
 * `/minions give <player> <type>`. Minions are always given at level one.
 *
 * The item goes into the target's inventory on the target's own region, which the
 * console never runs on under Folia.
 */
internal fun CommandBuilder<CommandSender>.giveCommand(
    minions: MinionService,
    items: MinionItemService,
    messages: Messages
) = subcommand(name = "give", permission = "ecominions.command.give") {
    executes {
        if (args.size < 2) {
            reject(USAGE)
        }

        val target = Bukkit.getPlayer(args[0]) ?: reject {
            it.sendMessage(messages.line("messages.no-such-player", TemplateContext.from("name" to args[0])))
        }

        val type = minions.types.find(args[1].lowercase()) ?: reject {
            it.sendMessage(messages.line("messages.no-such-type", TemplateContext.from("id" to args[1])))
        }

        target.runOwned(plugin) {
            if (items.give(target, type, 1, 1) > 0) {
                sender.sendMessage(
                    messages.line(
                        "messages.give-success",
                        TemplateContext.from(
                            "player" to target.name,
                            "type" to type.name
                        )
                    )
                )
            }
        }
    }

    completes {
        when (args.size) {
            1 -> playerNames()
            2 -> minions.types.all().map { it.id }
            else -> emptyList()
        }
    }
}
