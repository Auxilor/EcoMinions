package wiki.ecohub.ecominions.minions.service

import wiki.ecohub.ecominions.api.minion.Minion as ApiMinion
import wiki.ecohub.ecominions.api.minion.MinionDefinition as ApiMinionDefinition
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.game.entity.isReachableOrWarn

/** Turns the API's minions and types back into the loaded ones the services work on. */
class MinionResolver(private val minions: MinionService) {
    /** @throws IllegalArgumentException If [minion] is not loaded. */
    fun minion(minion: ApiMinion): Minion =
        minions.live.getByUuid(minion.uuid)
            ?: throw IllegalArgumentException("Minion ${minion.uuid} is not loaded")

    /** As [minion], logging once on Folia if the caller is not on the minion's region. */
    fun changing(minion: ApiMinion): Minion =
        minion(minion).also { it.entity.isReachableOrWarn(CHANGING) }

    /** @throws IllegalArgumentException If no loaded type has [type]'s id. */
    fun definition(type: ApiMinionDefinition): MinionDefinition =
        minions.types.find(type.id)
            ?: throw IllegalArgumentException("Unknown minion: ${type.id}")

    companion object {
        const val CHANGING = "Changing a minion through the EcoMinions API"
    }
}
