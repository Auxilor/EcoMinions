package wiki.ecohub.ecominions.commands

import wiki.ecohub.ecominions.core.placeholders.TemplateContext
import wiki.ecohub.ecominions.core.text.Messages
import wiki.ecohub.ecominions.minions.integration.MinionPlaceholders
import wiki.ecohub.ecominions.minions.integration.targetedArmorStand
import wiki.ecohub.ecominions.minions.service.MinionService
import org.bukkit.command.CommandSender
import wiki.ecohub.core.command.CommandBuilder

private const val TARGET_RANGE = 8.0

/** `/minions info` - reports on the minion the sender is looking at. */
internal fun CommandBuilder<CommandSender>.infoCommand(
    minions: MinionService,
    messages: Messages
) = playerSubcommand(name = "info", permission = "ecominions.command.info") {
    executes {
        val minion = sender.targetedArmorStand(TARGET_RANGE)?.let { minions.getByEntity(it) } ?: reject {
            it.sendMessage(messages.line("messages.info-no-target"))
        }

        val context = TemplateContext.of(MinionPlaceholders.MINION to minion)
        sender.sendMessage(messages.line("messages.info-header", context))
        for (line in messages.lines("gui.main.info.lore", context)) {
            sender.sendMessage(line)
        }
    }
}
