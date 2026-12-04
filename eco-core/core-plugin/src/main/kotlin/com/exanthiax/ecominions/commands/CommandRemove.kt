package com.exanthiax.ecominions.commands

import com.exanthiax.ecominions.api.minion.DestroyCause
import com.exanthiax.ecominions.core.placeholders.TemplateContext
import com.exanthiax.ecominions.core.text.Messages
import com.exanthiax.ecominions.minions.service.Minion
import com.exanthiax.ecominions.minions.service.MinionService
import com.exanthiax.ecominions.minions.service.PlacementService
import org.bukkit.command.CommandSender
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.game.entity.player.findKnownPlayer
import wiki.ecohub.game.entity.runOwned
import java.util.concurrent.atomic.AtomicInteger

private const val USAGE = "&cUsage: /minions remove <player>"

/**
 * `/minions remove <player>` - deletes every minion a player owns.
 *
 * Each minion is removed on the region that owns its stand, and the count is
 * reported once the last of them is done.
 */
internal fun CommandBuilder<CommandSender>.removeCommand(
    minions: MinionService,
    placement: PlacementService,
    messages: Messages
) = subcommand(name = "remove", permission = "ecominions.command.remove") {
    executes {
        val targetName = args.firstOrNull() ?: reject(USAGE)
        val target = findKnownPlayer(targetName) ?: reject {
            it.sendMessage(messages.line("messages.no-such-player", TemplateContext.of("name" to targetName)))
        }

        val name = target.name ?: targetName
        val report = { count: Int ->
            sender.sendMessage(
                messages.line(
                    "messages.remove-success",
                    TemplateContext.of(
                        "player" to name,
                        "count" to count
                    )
                )
            )
        }

        val owned = minions.ownedMinions(target.uniqueId)
        minions.forgetPlaced(target.uniqueId, owned.map { it.uuid }.toSet())
        plugin.removeAll(owned, placement, report)
    }

    completes {
        if (args.size == 1) playerNames() else emptyList()
    }
}

private fun EcoPlugin.removeAll(owned: List<Minion>, placement: PlacementService, report: (Int) -> Unit) {
    if (owned.isEmpty()) {
        report(0)
        return
    }

    val removed = AtomicInteger()
    val pending = AtomicInteger(owned.size)
    val finish = {
        if (pending.decrementAndGet() == 0) {
            report(removed.get())
        }
    }

    for (minion in owned) {
        minion.entity.runOwned(this, onRetired = finish) {
            if (placement.destroy(minion, DestroyCause.COMMAND, false)) {
                removed.incrementAndGet()
            }
            finish()
        }
    }
}
