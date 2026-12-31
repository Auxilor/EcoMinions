package wiki.ecohub.ecominions.effectssystem.triggers

import wiki.ecohub.rules.trigger.Trigger
import wiki.ecohub.rules.trigger.TriggerParameter

object TriggerMinionFuelExpire : Trigger("minion_fuel_expire") {
    override val description = "Fires on the tick a minion's fuel runs out."
    override val categories = setOf("minion")
    override val additionalInfo = listOf(
        "Fires for the minion, so use it in a minion type's effects, an upgrade's effects, or xp-gain-methods.",
        "Player effects there, like give_skill_xp or give_money, act on the owner while they are online.",
        "Only fires for an active minion. An idle minion's fuel is frozen, so it cannot expire while idle."
    )
    override val parameterDescriptions = mapOf(
        TriggerParameter.PLAYER to "The owning player, if they are online."
    )
    override val parameters = setOf(
        TriggerParameter.PLAYER,
        TriggerParameter.LOCATION
    )
}
