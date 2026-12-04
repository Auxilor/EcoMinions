package com.exanthiax.ecominions.core.api

import com.exanthiax.ecominions.api.minion.MinionActionsManager
import com.exanthiax.ecominions.api.minion.MinionItemsManager
import com.exanthiax.ecominions.api.minion.MinionLimitsManager
import com.exanthiax.ecominions.api.minion.MinionPlacementManager
import com.exanthiax.ecominions.api.minion.MinionsManager

/** The managers over placed minions, grouped so [EcoMinionsServices] stays small. */
class MinionManagers(
    val minions: MinionsManager,
    val limits: MinionLimitsManager,
    val items: MinionItemsManager,
    val placement: MinionPlacementManager,
    val actions: MinionActionsManager
)
