package wiki.ecohub.ecominions.core.api

import wiki.ecohub.ecominions.api.minion.MinionActionsManager
import wiki.ecohub.ecominions.api.minion.MinionItemsManager
import wiki.ecohub.ecominions.api.minion.MinionLimitsManager
import wiki.ecohub.ecominions.api.minion.MinionPlacementManager
import wiki.ecohub.ecominions.api.minion.MinionsManager

/** The managers over placed minions, grouped so [EcoMinionsServices] stays small. */
class MinionManagers(
    val minions: MinionsManager,
    val limits: MinionLimitsManager,
    val items: MinionItemsManager,
    val placement: MinionPlacementManager,
    val actions: MinionActionsManager
)
