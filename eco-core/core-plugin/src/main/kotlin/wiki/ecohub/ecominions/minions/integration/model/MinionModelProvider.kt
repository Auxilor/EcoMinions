package wiki.ecohub.ecominions.minions.integration.model

import org.bukkit.entity.ArmorStand
import wiki.ecohub.ecominions.minions.model.MinionModel

/** Attaches and animates models from one model plugin. */
interface MinionModelProvider {
    val provider: MinionModel.Provider

    /** @return If [stand] now carries the model [id], whether it was just added or already there. */
    fun attach(stand: ArmorStand, id: String): Boolean

    fun play(stand: ArmorStand, animation: String)

    fun stop(stand: ArmorStand, animation: String)
}
