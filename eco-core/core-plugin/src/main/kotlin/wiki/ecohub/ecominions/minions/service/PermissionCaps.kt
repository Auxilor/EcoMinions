package wiki.ecohub.ecominions.minions.service

import org.bukkit.entity.Player
import wiki.ecohub.ecominions.api.minion.MinionType

/** Lets a player place minions past every limit. */
internal const val MINION_ADMIN_PERMISSION = "ecominions.admin"

/** The limit numbers an owner's permissions grant, without any config default applied. */
internal data class PermissionCaps(
    val admin: Boolean,
    val total: Int?,
    val types: Map<MinionType, Int>,
    val minions: Map<String, Int>
) {
    fun encode(): List<String> = listOf(SEEN) +
        listOfNotNull(ADMIN.takeIf { admin }, total?.let { "$TOTAL$it" }) +
        types.map { (type, cap) -> "$TYPE${type.id}:$cap" } +
        minions.map { (id, cap) -> "$MINION$id:$cap" }

    companion object {
        private const val LIMIT_PREFIX = "ecominions.limit."
        private const val TYPE_LIMIT_PREFIX = "ecominions.type-limit."
        private const val MINION_LIMIT_PREFIX = "ecominions.minion-limit."
        private const val SEEN = "seen"
        private const val ADMIN = "admin"
        private const val TOTAL = "total:"
        private const val TYPE = "type:"
        private const val MINION = "minion:"

        fun readFrom(player: Player): PermissionCaps {
            var total: Int? = null
            val types = HashMap<MinionType, Int>()
            val minions = HashMap<String, Int>()
            for (info in player.effectivePermissions) {
                if (!info.value) {
                    continue
                }
                val permission = info.permission
                val limit = permission.removePrefix(LIMIT_PREFIX).toIntOrNull()
                val typeCap = permission.removePrefix(TYPE_LIMIT_PREFIX).splitCap()
                val minionCap = permission.removePrefix(MINION_LIMIT_PREFIX).splitCap()
                when {
                    permission.startsWith(LIMIT_PREFIX) && limit != null ->
                        total = maxOf(a = total ?: 0, b = limit)

                    permission.startsWith(TYPE_LIMIT_PREFIX) && typeCap != null ->
                        typeOf(typeCap.first)?.let { types.merge(it, typeCap.second, ::maxOf) }

                    permission.startsWith(MINION_LIMIT_PREFIX) && minionCap != null ->
                        minions.merge(minionCap.first, minionCap.second, ::maxOf)
                }
            }
            return PermissionCaps(player.hasPermission(MINION_ADMIN_PERMISSION), total, types, minions)
        }

        fun decode(entries: List<String>): PermissionCaps? {
            if (SEEN !in entries) {
                return null
            }
            return PermissionCaps(
                admin = ADMIN in entries,
                total = entries.firstOrNull { it.startsWith(TOTAL) }?.run { removePrefix(TOTAL).toIntOrNull() },
                types = entries.asSequence().filter { it.startsWith(TYPE) }
                    .mapNotNull { it.removePrefix(TYPE).splitCap(":") }
                    .mapNotNull { (id, cap) -> typeOf(id)?.let { it to cap } }
                    .toMap(),
                minions = entries.filter { it.startsWith(MINION) }
                    .mapNotNull { it.removePrefix(MINION).splitCap(":") }
                    .toMap()
            )
        }

        private fun typeOf(id: String): MinionType? = MinionType.entries.firstOrNull { it.id == id }

        private fun String.splitCap(separator: String = "."): Pair<String, Int>? =
            substringAfterLast(separator).toIntOrNull()?.let { substringBeforeLast(separator) to it }
    }
}
