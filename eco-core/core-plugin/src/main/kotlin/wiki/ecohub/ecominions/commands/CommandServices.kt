package wiki.ecohub.ecominions.commands

import wiki.ecohub.ecominions.core.text.Messages
import wiki.ecohub.ecominions.minions.service.MinionItemService
import wiki.ecohub.ecominions.minions.service.MinionService
import wiki.ecohub.ecominions.minions.service.PlacementService
import wiki.ecohub.ecominions.minions.ui.TypeSelectMenu

/** What the `/minions` subcommands call. */
class CommandServices(
    val typeSelect: TypeSelectMenu,
    val minions: MinionService,
    val items: MinionItemService,
    val placement: PlacementService,
    val messages: Messages
)
