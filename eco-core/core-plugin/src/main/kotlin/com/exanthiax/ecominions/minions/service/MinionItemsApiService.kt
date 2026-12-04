package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.api.minion.MinionItemsManager
import com.exanthiax.ecominions.minions.model.MinionState
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import com.exanthiax.ecominions.api.minion.MinionDefinition as ApiMinionDefinition

/** The public minion items, over the item factory and the give and take flow. */
class MinionItemsApiService(
    private val itemFactory: MinionItemFactory,
    private val items: MinionItemService,
    private val resolver: MinionResolver
) : MinionItemsManager {

    override fun isMinionItem(item: ItemStack): Boolean = itemFactory.isMinionItem(item)

    override fun typeOf(item: ItemStack): ApiMinionDefinition? = itemFactory.read(item)?.definition

    override fun levelOf(item: ItemStack): Int = itemFactory.read(item)?.level ?: 0

    override fun createItem(type: ApiMinionDefinition): ItemStack = createItem(type, 1)

    override fun createItem(type: ApiMinionDefinition, level: Int): ItemStack =
        itemFactory.build(MinionState(definition = resolver.definition(type), storedLevel = level))

    override fun giveItem(player: Player, type: ApiMinionDefinition, level: Int, amount: Int): Int =
        items.give(player, resolver.definition(type), level, amount)

    override fun takeItem(player: Player, type: ApiMinionDefinition, amount: Int): Int =
        items.take(player, resolver.definition(type), amount)

    override fun countItems(player: Player, type: ApiMinionDefinition): Int =
        items.count(player, resolver.definition(type))
}
