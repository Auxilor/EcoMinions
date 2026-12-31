package wiki.ecohub.ecominions.minions.integration

import org.bukkit.FluidCollisionMode
import org.bukkit.Location
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.player.PlayerBucketEmptyEvent
import org.bukkit.event.player.PlayerBucketFillEvent
import org.bukkit.event.player.PlayerInteractAtEntityEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import wiki.ecohub.ecominions.core.islands.MinionAccess
import wiki.ecohub.ecominions.core.placeholders.TemplateContext
import wiki.ecohub.ecominions.core.text.Messages
import wiki.ecohub.ecominions.libreforge.triggers.TriggerClickMinion
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.service.MinionItemFactory
import wiki.ecohub.ecominions.minions.service.MinionService
import wiki.ecohub.ecominions.minions.service.PlacementService
import wiki.ecohub.ecominions.minions.ui.MainMenu
import wiki.ecohub.ecominions.minions.ui.displayName
import wiki.ecohub.ecominions.minions.ui.limitName
import wiki.ecohub.game.entity.player.asAudience
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.trigger.TriggerData
import wiki.ecohub.ui.text.StringUtils

/** Turns clicks into placements and menu opens. */
class MinionPlacementListener(
    private val minions: MinionService,
    private val placement: PlacementService,
    private val itemFactory: MinionItemFactory,
    private val mainMenu: MainMenu,
    private val messages: Messages,
    private val access: MinionAccess
) : Listener {

    @EventHandler
    fun onPlace(event: PlayerInteractEvent) {
        val item = event.item
        val block = event.clickedBlock
        val isPlacing = event.action == Action.RIGHT_CLICK_BLOCK && event.hand == EquipmentSlot.HAND &&
            item != null && block != null && itemFactory.isMinionItem(item)
        if (!isPlacing) {
            return
        }

        event.isCancelled = true
        itemFactory.read(item)?.let { state ->
            place(event.player, item, state, block.location.clone().add(CENTRE, 1.0, CENTRE))
        }
    }

    private fun place(player: Player, item: ItemStack, state: MinionState, location: Location) {
        val result = placement.place(player, state, location)
        if (result is PlacementService.PlaceResult.Placed) {
            item.amount -= 1
            celebrate(result.minion)
            player.sendMessage(messages.line("messages.placed"))
            result.limited?.let { breach ->
                player.sendMessage(
                    messages.line(
                        "messages.placed-inactive",
                        TemplateContext.from("limit_name" to messages.limitName(breach.scope, state.definition))
                    )
                )
            }
        } else {
            refusalFor(result)?.let { player.sendMessage(it) }
        }
    }

    private fun refusalFor(result: PlacementService.PlaceResult): String? = when (result) {
        is PlacementService.PlaceResult.WorldDisabled -> messages.line("messages.world-disabled")
        is PlacementService.PlaceResult.Protected -> messages.line("messages.cannot-place-here")
        is PlacementService.PlaceResult.NoIslandPermission -> messages.line("messages.no-island-permission")
        is PlacementService.PlaceResult.LimitReached ->
            messages.line("messages.limit-reached-player", TemplateContext.from("limit" to result.limit))
        is PlacementService.PlaceResult.IslandLimitReached ->
            messages.line("messages.limit-reached-island", TemplateContext.from("limit" to result.limit))
        is PlacementService.PlaceResult.TypeLimitReached -> messages.line(
            "messages.limit-reached-type",
            TemplateContext.from("type" to result.type.displayName(), "limit" to result.limit)
        )
        is PlacementService.PlaceResult.MinionLimitReached -> messages.line(
            "messages.limit-reached-minion",
            TemplateContext.from("minion_name" to result.definition.name, "limit" to result.limit)
        )
        is PlacementService.PlaceResult.Placed, is PlacementService.PlaceResult.Cancelled -> null
    }

    @EventHandler
    fun onInteract(event: PlayerInteractAtEntityEvent) {
        val stand = (event.rightClicked as? ArmorStand)
            ?.takeIf { event.hand == EquipmentSlot.HAND && !event.player.inventory.itemInMainHand.isNamedNameTag() }
        val minion = stand?.let { minions.live.getByEntity(it) }
        if (stand == null || minion == null) {
            return
        }

        if (event.player.isSneaking) {
            clickIfAllowed(event, stand, minion)
            event.isCancelled = true
        } else {
            event.isCancelled = true
            sendSummary(event.player, minion)
            openIfAllowed(event.player, minion)
        }
    }

    // Shift-right-click fires [TriggerClickMinion] for the player instead of opening the menu.
    //
    // Dispatched before the event is cancelled, as libreforge skips effects on a cancelled event.
    private fun clickIfAllowed(event: PlayerInteractAtEntityEvent, stand: ArmorStand, minion: Minion) {
        val player = event.player
        if (!access.canUse(player, minion)) {
            player.sendMessage(messages.useDenial(access, player, minion))
            return
        }
        TriggerClickMinion.dispatch(
            player.toDispatcher(),
            TriggerData(
                player = player,
                victim = stand,
                location = minion.location,
                event = event
            )
        )
    }

    /** A bucket aims past entities at the block behind them, so clicking a minion would empty it there. */
    @EventHandler(ignoreCancelled = true)
    fun onBucketEmpty(event: PlayerBucketEmptyEvent) {
        if (isAimingAtMinion(event.player, FluidCollisionMode.NEVER, ignorePassable = true)) {
            event.isCancelled = true
        }
    }

    /** As [onBucketEmpty], for an empty bucket filling from behind a minion. A source in front of it still fills. */
    @EventHandler(ignoreCancelled = true)
    fun onBucketFill(event: PlayerBucketFillEvent) {
        if (isAimingAtMinion(event.player, FluidCollisionMode.SOURCE_ONLY, ignorePassable = false)) {
            event.isCancelled = true
        }
    }

    private fun isAimingAtMinion(player: Player, fluids: FluidCollisionMode, ignorePassable: Boolean): Boolean {
        val eye = player.eyeLocation
        val hit = player.world.rayTrace(eye, eye.direction, BUCKET_REACH, fluids, ignorePassable, 0.0) {
            it is ArmorStand
        }
        val stand = hit?.hitEntity as? ArmorStand ?: return false
        return minions.live.getByEntity(stand) != null
    }

    /** Minions are indestructible; hitting one opens it instead. */
    @EventHandler
    fun onDamage(event: EntityDamageByEntityEvent) {
        val stand = event.entity as? ArmorStand ?: return
        val minion = minions.live.getByEntity(stand) ?: return

        event.isCancelled = true
        (event.damager as? Player)?.let { openIfAllowed(it, minion) }
    }

    fun openIfAllowed(player: Player, minion: Minion) {
        if (!access.canUse(player, minion)) {
            player.sendMessage(messages.useDenial(access, player, minion))
            return
        }
        mainMenu.open(player, minion)
    }

    private fun sendSummary(player: Player, minion: Minion) {
        player.asAudience().sendActionBar(
            StringUtils.toComponent(
                messages.line(
                    "action-bar.interact",
                    TemplateContext.from(MinionPlaceholders.MINION to minion)
                )
            )
        )
    }

    private companion object {
        const val CENTRE = 0.5
        const val BUCKET_REACH = 5.0
    }
}

private const val PARTICLE_COUNT = 12
private const val PARTICLE_SPREAD_XZ = 0.4
private const val PARTICLE_SPREAD_Y = 0.6

private fun celebrate(minion: Minion) {
    val location = minion.entity.location
    val world = location.world ?: return
    world.spawnParticle(
        Particle.HAPPY_VILLAGER,
        location,
        PARTICLE_COUNT,
        PARTICLE_SPREAD_XZ,
        PARTICLE_SPREAD_Y,
        PARTICLE_SPREAD_XZ,
        0.0
    )
    world.playSound(location, Sound.ENTITY_ARMOR_STAND_PLACE, 1.0f, 1.0f)
}
