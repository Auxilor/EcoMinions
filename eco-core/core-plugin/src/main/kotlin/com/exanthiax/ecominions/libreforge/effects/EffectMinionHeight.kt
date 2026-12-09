package com.exanthiax.ecominions.libreforge.effects

import com.exanthiax.ecominions.minions.model.MinionStat
import wiki.ecohub.config.ArgType
import wiki.ecohub.config.arguments

object EffectMinionHeight : MinionStatEffect(
    id = "minion_height",
    stat = MinionStat.HEIGHT,
    argument = "blocks"
) {
    override val description = "Raises the height of a minion's work area."
    override val categories = setOf("minion")
    override val additionalInfo = listOf(
        "Only works on minions: in a minion type's effects or an upgrade's effects. Anywhere else it does nothing.",
        "Permanent, so it needs no triggers. It stacks with every other effect on the same stat."
    )
    override val arguments = arguments {
        require(
            name = "blocks",
            message = "You must specify blocks!",
            description = "How many blocks to add to the height.",
            type = ArgType.EXPRESSION,
            example = "%tier_value%"
        )
    }
}
