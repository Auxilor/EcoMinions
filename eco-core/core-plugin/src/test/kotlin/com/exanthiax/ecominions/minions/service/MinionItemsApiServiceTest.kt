package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.minions.MinionDefinitionFixture
import com.exanthiax.ecominions.minions.model.MinionState
import io.mockk.every
import io.mockk.mockk
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MinionItemsApiServiceTest {

    private val type = MinionDefinitionFixture.build()
    private val item = mockk<ItemStack>()
    private val built = mockk<ItemStack>()
    private val player = mockk<Player>()
    private val minions = mockk<MinionService> { every { getType(type.id) } returns type }
    private val itemFactory = mockk<MinionItemFactory> {
        every { isMinionItem(item) } returns true
        every { read(item) } returns MinionState(definition = type)
        every { read(built) } returns null
        every { build(any()) } returns built
    }
    private val items = mockk<MinionItemService> {
        every { give(player, type, level = 2, amount = 3) } returns 3
        every { take(player, type, 4) } returns 1
        every { count(player, type) } returns 7
    }
    private val manager = MinionItemsApiService(itemFactory, items, MinionResolver(minions))

    @Test
    fun `items are read`() {
        assertTrue(manager.isMinionItem(item))
        assertSame(type, manager.typeOf(item))
        assertEquals(1, manager.levelOf(item))
        assertNull(manager.typeOf(built))
        assertEquals(0, manager.levelOf(built))
    }

    @Test
    fun `items are built`() {
        assertSame(built, manager.createItem(type))
        assertSame(built, manager.createItem(type, 3))
    }

    @Test
    fun `give and take delegate`() {
        assertEquals(3, manager.giveItem(player, type, level = 2, amount = 3))
        assertEquals(1, manager.takeItem(player, type, 4))
        assertEquals(7, manager.countItems(player, type))
    }
}
