package wiki.ecohub.ecominions.api.ext

import wiki.ecohub.ecominions.api.EcoMinionsApi
import wiki.ecohub.ecominions.api.minion.DestroyCause
import wiki.ecohub.ecominions.api.minion.Minion
import wiki.ecohub.ecominions.api.minion.MinionStorage

/** A handle on this minion's storage. */
val Minion.storage: MinionStorage
    get() = EcoMinionsApi.get().minions().storage(this)

/** @return Whether this minion was removed. */
fun Minion.destroy(cause: DestroyCause = DestroyCause.API): Boolean =
    EcoMinionsApi.get().placement().destroy(this, cause)
