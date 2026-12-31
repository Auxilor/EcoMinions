package wiki.ecohub.ecominions.minions.service

import org.bukkit.Location
import org.bukkit.block.Block
import org.bukkit.entity.Player
import wiki.ecohub.ecominions.api.island.IslandPrivilege
import wiki.ecohub.ecominions.api.minion.LimitBreach
import wiki.ecohub.ecominions.api.minion.LimitScope
import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.core.islands.IslandRegistry
import wiki.ecohub.ecominions.core.islands.MinionAccess
import wiki.ecohub.ecominions.core.world.WorldSettings
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.model.MinionSettings
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.ecominions.minions.model.OverLimitMode

/** Decides where minions may stand and who may place or take them. */
class PlacementRules(
    private val worlds: WorldSettings,
    private val limits: MinionLimits,
    private val access: MinionAccess,
    private val islands: IslandRegistry,
    private val settings: SettingsHolder<MinionSettings>,
    private val canPlace: (Player, Block) -> Boolean
) {
    /** Why [player] cannot place [state] at [location], or null when they can. */
    fun refusalFor(player: Player, state: MinionState, location: Location): PlacementService.PlaceResult? {
        val island by lazy { islands.islandAt(location) }
        return when {
            isDisabled(location) -> PlacementService.PlaceResult.WorldDisabled
            !state.definition.bypassAntigrief && !canPlace(player, location.block) ->
                PlacementService.PlaceResult.Protected
            !access.canPlace(player) { island } -> PlacementService.PlaceResult.NoIslandPermission
            settings.value.overLimit == OverLimitMode.PREVENT ->
                limits.checkPlacement(player, state.owner ?: player.uniqueId, state.definition) { island }
                    ?.let { refusal(it, state.definition) }
            else -> null
        }
    }

    /** The limit holding [minion] back, or null when none does. */
    fun breachOf(minion: Minion): LimitBreach? = limits.breachOf(minion)

    fun canPickUp(player: Player, minion: Minion): Boolean = access.canPickUp(player, minion)

    /** Whether the island [minion] stands on is what stops [player] picking it up. */
    fun isPickupDeniedByIsland(player: Player, minion: Minion): Boolean =
        access.deniedByIsland(player, minion, IslandPrivilege.PICKUP)

    fun isDisabled(location: Location): Boolean {
        val world = location.world ?: return true
        return worlds.isDisabled(world)
    }

    private fun refusal(
        breach: LimitBreach,
        definition: MinionDefinition
    ): PlacementService.PlaceResult = when (breach.scope) {
        LimitScope.PLAYER -> PlacementService.PlaceResult.LimitReached(breach.max)
        LimitScope.ISLAND -> PlacementService.PlaceResult.IslandLimitReached(breach.max)
        LimitScope.TYPE -> PlacementService.PlaceResult.TypeLimitReached(definition.type, breach.max)
        LimitScope.MINION -> PlacementService.PlaceResult.MinionLimitReached(definition, breach.max)
    }
}
