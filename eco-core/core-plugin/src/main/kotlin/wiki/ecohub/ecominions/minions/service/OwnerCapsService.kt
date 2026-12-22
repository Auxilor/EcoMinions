package wiki.ecohub.ecominions.minions.service

import org.bukkit.entity.Player
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.model.MinionSettings
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * The caps one owner places under. [PlacementLimits.UNLIMITED] means no cap.
 *
 * @property total The most minions the owner may place.
 * @property types The most of each [MinionType] the owner may place.
 * @property minions The most of each minion id the owner may place.
 * @property known Whether the owner's permissions have ever been read. Owner limits never hold back
 *           the minions of an owner who has not been seen online since, as their caps could be higher.
 */
data class OwnerCaps(
    val total: Int,
    val types: Map<MinionType, Int>,
    val minions: Map<String, Int>,
    val known: Boolean = true
) {
    fun typeCap(type: MinionType): Int = types[type] ?: PlacementLimits.UNLIMITED

    fun minionCap(id: String): Int = minions[id] ?: PlacementLimits.UNLIMITED
}

/**
 * The placement caps of each owner.
 *
 * Permission caps can only be read while the owner is online, so the last ones seen are saved in the
 * owner's data. Only the permission numbers are saved; the config defaults are applied on every read.
 */
class OwnerCapsService(
    private val settings: SettingsHolder<MinionSettings>,
    private val allTypes: () -> Collection<MinionDefinition>,
    private val onlinePlayer: (UUID) -> Player?,
    private val readCaps: (UUID) -> List<String>,
    private val writeCaps: (UUID, List<String>) -> Unit
) {
    private val knownPermissions = ConcurrentHashMap<UUID, PermissionCaps>()

    fun capsFor(owner: UUID): OwnerCaps {
        val permissions = onlinePlayer(owner)?.let(::refreshPermissions)
            ?: knownPermissions[owner]
            ?: PermissionCaps.decode(readCaps(owner))?.also { knownPermissions[owner] = it }
        return capsFrom(permissions)
    }

    fun refreshCaps(player: Player) {
        refreshPermissions(player)
    }

    /** Whether any minion type sets its own cap. */
    fun hasMinionCaps(): Boolean = allTypes().any { it.limit != null }

    private fun refreshPermissions(player: Player): PermissionCaps {
        val permissions = PermissionCaps.readFrom(player)
        if (knownPermissions.put(player.uniqueId, permissions) != permissions) {
            writeCaps(player.uniqueId, permissions.encode())
        }
        return permissions
    }

    private fun capsFrom(permissions: PermissionCaps?): OwnerCaps {
        if (permissions?.admin == true) {
            return OwnerCaps(PlacementLimits.UNLIMITED, emptyMap(), emptyMap())
        }
        val current = settings.value
        val total = if (current.limitsEnabled) {
            maxOf(a = current.defaultLimit, b = permissions?.total?.takeIf { current.permissionOverrides } ?: 0)
        } else {
            PlacementLimits.UNLIMITED
        }
        val typeCaps = if (current.typeLimitsEnabled) {
            current.typeLimits.mapValues { (type, cap) ->
                maxOf(a = cap, b = permissions?.run { types[type] }?.takeIf { current.typeLimitOverrides } ?: 0)
            }
        } else {
            emptyMap()
        }
        val minionCaps = allTypes().mapNotNull { definition ->
            val override = permissions?.run { minions[definition.id] } ?: 0
            definition.limit?.let { definition.id to maxOf(a = it, b = override) }
        }.toMap()
        return OwnerCaps(total, typeCaps, minionCaps, known = permissions != null)
    }
}
