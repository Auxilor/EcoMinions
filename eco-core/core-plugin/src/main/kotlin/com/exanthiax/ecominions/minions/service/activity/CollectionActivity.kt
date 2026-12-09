package com.exanthiax.ecominions.minions.service.activity

import com.exanthiax.ecominions.api.event.MinionCollectItemEvent
import com.exanthiax.ecominions.core.event.EventDispatcher
import com.exanthiax.ecominions.libreforge.MinionTriggerDispatch
import com.exanthiax.ecominions.libreforge.triggers.TriggerMinionCollectItem
import com.exanthiax.ecominions.minions.model.CollectionSettings
import com.exanthiax.ecominions.minions.service.ExperienceSink
import com.exanthiax.ecominions.minions.service.Minion
import com.exanthiax.ecominions.minions.service.WorkAreaEntities
import org.bukkit.block.Block
import org.bukkit.entity.ExperienceOrb
import org.bukkit.entity.Item
import org.bukkit.event.HandlerList
import org.bukkit.inventory.ItemStack

/** Picks up dropped items and XP orbs in its box. Earns nothing offline: nothing drops while nobody is there. */
class CollectionActivity(
    private val entities: WorkAreaEntities,
    private val dispatch: MinionTriggerDispatch,
    private val events: EventDispatcher,
    private val experience: ExperienceSink,
    private val isMinionItem: (ItemStack) -> Boolean,
    private val listening: (HandlerList) -> Boolean = { it.registeredListeners.isNotEmpty() },
    private val canWork: (Minion, Block) -> Boolean = { _, _ -> true }
) : MinionActivity {

    override fun act(minion: Minion, now: Long): ActivityResult {
        val settings = minion.state.definition.collection
        val collected = settings?.let {
            val items = entities.find(minion, Item::class.java).count { item -> collect(minion, item, settings) }
            items + if (settings.collectExperience) absorbOrbs(minion) else 0
        }
        return when {
            collected == null -> {
                ActivityResult.BLOCKED
            }

            collected > 0 -> {
                ActivityResult.WORKED
            }

            else -> {
                minion.blockedReason = NOTHING_TO_COLLECT
                ActivityResult.BUSY
            }
        }
    }

    override fun hasWork(minion: Minion): Boolean = true

    override fun offlineCycle(minion: Minion): OfflineYield? = null

    private fun collect(minion: Minion, item: Item, settings: CollectionSettings): Boolean {
        val stack = item.itemStack
        val eligible = item.isValid &&
            item.pickupDelay <= 0 &&
            canWork(minion, item.location.block) &&
            isWanted(stack, settings) &&
            allowedByListeners(minion, item)
        return eligible && store(minion, item, stack)
    }

    private fun isWanted(stack: ItemStack, settings: CollectionSettings): Boolean =
        !isMinionItem(stack) && (settings.targetItems.isEmpty() || settings.targetItems.any { it.matches(stack) })

    private fun allowedByListeners(minion: Minion, item: Item): Boolean =
        !listening(MinionCollectItemEvent.getHandlerList()) || events.dispatch(MinionCollectItemEvent(minion, item))

    private fun store(minion: Minion, item: Item, stack: ItemStack): Boolean {
        val leftover = dispatch.storeAndDispatchCollect(minion, listOf(stack.clone())).sumOf { it.amount }
        val stored = stack.amount - leftover
        if (stored <= 0) {
            return false
        }
        dispatch.collect(minion, TriggerMinionCollectItem, stack, stored.toDouble())
        if (leftover > 0) {
            item.itemStack = stack.clone().apply { amount = leftover }
        } else {
            item.remove()
        }
        return true
    }

    private fun absorbOrbs(minion: Minion): Int {
        val orbs = entities.find(
            minion,
            ExperienceOrb::class.java
        ).filter { it.isValid && canWork(minion, it.location.block) }
        experience.store(minion, orbs.sumOf { it.experience })
        orbs.forEach { it.remove() }
        return orbs.size
    }

    private companion object {
        const val NOTHING_TO_COLLECT = "nothing-to-collect"
    }
}
