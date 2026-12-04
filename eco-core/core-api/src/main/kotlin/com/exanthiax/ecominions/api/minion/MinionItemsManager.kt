package com.exanthiax.ecominions.api.minion

import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

/** The placeable items that carry minions. */
interface MinionItemsManager {
    /** @return Whether [item] is a placeable minion item. */
    fun isMinionItem(item: ItemStack): Boolean

    /** @return The type [item] places, or null if it is not a minion item. */
    fun typeOf(item: ItemStack): MinionDefinition?

    /** @return The level [item] places at, or 0 if it is not a minion item. */
    fun levelOf(item: ItemStack): Int

    /** Builds the placeable item for [type] at level one. It carries no owner until placed. */
    fun createItem(type: MinionDefinition): ItemStack

    /** Builds the placeable item for [type] at [level]. It carries no owner until placed. */
    fun createItem(type: MinionDefinition, level: Int): ItemStack

    /**
     * Gives [player] [amount] items of [type] at [level], as `/minions give`
     * does. Fires `MinionGiveEvent`.
     *
     * Items that do not fit in the inventory are dropped at the player's feet.
     *
     * @return How many items were given, dropped ones included.
     */
    fun giveItem(player: Player, type: MinionDefinition, level: Int, amount: Int): Int

    /**
     * Takes up to [amount] items of [type] from [player]'s inventory. Fires `MinionTakeEvent`.
     *
     * @return How many were taken, which may be fewer than [amount].
     */
    fun takeItem(player: Player, type: MinionDefinition, amount: Int): Int

    /** @return How many items of [type] are in [player]'s inventory. */
    fun countItems(player: Player, type: MinionDefinition): Int
}
