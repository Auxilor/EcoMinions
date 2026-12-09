package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.api.event.MinionDestroyEvent
import com.exanthiax.ecominions.api.event.MinionPickupEvent
import com.exanthiax.ecominions.api.event.MinionPlaceEvent
import com.exanthiax.ecominions.api.island.IslandPrivilege
import com.exanthiax.ecominions.api.minion.DestroyCause
import com.exanthiax.ecominions.api.minion.LimitBreach
import com.exanthiax.ecominions.api.minion.LimitScope
import com.exanthiax.ecominions.api.minion.MinionType
import com.exanthiax.ecominions.core.config.SettingsHolder
import com.exanthiax.ecominions.core.event.EventDispatcher
import com.exanthiax.ecominions.core.islands.IslandRegistry
import com.exanthiax.ecominions.core.islands.MinionAccess
import com.exanthiax.ecominions.core.persistence.InventoryCodec
import com.exanthiax.ecominions.core.world.WorldSettings
import com.exanthiax.ecominions.libreforge.MinionTriggerDispatch
import com.exanthiax.ecominions.libreforge.triggers.TriggerMinionPickup
import com.exanthiax.ecominions.libreforge.triggers.TriggerMinionPlace
import com.exanthiax.ecominions.minions.model.MinionDefinition
import com.exanthiax.ecominions.minions.model.MinionSettings
import com.exanthiax.ecominions.minions.model.MinionState
import com.exanthiax.ecominions.minions.model.OverLimitMode
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.OfflinePlayer
import org.bukkit.block.Block
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.Items
import java.util.UUID

