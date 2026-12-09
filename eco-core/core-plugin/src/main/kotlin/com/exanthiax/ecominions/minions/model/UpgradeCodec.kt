package com.exanthiax.ecominions.minions.model

/** Encodes purchased upgrade tiers as the flat string kept in persistent data. */
object UpgradeCodec {

    fun encode(upgrades: Map<String, Int>): String =
        upgrades.entries.joinToString(",") { "${it.key}:${it.value}" }

    /** Malformed entries are dropped: persisted data is not admin-authored config. */
    fun decode(encoded: String): Map<String, Int> {
        if (encoded.isBlank()) {
            return emptyMap()
        }
        return encoded.split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            val tier = if (parts.size == 2) parts[1].toIntOrNull() else null
            tier?.let { parts[0] to it }
        }.toMap()
    }
}
