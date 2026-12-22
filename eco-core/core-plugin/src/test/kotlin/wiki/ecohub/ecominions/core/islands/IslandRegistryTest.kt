package wiki.ecohub.ecominions.core.islands

import io.mockk.every
import io.mockk.mockk
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.Player
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.ecominions.api.island.IslandPrivilege
import wiki.ecohub.ecominions.api.island.IslandProvider
import wiki.ecohub.ecominions.api.island.MinionIsland
import wiki.ecohub.ecominions.testsupport.FakeIsland
import wiki.ecohub.ecominions.testsupport.FakeIslandProvider
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

class IslandRegistryTest {
    private val warnings = CopyOnWriteArrayList<String>()
    private val registry = IslandRegistry { warnings += it }
    private val world = mockk<World> { every { name } returns "world" }
    private val location = Location(world, 1.0, 64.0, 2.0)
    private val owner = UUID.randomUUID()

    @Test
    fun `no providers finds no island`() {
        assertNull(registry.islandAt(location))
        assertTrue(registry.isEmpty())
    }

    @Test
    @DisplayName("the first provider to claim a location wins")
    fun firstProviderClaimLocationWins() {
        val first = FakeIslandProvider("first").apply {
            claim(FakeIsland(provider = "first", id = "a", owner = owner), location)
        }
        val second = FakeIslandProvider("second").apply {
            claim(FakeIsland(provider = "second", id = "b", owner = owner), location)
        }
        registry.register(first)
        registry.register(second)

        assertEquals("first", registry.islandAt(location)?.provider)
    }

    @Test
    @DisplayName("a provider that throws counts as no island")
    fun providerThrowsCountsNoIsland() {
        val failing = mockk<IslandProvider> {
            every { id } returns "failing"
            every { islandAt(any()) } throws IllegalStateException("island deleted")
        }
        registry.register(failing)

        assertNull(registry.islandAt(location))
        assertNull(registry.islandAt(location))
        assertEquals(1, warnings.size)
        assertTrue("failing" in warnings.single() && "island deleted" in warnings.single())
    }

    @Test
    @DisplayName("a throwing provider does not hide a later one")
    fun throwingProviderNotHideLater() {
        val failing = mockk<IslandProvider> {
            every { id } returns "failing"
            every { islandAt(any()) } throws IllegalStateException("boom")
        }
        registry.register(failing)
        registry.register(FakeIslandProvider("good").apply {
            claim(FakeIsland(provider = "good", id = "a", owner = owner), location)
        })

        assertEquals("good", registry.islandAt(location)?.provider)
    }

    @Test
    @DisplayName("islandsOf skips a provider that throws")
    fun islandsOfSkipsProviderThrows() {
        val failing = mockk<IslandProvider> {
            every { id } returns "failing"
            every { islandsOf(any()) } throws IllegalStateException("boom")
        }
        registry.register(failing)
        registry.register(FakeIslandProvider("good").apply {
            claim(FakeIsland(provider = "good", id = "a", owner = owner), location)
        })

        assertEquals(listOf("a"), registry.islandsOf(owner).map { it.id })
        assertEquals(1, warnings.size)
    }

    @Test
    @DisplayName("registering the same id replaces the old provider")
    fun registeringSameIdReplacesOld() {
        registry.register(FakeIslandProvider("same"))
        val replacement = FakeIslandProvider("same")
        registry.register(replacement)

        assertEquals(listOf<IslandProvider>(replacement), registry.providers())
    }

    @Test
    @DisplayName("unregister removes the provider")
    fun unregisterRemovesProvider() {
        registry.register(FakeIslandProvider("gone"))
        registry.unregister("gone")

        assertTrue(registry.isEmpty())
    }

    @Test
    @DisplayName("a provider that throws a linkage error counts as no island")
    fun providerThrowsLinkageError() {
        val failing = mockk<IslandProvider> {
            every { id } returns "failing"
            every { islandAt(any()) } throws NoClassDefFoundError()
        }
        registry.register(failing)

        assertNull(registry.islandAt(location))
        assertTrue("NoClassDefFoundError" in warnings.single())
    }

    @Test
    @DisplayName("an island that throws denies and has no members")
    fun islandThrowsDeniesNoMembers() {
        val broken = mockk<MinionIsland> {
            every { provider } returns "broken"
            every { id } returns "a"
            every { owner } returns null
            every { isAllowed(any(), any()) } throws NoSuchMethodError("isAllowed")
            every { isMember(any()) } throws NoSuchMethodError("isMember")
            every { members() } throws NoSuchMethodError("members")
        }
        registry.register(mockk<IslandProvider> {
            every { id } returns "broken"
            every { islandAt(any()) } returns broken
        })
        val island = registry.islandAt(location)

        assertFalse(island!!.isAllowed(mockk<Player>(), IslandPrivilege.USE))
        assertTrue(island.members().isEmpty())
        assertFalse(island.isMember(owner))
        assertEquals(1, warnings.size)
    }
}
