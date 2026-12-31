package wiki.ecohub.ecominions.effectssystem.conditions

import wiki.ecohub.config.Config
import wiki.ecohub.core.registry.NoCompileData
import wiki.ecohub.ecominions.effectssystem.ownerPlayer
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.rules.condition.Condition
import wiki.ecohub.rules.holder.Dispatcher
import wiki.ecohub.rules.holder.ProvidedHolder
import wiki.ecohub.rules.holder.get

object ConditionMinionOwnerOnline : Condition<NoCompileData>("minion_owner_online") {
    override val description = "Passes when the minion's owner is online."
    override val categories = setOf("minion")
    override val additionalInfo = listOf(
        "Only works on minions. Anywhere else it never passes.",
        "Use it to guard effects that act on the player, as minions keep working while their owner is offline."
    )

    override fun isMet(
        dispatcher: Dispatcher<*>,
        config: Config,
        holder: ProvidedHolder,
        compileData: NoCompileData
    ): Boolean {
        val minion = dispatcher.get<Minion>() ?: return false
        return minion.ownerPlayer() != null
    }
}
