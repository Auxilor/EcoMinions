package wiki.ecohub.ecominions.api.minion

import org.bukkit.Location
import org.bukkit.entity.Entity
import java.util.UUID

/** A minion placed in the world. */
interface Minion : MinionProgress, MinionContents, MinionWorkRate {
    /** Stable id, preserved across pickup and re-placement. */
    val uuid: UUID

    /** The configured type of this minion. */
    val type: MinionDefinition

    /** The name a player gave the minion with a name tag, or null if it has never been renamed. */
    val customName: String?

    /** Owning player, or null if the minion was placed unowned. */
    val owner: UUID?

    /** Where the minion stands. */
    val location: Location

    /** The stand that shows this minion in the world. */
    val entity: Entity
}
