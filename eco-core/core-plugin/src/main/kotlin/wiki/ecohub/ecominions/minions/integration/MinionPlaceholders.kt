package wiki.ecohub.ecominions.minions.integration

import org.bukkit.Bukkit
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.ecominions.api.minion.LimitBreach
import wiki.ecohub.ecominions.api.minion.LimitScope
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.core.persistence.InventoryCodec
import wiki.ecohub.ecominions.core.placeholders.InternalPlaceholder
import wiki.ecohub.ecominions.core.placeholders.PlaceholderSource
import wiki.ecohub.ecominions.core.placeholders.TemplateContext
import wiki.ecohub.ecominions.core.text.Messages
import wiki.ecohub.ecominions.fuel.service.FuelService
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.ecominions.minions.model.MinionStats
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.service.MinionLimits
import wiki.ecohub.ecominions.minions.service.MinionService
import wiki.ecohub.ecominions.minions.service.PlacementLimits
import wiki.ecohub.ecominions.minions.ui.limitName
import wiki.ecohub.ui.placeholder.Placeholder
import wiki.ecohub.ui.placeholder.type.PlayerPlaceholder
import java.util.UUID

private const val STATUS_LIMITED = "gui.main.limit.status-limited"
private const val UNOWNED = "Unowned"
private const val UNKNOWN = "Unknown"
private const val STATUS_ACTIVE = "gui.main.limit.status-active"

