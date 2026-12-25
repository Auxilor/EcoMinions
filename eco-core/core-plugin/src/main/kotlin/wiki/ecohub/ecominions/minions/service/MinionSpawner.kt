package wiki.ecohub.ecominions.minions.service

import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.entity.ArmorStand
import org.bukkit.inventory.ItemStack
import wiki.ecohub.core.plugin.startup.Prerequisite
import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.core.persistence.InventoryCodec
import wiki.ecohub.ecominions.minions.model.MinionSettings
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.game.item.Items

/** Puts minions into the world, and builds the items that carry them out of it. */
class MinionSpawner(
    private val minions: MinionService,
    private val factory: MinionFactory,
    private val repository: MinionStateRepository,
    private val itemFactory: MinionItemFactory,
    private val settings: SettingsHolder<MinionSettings>
) {
    /**
     * Spawns [state] at [location] and runs [onReady] once its effects apply: before this returns, or a few
     * ticks later on Folia.
     */
    fun spawn(state: MinionState, location: Location, onReady: (Minion) -> Unit = {}): Minion {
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
        minions.refreshEffects(registered) { onReady(registered) }
        return registered
    }

    /** The item that places [minion] again with everything it has, storage included. */
    fun itemFor(minion: Minion): ItemStack =
        itemFactory.build(
            minion.state.copy(
                inventoryBytes = InventoryCodec.encode(minion.storage.snapshot()),
                fuel = repository.fuelOf(minion)
            )
        )

    // Spigot fires no event when an invulnerable stand is hit, so there [SpigotMinionDamageListener] protects it.
    private fun dressStand(stand: ArmorStand, state: MinionState) {
        stand.isSmall = true
        stand.isVisible = true
        stand.setGravity(false)
        stand.isInvulnerable = settings.value.invulnerable && Prerequisite.HAS_PAPER.isMet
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

    private fun String.toItemStack(): ItemStack = Items.lookup(this).getItem().clone()
}
