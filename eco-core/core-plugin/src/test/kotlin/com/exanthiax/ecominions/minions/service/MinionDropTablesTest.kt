package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.minions.MinionDefinitionFixture
import com.exanthiax.ecominions.minions.model.MinionBlock
import com.exanthiax.ecominions.testsupport.FakeBlockLookup
import io.mockk.mockk
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class MinionDropTablesTest {

    private val location = mockk<Location>()
    private val type = MinionDefinitionFixture.build()

    private val ironOre = MinionBlock.regenDefault(
        id = "iron_ore",
        lookup = "IRON_ORE",
        block = FakeBlockLookup.testable(Material.IRON_ORE)
    ).copy(vanillaMaterial = Material.IRON_ORE)

    // A custom block: eco resolves it, but no material names it.
    private fun custom(drops: List<String>) = MinionBlock.regenDefault(
        id = "ruby_ore",
        lookup = "itemsadder:ruby_ore",
        block = FakeBlockLookup.testable(Material.DIAMOND_ORE)
    ).copy(drops = drops)

    private fun tables(
        resolve: (Material, Location) -> List<ItemStack> = { _, _ -> emptyList() },
        resolveItem: (String) -> ItemStack? = { null }
    ) = MinionDropTables(resolve, resolveItem)

    @Test
    @DisplayName("resolves drops through the supplied loot table")
    fun resolvesDropsThroughSupplied() {
        var calls = 0
        val tables = tables(resolve = { _, _ ->
            calls++
            listOf(ItemStack(Material.RAW_IRON, 1))
        })

        val drops = tables.dropsFor(type, ironOre, location)

        assertEquals(listOf(Material.RAW_IRON to 1), drops.map { it.type to it.amount })
        assertEquals(1, calls)
    }

    @Test
    @DisplayName("rolls vanilla drops on every call")
    fun rollsVanillaDropsEveryCall() {
        var calls = 0
        val tables = tables(resolve = { _, _ ->
            calls++
            listOf(ItemStack(Material.RAW_IRON, 1))
        })

        repeat(5) { tables.dropsFor(type, ironOre, location) }

        assertEquals(5, calls)
    }

    @Test
    @DisplayName("credits nothing rather than the ore when no drops resolve")
    fun creditsNothingRatherOreNoDrops() {
        val drops = tables().dropsFor(type, ironOre, location)

        assertTrue(drops.isEmpty())
    }

    @Test
    @DisplayName("returns copies so callers cannot mutate the cache")
    fun returnsCopiesSoCallersCannot() {
        val tables = tables(resolveItem = { ItemStack(Material.EMERALD, 1) })
        val ruby = custom(listOf("itemsadder:ruby"))

        tables.dropsFor(type, ruby, location).first().amount = 64
        val second = tables.dropsFor(type, ruby, location)

        assertEquals(1, second.first().amount)
    }

    @Test
    @DisplayName("credits a custom block from its declared drops")
    fun creditsCustomBlockFromDeclared() {
        val tables = tables(resolveItem = { ItemStack(Material.EMERALD, 1) })

        val drops = tables.dropsFor(type, custom(listOf("itemsadder:ruby")), location)

        assertEquals(listOf(ItemStack(Material.EMERALD, 1)), drops)
    }

    @Test
    @DisplayName("credits a custom block nothing when it declares no drops")
    fun creditsCustomBlockNothing() {
        val drops = tables().dropsFor(type, custom(emptyList()), location)

        assertTrue(drops.isEmpty(), "a custom block with no drops has no correct value to credit")
    }

    @Test
    @DisplayName("skips a declared drop this server does not have")
    fun skipsDeclaredDropThisServerNot() {
        val tables = tables(resolveItem = { null })

        val drops = tables.dropsFor(type, custom(listOf("missing:item")), location)

        assertTrue(drops.isEmpty())
    }
}
