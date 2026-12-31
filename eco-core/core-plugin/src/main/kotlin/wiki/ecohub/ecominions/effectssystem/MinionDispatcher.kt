package wiki.ecohub.ecominions.effectssystem

import org.bukkit.Location
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.rules.holder.Dispatcher
import java.util.UUID

/**
 * A minion, as something eco can run effects on.
 *
 * Uses the minion's own uuid rather than the armor stand's, because that is what
 * survives pickup and re-placement - eco caches holders and active effects
 * against this, so it must be the identity the player thinks of as "their minion".
 */
@JvmInline
value class MinionDispatcher(
    override val dispatcher: Minion
) : Dispatcher<Minion> {
    override val uuid: UUID
        get() = dispatcher.uuid

    override val location: Location
        get() = dispatcher.location
}

fun Minion.toDispatcher(): Dispatcher<Minion> = MinionDispatcher(this)
