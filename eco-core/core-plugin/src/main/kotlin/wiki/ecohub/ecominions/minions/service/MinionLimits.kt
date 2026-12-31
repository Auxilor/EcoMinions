package wiki.ecohub.ecominions.minions.service

import org.bukkit.entity.Player
import wiki.ecohub.ecominions.api.island.MinionIsland
import wiki.ecohub.ecominions.api.minion.LimitBreach
import wiki.ecohub.ecominions.api.minion.LimitScope
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.core.lifecycle.Tickable
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.model.MinionSettings
import wiki.ecohub.ecominions.minions.model.OverLimitMode
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Every placement limit: per player, per island, per type and per minion.
 *
 * In `inactive` mode each owner's minions are ranked in placement order, from the owner's
 * saved data so nothing needs loading. A minion over a cap does not use up room under any
 * other owner cap. Islands are ranked on their own, as island entries carry no owner.
 */
class MinionLimits(
    private val settings: SettingsHolder<MinionSettings>,
    private val placed: PlacedMinionRegistry,
    private val types: (String) -> MinionDefinition?,
    val owners: OwnerCapsService,
    val players: PlacementLimits,
    private val islands: IslandMinionLimits
) : Tickable {
    override val tickInterval = 100L

    private val ownerRanks = ConcurrentHashMap<UUID, Map<UUID, LimitBreach>>()

    override fun tick() {
        invalidateAll()
    }

    fun countOf(owner: UUID, scope: LimitScope, definition: MinionDefinition): Int = when (scope) {
        LimitScope.PLAYER -> placed.count(owner)
        LimitScope.ISLAND -> 0
        LimitScope.TYPE -> countOfType(owner, definition.type)
        LimitScope.MINION -> placed.count(owner, definition.id)
    }

    fun countOfType(owner: UUID, type: MinionType): Int = placed.entries(owner).count { types(it.typeId)?.type == type }

    /**
     * The first limit placing one more [definition] for [owner] would pass, in the order player, island, type, minion.
     *
     * @param placer The player placing it; admins skip the island limit.
     * @param owner Who will own the minion.
     * @param definition The minion type being placed.
     * @param island Looked up only when island limits are on.
     */
    fun checkPlacement(
        placer: Player,
        owner: UUID,
        definition: MinionDefinition,
        island: () -> MinionIsland?
    ): LimitBreach? {
        val caps = owners.capsFor(owner)
        return scopedBreach(owner, definition, LimitScope.PLAYER, caps.total)
            ?: islands.placementBreach(placer, island)
            ?: scopedBreach(owner, definition, LimitScope.TYPE, caps.typeCap(definition.type))
            ?: scopedBreach(owner, definition, LimitScope.MINION, caps.minionCap(definition.id))
    }

    private fun scopedBreach(owner: UUID, definition: MinionDefinition, scope: LimitScope, max: Int): LimitBreach? {
        val count = countOf(owner, scope, definition)
        return if (count >= max) LimitBreach(scope = scope, count = count + 1, max = max) else null
    }

    /** The limit holding [minion] back, or null when none does or the mode is `prevent`. */
    fun breachOf(minion: Minion): LimitBreach? {
        val owner = minion.state.owner?.takeIf { settings.value.overLimit == OverLimitMode.INACTIVE }
        val ownerBreach = owner?.let { ownerRanks.computeIfAbsent(it, ::rankOwner)[minion.uuid] }
        return when {
            owner == null -> null
            ownerBreach?.scope == LimitScope.PLAYER -> ownerBreach
            else -> islands.breachOf(minion) ?: ownerBreach
        }
    }

    fun inactiveCount(owner: UUID): Int {
        if (settings.value.overLimit != OverLimitMode.INACTIVE) {
            return 0
        }
        return ownerRanks.computeIfAbsent(owner, ::rankOwner).size
    }

    /** Whether any limit beyond the per-player and per-island caps, or `inactive` mode, is in use. */
    fun inUse(): Boolean {
        val current = settings.value
        return current.overLimit == OverLimitMode.INACTIVE ||
            current.typeLimitsEnabled ||
            owners.hasMinionCaps()
    }

    fun invalidate(owner: UUID) {
        ownerRanks.remove(owner)
        islands.invalidateRanks()
    }

    fun invalidateAll() {
        ownerRanks.clear()
        islands.invalidateAll()
    }

    private fun rankOwner(owner: UUID): Map<UUID, LimitBreach> {
        val caps = owners.capsFor(owner)
        if (!caps.known) {
            return emptyMap()
        }
        val entries = placed.entries(owner)
        val typeCounts = entries.groupingBy { types(it.typeId)?.type }.eachCount()
        val minionCounts = entries.groupingBy { it.typeId }.eachCount()
        var allowedTotal = 0
        val allowedTypes = HashMap<MinionType, Int>()
        val allowedMinions = HashMap<String, Int>()
        val breaches = HashMap<UUID, LimitBreach>()

        for (entry in entries) {
            val definition = types(entry.typeId)
            val breach = when {
                allowedTotal >= caps.total -> LimitBreach(
                    scope = LimitScope.PLAYER,
                    count = entries.size,
                    max = caps.total
                )
                definition == null -> null
                allowedTypes.getOrDefault(definition.type, 0) >= caps.typeCap(definition.type) ->
                    LimitBreach(
                        scope = LimitScope.TYPE,
                        count = typeCounts.getValue(definition.type),
                        max = caps.typeCap(definition.type)
                    )
                allowedMinions.getOrDefault(definition.id, 0) >= caps.minionCap(definition.id) ->
                    LimitBreach(
                        scope = LimitScope.MINION,
                        count = minionCounts.getValue(definition.id),
                        max = caps.minionCap(definition.id)
                    )
                else -> null
            }
            if (breach != null) {
                breaches[entry.minion] = breach
                continue
            }
            allowedTotal++
            if (definition != null) {
                allowedTypes.merge(definition.type, 1, Int::plus)
                allowedMinions.merge(definition.id, 1, Int::plus)
            }
        }
        return breaches
    }
}
