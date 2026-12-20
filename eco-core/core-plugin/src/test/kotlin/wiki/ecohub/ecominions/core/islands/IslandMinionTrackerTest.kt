package wiki.ecohub.ecominions.core.islands

import wiki.ecohub.ecominions.api.island.IslandProvider
import wiki.ecohub.ecominions.minions.MinionDefinitionFixture
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.ecominions.minions.model.MinionStats
import wiki.ecohub.ecominions.minions.model.MinionStorage
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.service.MinionService
import wiki.ecohub.ecominions.testsupport.FakeIsland
import wiki.ecohub.ecominions.testsupport.FakeIslandProvider
import io.mockk.every
import io.mockk.mockk
import java.util.UUID
import org.bukkit.Location
import org.bukkit.entity.ArmorStand
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class IslandMinionTrackerTest {
    private var minionEntries = emptyList<String>()
    private val index = IslandMinionIndex({ minionEntries }, { minionEntries = it }, { emptyList() }, { })
    private val ownerId: UUID = UUID.randomUUID()
    private val island = FakeIsland(provider = "BentoBox", id = "island-one", owner = ownerId)
    private val standLocation = Location(null, 4.0, 64.0, 9.0)
    private val registry = IslandRegistry { }
    private val members = IslandMemberCache()
    private val tracker = IslandMinionTracker(registry, index, members)
    private val minion = standMinion()

    private fun standMinion(): Minion {
        val definition = MinionDefinitionFixture.build()
        val stats = MinionStats(definition.baseStats, level = 1)
        val stand = mockk<ArmorStand>(relaxed = true)
        every { stand.location } returns standLocation
        return Minion(
            state = MinionState(definition = definition),
            entity = stand,
            storage = MinionStorage(stats.storageSize) { first, second -> first.type == second.type },
            stats = stats
        )
    }

    private fun claimed() = FakeIslandProvider("BentoBox").apply { claim(island, standLocation) }

    private fun failing() = mockk<IslandProvider> {
        every { id } returns "failing"
        every { islandAt(any()) } throws IllegalStateException("boom")
    }

    @Test
    @DisplayName("registering a minion records it on the island it stands on")
    fun registeringMinionRecordsIsland() {
        registry.register(claimed())
        val service = MinionService(
            mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true),
            mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true),
            mockk(relaxed = true),
            onRegister = tracker::register,
            onRetire = tracker::retire
        )

        service.register(minion)

        assertEquals(1, index.count(island))
        assertEquals(setOf(ownerId), members.membersOf(minion.uuid).toSet())

        service.retire(minion)

        assertEquals(0, index.count(island))
        assertTrue(members.membersOf(minion.uuid).isEmpty())
    }

    @Test
    @DisplayName("a minion no provider claims leaves the index")
    fun minionNoProviderClaimsLeaves() {
        index.record(island, minion.uuid)
        registry.register(FakeIslandProvider("BentoBox"))

        tracker.register(minion)

        assertEquals(0, index.count(island))
    }

    @Test
    @DisplayName("a failing provider keeps the minion's entry")
    fun failingProviderKeepsMinion() {
        index.record(island, minion.uuid)
        registry.register(failing())

        tracker.register(minion)

        assertEquals(1, index.count(island))
        assertTrue(members.membersOf(minion.uuid).isEmpty())
    }

    @Test
    @DisplayName("no registered provider keeps the minion's entry")
    fun noRegisteredProviderKeeps() {
        index.record(island, minion.uuid)

        tracker.register(minion)

        assertEquals(1, index.count(island))
    }
}
