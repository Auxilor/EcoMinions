package com.exanthiax.ecominions.core.islands

import com.exanthiax.ecominions.testsupport.FakeIsland
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class IslandMinionIndexTest {
    private var minionEntries = emptyList<String>()
    private var limitEntries = emptyList<String>()
    private val index = IslandMinionIndex(
        { minionEntries }, { minionEntries = it },
        { limitEntries }, { limitEntries = it }
    )
    private val island = FakeIsland(provider = "BentoBox", id = "island-one", owner = UUID.randomUUID())

    @Test
    @DisplayName("a minion is counted once on its island")
    fun minionCountedOnceIsland() {
        val minion = UUID.randomUUID()

        index.record(island, minion)
        index.record(island, minion)

        assertEquals(1, index.count(island))
    }

    @Test
    @DisplayName("islands with the same id on different providers are separate")
    fun islandsSameIdDifferent() {
        val other = FakeIsland(provider = "Lands", id = "island-one", owner = UUID.randomUUID())

        index.record(island, UUID.randomUUID())
        index.record(island, UUID.randomUUID())
        index.record(other, UUID.randomUUID())

        assertEquals(2, index.count(island))
        assertEquals(1, index.count(other))
    }

    @Test
    @DisplayName("remove forgets the minion on every island")
    fun removeForgetsMinionEveryIsland() {
        val minion = UUID.randomUUID()
        val other = FakeIsland(provider = "Lands", id = "island-two", owner = UUID.randomUUID())
        index.record(island, minion)
        index.record(other, minion)
        index.record(island, UUID.randomUUID())

        index.remove(minion)

        assertEquals(1, index.count(island))
        assertEquals(0, index.count(other))
    }

    @Test
    @DisplayName("a cached limit is replaced, not duplicated")
    fun cachedLimitReplacedNot() {
        assertNull(index.cachedLimit(island))

        index.cacheLimit(island, 10)
        index.cacheLimit(island, 25)

        assertEquals(25, index.cachedLimit(island))
        assertEquals(1, limitEntries.size)
    }

    @Test
    @DisplayName("recording a minion on another island moves it there")
    fun recordingMinionAnotherIsland() {
        val minion = UUID.randomUUID()
        val other = FakeIsland(provider = "BentoBox", id = "island-two", owner = UUID.randomUUID())

        index.record(island, minion)
        index.record(other, minion)

        assertEquals(0, index.count(island))
        assertEquals(listOf(minion), index.minionsOn(other))
    }

    @Test
    @DisplayName("minionsOn lists the minions recorded on one island only")
    fun minionsOnListsMinionsRecorded() {
        val other = FakeIsland(provider = "Lands", id = "island-one", owner = UUID.randomUUID())
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()

        index.record(island, first)
        index.record(island, second)
        index.record(other, UUID.randomUUID())

        assertEquals(listOf(first, second), index.minionsOn(island))
    }
}
