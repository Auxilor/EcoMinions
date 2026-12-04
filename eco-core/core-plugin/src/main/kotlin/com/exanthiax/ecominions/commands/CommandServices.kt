package com.exanthiax.ecominions.commands

import com.exanthiax.ecominions.core.text.Messages
import com.exanthiax.ecominions.minions.service.MinionItemService
import com.exanthiax.ecominions.minions.service.MinionService
import com.exanthiax.ecominions.minions.service.PlacementService
import com.exanthiax.ecominions.minions.ui.TypeSelectMenu

/** What the `/minions` subcommands call. */
class CommandServices(
    val typeSelect: TypeSelectMenu,
    val minions: MinionService,
    val items: MinionItemService,
    val placement: PlacementService,
    val messages: Messages
)
