package com.exanthiax.ecominions.minions.integration

import com.exanthiax.ecominions.core.error.LoadContext
import com.exanthiax.ecominions.core.world.EntityLookup
import com.exanthiax.ecominions.minions.model.SlayerSettings
import wiki.ecohub.config.Config

/** Reads a slayer's `target-mobs`, `max-mobs`, `drops` and `credit-owner`. */
class SlayerSettingsLoader(
    private val entities: EntityLookup,
    private val dropLists: MinionDropListLoader
) {
    fun load(config: Config, context: LoadContext): SlayerSettings? {
        val configured = config.getStrings("target-mobs").filter { it.isNotBlank() }
        val targets = configured.mapNotNull { id ->
            entities.lookup(id) ?: context.invalid(
                param = "target-mobs",
                value = id,
                expected = "a mob or custom mob id"
            )
        }
        val problem = when {
            configured.isEmpty() -> "no mobs - a slayer would never kill anything"
            targets.isEmpty() -> "every configured mob is invalid"
            else -> null
        }
        if (problem != null) {
            context.violation(param = "target-mobs", message = problem)
            return null
        }
        return SlayerSettings(
            targets = targets,
            maxMobs = config.getStringOrNull("max-mobs")?.takeIf { it.isNotBlank() } ?: DEFAULT_MAX_MOBS,
            drops = dropLists.load(config.getSubsections("drops"), "drops", context),
            creditOwner = config.getBoolOrNull("credit-owner") == true
        )
    }

    private companion object {
        const val DEFAULT_MAX_MOBS = "4"
    }
}