/** Places minions in the world and takes them back out of it. */
class PlacementService(
    private val minions: MinionService,
    private val factory: MinionFactory,
    private val itemFactory: MinionItemFactory,
    private val repository: MinionStateRepository,
    private val limits: MinionLimits,
    private val worlds: WorldSettings,
    private val settings: SettingsHolder<MinionSettings>,
    private val triggers: MinionTriggerDispatch,
    private val events: EventDispatcher,
    private val access: MinionAccess,
    private val islands: IslandRegistry,
    private val canPlace: (Player, Block) -> Boolean
) {
    sealed interface PlaceResult {
        /**
         * @property minion The minion that was placed.
         * @property limited The limit holding the new minion back in `inactive` mode, or null.
         */
        data class Placed(val minion: Minion, val limited: LimitBreach? = null) : PlaceResult
        data object WorldDisabled : PlaceResult
        data class LimitReached(val limit: Int) : PlaceResult
        data class IslandLimitReached(val limit: Int) : PlaceResult
        data class TypeLimitReached(val type: MinionType, val limit: Int) : PlaceResult
        data class MinionLimitReached(val definition: MinionDefinition, val limit: Int) : PlaceResult
        data object Protected : PlaceResult
        data object NoIslandPermission : PlaceResult
        data object Cancelled : PlaceResult
    }

    sealed interface PickUpResult {
        data class PickedUp(val item: ItemStack) : PickUpResult
        data object NotOwner : PickUpResult
        data object NoIslandPermission : PickUpResult
        data object Cancelled : PickUpResult
    }

    fun place(player: Player, state: MinionState, location: Location): PlaceResult {
        val island by lazy { islands.islandAt(location) }
        val refused = when {
            isDisabled(location) -> PlaceResult.WorldDisabled
            !state.definition.bypassAntigrief && !canPlace(player, location.block) -> PlaceResult.Protected
            !access.canPlace(player) { island } -> PlaceResult.NoIslandPermission
            settings.value.overLimit == OverLimitMode.PREVENT ->
                limits.checkPlacement(player, state.owner ?: player.uniqueId, state.definition) { island }
                    ?.let { refusal(it, state.definition) }
            else -> null
        }
        if (refused != null) {
            return refused
        }

        val owner = state.owner?.takeIf { it != player.uniqueId }?.let { Bukkit.getOfflinePlayer(it) } ?: player
        val result = placeAs(player, state, location.facing(player), owner)
        return if (result is PlaceResult.Placed) result.copy(limited = limits.breachOf(result.minion)) else result
    }

    private fun refusal(breach: LimitBreach, definition: MinionDefinition): PlaceResult = when (breach.scope) {
        LimitScope.PLAYER -> PlaceResult.LimitReached(breach.max)
        LimitScope.ISLAND -> PlaceResult.IslandLimitReached(breach.max)
        LimitScope.TYPE -> PlaceResult.TypeLimitReached(definition.type, breach.max)
        LimitScope.MINION -> PlaceResult.MinionLimitReached(definition, breach.max)
    }

    /**
     * Places [state] with no player involved, so no placement limit applies.
     *
     * @param state The minion to place.
     * @param location Where to place it.
     * @param owner Who owns the minion. Null keeps whoever [state] names.
     */
    fun placeUnattended(state: MinionState, location: Location, owner: OfflinePlayer?): PlaceResult =
        placeAs(null, state, location, owner ?: state.owner?.let { Bukkit.getOfflinePlayer(it) })

    private fun placeAs(player: Player?, state: MinionState, location: Location, owner: OfflinePlayer?): PlaceResult {
        val event = MinionPlaceEvent(player, state.definition, state.level, location, owner)
        return when {
            isDisabled(location) -> PlaceResult.WorldDisabled
            !events.dispatch(event) -> PlaceResult.Cancelled
            isDisabled(event.location) -> PlaceResult.WorldDisabled
            else -> spawnPlaced(state, event)
        }
    }

    private fun spawnPlaced(state: MinionState, event: MinionPlaceEvent): PlaceResult {
        val placed = state.copy(
            owner = event.owner?.uniqueId,
            uuid = state.uuid ?: UUID.randomUUID()
        )
        val minion = spawn(placed, event.location)
        triggers.trigger(minion, TriggerMinionPlace)
        return PlaceResult.Placed(minion)
    }

    private fun isDisabled(location: Location): Boolean {
        val world = location.world ?: return true
        return worlds.isDisabled(world)
    }

    /** Removes [minion] and hands back the item that carries its contents. */
    fun pickUp(player: Player, minion: Minion): PickUpResult {
        val event = if (access.canPickUp(player, minion)) MinionPickupEvent(player, minion, itemFor(minion)) else null
        return when {
            event == null && access.deniedByIsland(player, minion, IslandPrivilege.PICKUP) -> {
                PickUpResult.NoIslandPermission
            }

            event == null -> {
                PickUpResult.NotOwner
            }

            !events.dispatch(event) || !events.dispatch(MinionDestroyEvent(minion, DestroyCause.PICKUP)) -> {
                PickUpResult.Cancelled
            }

            else -> {
                remove(minion)
                triggers.trigger(minion, TriggerMinionPickup)
                PickUpResult.PickedUp(event.item)
            }
        }
    }

    /**
     * Removes [minion] from the world.
     *
     * @param minion The minion to remove.
     * @param cause Why it is being removed.
     * @param dropItem Whether to drop the minion's item, storage included, where it stood.
     * @return Whether it was removed.
     */
    fun destroy(minion: Minion, cause: DestroyCause, dropItem: Boolean): Boolean {
        if (!events.dispatch(MinionDestroyEvent(minion, cause))) {
            return false
        }

        val location = minion.entity.location
        val item = if (dropItem) itemFor(minion) else null
        remove(minion)
        item?.let { location.world?.dropItemNaturally(location, it) }
        return true
    }

    /** The item that places [minion] again with everything it has, storage included. */
    fun itemFor(minion: Minion): ItemStack =
        itemFactory.build(
            minion.state.copy(
                inventoryBytes = InventoryCodec.encode(minion.storage.snapshot()),
                fuel = repository.fuelOf(minion)
            )
        )

    // A slayer's frozen mobs would stand forever without it.
    private fun removeSpawnedMobs(minion: Minion) {
        for (uuid in minion.mining.spawnedMobs.toList()) {
            Bukkit.getServer().getEntity(uuid)?.remove()
        }
        minion.mining.spawnedMobs.clear()
    }

    private fun remove(minion: Minion) {
        clearRegenMarkers(minion)
        if (settings.value.clearSeededOnPickup) {
            clearSeeded(minion)
        }
        removeSpawnedMobs(minion)
        minions.retire(minion)
        minion.entity.remove()
    }

    // Minions look back at whoever placed them, squared to the nearest cardinal direction.
    private fun Location.facing(player: Player): Location = clone().apply {
        yaw = MinionFacing.towards(player.location.yaw)
        pitch = 0.0f
    }

    private fun spawn(state: MinionState, location: Location): Minion {
        val world = location.world ?: error("Cannot spawn a minion in a null world")
        val stand = world.spawn(location, ArmorStand::class.java) { stand ->
            dressStand(stand, state)
            repository.markAsMinion(stand.persistentDataContainer)
        }

        val minion = factory.create(state.copy(uuid = state.uuid ?: stand.uniqueId), stand)
        if (state.shutdownTimestamp == null) {
            minion.thawFuel(System.currentTimeMillis())
        }
        repository.save(minion)
        val registered = minions.register(minion)
        minions.refreshEffects(registered)
        return registered
    }

    private fun dressStand(stand: ArmorStand, state: MinionState) {
        stand.isSmall = true
        stand.isVisible = true
        stand.setGravity(false)
        stand.isInvulnerable = settings.value.invulnerable
        stand.isPersistent = true
        stand.setBasePlate(false)
        stand.setArms(true)
        stand.setMarker(false)
        stand.removeWhenFarAway = false

        val configured = state.definition.equipment
        val equipment = stand.equipment
        equipment.helmet = configured.helmet?.toItemStack() ?: itemFactory.headFor(state.definition)
        configured.chestplate?.let { equipment.chestplate = it.toItemStack() }
        configured.leggings?.let { equipment.leggings = it.toItemStack() }
        configured.boots?.let { equipment.boots = it.toItemStack() }
        equipment.setItemInMainHand(configured.hand?.toItemStack() ?: ItemStack(Material.IRON_PICKAXE))
    }

    // Regen markers are real blocks; leaving them behind would grief the world.
    private fun clearRegenMarkers(minion: Minion) {
        val fallback = settings.value.regenMarkerFallback
        for (location in minion.mining.pendingRegen) {
            val block = location.block
            if (block.type == RegenService.MARKER_BLOCK) {
                block.type = fallback
            }
        }
        minion.mining.pendingRegen.clear()
    }

    // Clears what [minion] placed, leaving any spot a player has since built on.
    private fun clearSeeded(minion: Minion) {
        val definition = minion.state.definition
        val own = definition.placement.seedBlocks +
            definition.targetBlocks.definitions.flatMap { listOfNotNull(it.block, it.plant, it.leaves) }
        for (location in minion.mining.seeded) {
            val block = location.block
            val isClearable = block.type == Material.WATER || block.type == RegenService.MARKER_BLOCK
            if (isClearable || own.any { it.matches(block) }) {
                block.type = Material.AIR
            }
        }
        minion.mining.seeded.clear()
    }

    private fun String.toItemStack(): ItemStack = Items.lookup(this).getItem().clone()
}
