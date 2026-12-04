package com.exanthiax.ecominions.minions.model

import com.exanthiax.ecominions.api.minion.MinionType

/** @return The type [raw] names, or null if it is missing, blank or unknown. */
fun parseMinionType(raw: String?): MinionType? {
    val trimmed = raw.orEmpty().trim()
    return MinionType.entries.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
}