/** The minions slice's contribution to both placeholder scopes. */
class MinionPlaceholders(
    private val minions: MinionService,
    private val fuels: FuelService,
    private val limits: MinionLimits,
    private val messages: Messages
) : PlaceholderSource {

    override fun externalPlaceholders(plugin: EcoPlugin): List<Placeholder> {
        val placeholders = mutableListOf<Placeholder>(
            PlayerPlaceholder(plugin, "count") { player ->
                minions.placed.count(player.uniqueId).toString()
            },
            PlayerPlaceholder(plugin, "total_levels") { player ->
                minions.live.ownedBy(player.uniqueId).sumOf { it.level }.toString()
            },
            PlayerPlaceholder(plugin, "limit") { player ->
                limits.players.limitFor(player).takeIf { it != PlacementLimits.UNLIMITED }?.toString()
                    ?: plugin.langYml.getFormattedString("infinity")
            }
        )

        val infinity = { plugin.langYml.getFormattedString("infinity") }
        placeholders += PlayerPlaceholder(
            plugin,
            "inactive"
        ) { player -> limits.inactiveCount(player.uniqueId).toString() }

        for (type in minions.types.all()) {
            placeholders += PlayerPlaceholder(plugin, "count_${type.id}") { player ->
                minions.placed.count(player.uniqueId, type.id).toString()
            }
            placeholders += PlayerPlaceholder(plugin, "limit_${type.id}") { player ->
                capText(limits.owners.capsFor(player.uniqueId).minionCap(type.id), infinity)
            }
        }

        for (type in MinionType.entries) {
            placeholders += PlayerPlaceholder(plugin, "count_type_${type.id}") { player ->
                limits.countOfType(player.uniqueId, type).toString()
            }
            placeholders += PlayerPlaceholder(plugin, "limit_type_${type.id}") { player ->
                capText(limits.owners.capsFor(player.uniqueId).typeCap(type), infinity)
            }
        }

        return placeholders
    }

    override fun internalPlaceholders(): List<InternalPlaceholder> =
        identityPlaceholders() + statPlaceholders() + limitPlaceholders()

    private fun identityPlaceholders(): List<InternalPlaceholder> = listOf(
        InternalPlaceholder("minion_name") { it.state()?.name },
        InternalPlaceholder("type") { it.state()?.run { definition.id } },
        InternalPlaceholder("kind") { context ->
            context.state()?.run { definition.type.id.replaceFirstChar { it.uppercase() } }
        },
        InternalPlaceholder("level") { it.state()?.run { level.toString() } },
        InternalPlaceholder("stored_experience") { it.state()?.run { storedExperience.toString() } },
        InternalPlaceholder("owner") { it.state()?.let(::ownerName) },
        InternalPlaceholder("used") { context ->
            context.minion()?.run { usedStorage.toString() } ?: context.state()?.let { storedSlots(it).toString() }
        },
        InternalPlaceholder("total") { context ->
            context.minion()?.run { storageSize.toString() } ?: context.stats()?.run { storageSize.toString() }
        }
    )

    private fun statPlaceholders(): List<InternalPlaceholder> = listOf(
        InternalPlaceholder("radius") { it.stats()?.run { radius.toString() } },
        InternalPlaceholder("diameter") { it.stats()?.run { (radius * 2 + 1).toString() } },
        InternalPlaceholder("height") { it.stats()?.run { height.toString() } },
        InternalPlaceholder("speed") { context ->
            context.minion()?.let { fuels.effectiveSpeedTicks(it, it.stats.speedTicks).toString() }
                ?: context.stats()?.run { speedTicks.toString() }
        },
        InternalPlaceholder("efficiency") { it.stats()?.run { efficiencyTicks.toString() } },
        InternalPlaceholder("capacity") { it.stats()?.run { storageSize.toString() } }
    )

    private fun limitPlaceholders(): List<InternalPlaceholder> = listOf(
        InternalPlaceholder("limit_status") { context ->
            context.state()?.let { messages.line(if (it.limitedSince != null) STATUS_LIMITED else STATUS_ACTIVE) }
        },
        InternalPlaceholder("limit_name") { context ->
            context.minion()?.let { minion ->
                breachText(minion) { breach -> messages.limitName(breach.scope, minion.state.definition) }
            }
        },
        InternalPlaceholder("limit_count") { context ->
            context.minion()?.let { minion -> (limits.breachOf(minion)?.count ?: "").toString() }
        },
        InternalPlaceholder("limit_max") { context ->
            context.minion()?.let { minion -> breachText(minion) { breach -> capText(breach.max) } }
        },
        InternalPlaceholder("minion_count") { context -> context.ownerCount(LimitScope.MINION) },
        InternalPlaceholder("minion_limit") { context ->
            context.ownedState()?.let { (owner, state) ->
                capText(limits.owners.capsFor(owner).minionCap(state.definition.id))
            }
        },
        InternalPlaceholder("type_count") { context ->
            context.ownedState()?.let { (owner, state) -> limits.countOfType(owner, state.definition.type).toString() }
        },
        InternalPlaceholder("type_limit") { context ->
            context.ownedState()?.let { (owner, state) ->
                capText(limits.owners.capsFor(owner).typeCap(state.definition.type))
            }
        },
        InternalPlaceholder("player_count") { context -> context.ownerCount(LimitScope.PLAYER) },
        InternalPlaceholder("player_limit") { context ->
            context.ownedState()?.let { (owner, _) -> capText(limits.owners.capsFor(owner).total) }
        }
    )

    private fun capText(cap: Int, infinity: () -> String = { messages.line("infinity") }): String =
        if (cap == PlacementLimits.UNLIMITED) infinity() else cap.toString()

    private fun breachText(minion: Minion, render: (LimitBreach) -> String): String {
        val breach = limits.breachOf(minion) ?: return ""
        return render(breach)
    }

    private fun TemplateContext.ownerCount(scope: LimitScope): String? =
        ownedState()?.let { (owner, state) -> limits.countOf(owner, scope, state.definition).toString() }

    companion object {
        /** Context key every minion-aware placeholder resolves against. */
        const val MINION = "minion"

        /** Context key for a minion that is not placed, such as the one an item carries. */
        const val STATE = "minion_state"
    }
}

private fun TemplateContext.minion(): Minion? = get(MinionPlaceholders.MINION)

// A placed minion's state, or the state carried by an item when there is no minion.
private fun TemplateContext.state(): MinionState? = minion()?.state ?: get(MinionPlaceholders.STATE)

// A placed minion's live stats, or an item's base stats at its stored level.
private fun TemplateContext.stats(): MinionStats? =
    minion()?.stats
        ?: get<MinionState>(MinionPlaceholders.STATE)?.let { MinionStats(it.definition.baseStats, it.level) }

private fun TemplateContext.ownedState(): Pair<UUID, MinionState>? =
    state()?.let { state -> state.owner?.to(state) }

private fun ownerName(state: MinionState): String {
    val owner = state.owner ?: return UNOWNED
    return Bukkit.getOfflinePlayer(owner).name ?: UNKNOWN
}

private fun storedSlots(state: MinionState): Int =
    state.inventoryBytes?.let { bytes -> InventoryCodec.decode(bytes).count { it != null } } ?: 0
