package com.exanthiax.ecominions.libreforge

import io.mockk.mockk
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.entity.Entity
import org.bukkit.entity.Zombie
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.game.drop.DropContribution
import wiki.ecohub.rules.trigger.DropCause
import wiki.ecohub.rules.trigger.DropContext

/**
 * Covers the contribution step only. The dispatch itself builds a libreforge
 * `TriggerData`, which needs a running server.
 */
class MinionTriggerDispatchTest {

    private val location = mockk<Location>(relaxed = true)

    @Test
    @DisplayName("block drops take contributed items")
    fun blockDropsTakeContributedItems() {
        val dispatch = MinionTriggerDispatch(
            contributions = { _, _, _ -> DropContribution(listOf(ItemStack(Material.DIAMOND)), 0) }
        )

        val contributed = dispatch.contribute(DropCause.BLOCK, DropContext(), location)

        assertEquals(listOf(Material.DIAMOND), contributed.items.map { it.type })
    }

    @Test
    @DisplayName("contributed experience is returned")
    fun contributedExperienceReturned() {
        val dispatch = MinionTriggerDispatch(contributions = { _, _, _ -> DropContribution(emptyList(), 4) })

        assertEquals(4, dispatch.contribute(DropCause.ENTITY, DropContext(), location).xp)
    }

    @Test
    @DisplayName("custom drops ask for no contributions")
    fun customDropsAskNoContributions() {
        var asked = false
        val dispatch = MinionTriggerDispatch(contributions = { _, _, _ -> asked = true; DropContribution.EMPTY })

        dispatch.contribute(DropCause.CUSTOM, DropContext(), location)

        assertFalse(asked)
    }

    @Test
    @DisplayName("the entity reaches the drop context")
    fun entityReachesDropContext() {
        val victim = mockk<Zombie>(relaxed = true)
        var seen: Entity? = null
        val dispatch = MinionTriggerDispatch(
            contributions = { _, context, _ ->
                seen = context.entity
                DropContribution.EMPTY
            }
        )

        dispatch.contribute(DropCause.ENTITY, DropContext(entity = victim), location)

        assertSame(victim, seen)
    }
}
