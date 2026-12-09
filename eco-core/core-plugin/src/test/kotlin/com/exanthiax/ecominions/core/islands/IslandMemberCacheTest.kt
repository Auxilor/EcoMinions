package com.exanthiax.ecominions.core.islands

import com.exanthiax.ecominions.api.island.MinionIsland
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class IslandMemberCacheTest {
    private val ownerId: UUID = UUID.randomUUID()
    private val island = mockk<MinionIsland> { every { members() } returns listOf(ownerId) }
    private var now = 0L
    private val cache = IslandMemberCache { now }
    private val minion: UUID = UUID.randomUUID()

    @Test
    @DisplayName("members come from the island remembered for the minion")
    fun membersComeFromIsland() {
        cache.remember(minion, island)

        assertEquals(listOf(ownerId), cache.membersOf(minion))
    }

    @Test
    @DisplayName("members are looked up once within the window")
    fun membersLookedUpOnceWithin() {
        cache.remember(minion, island)
        cache.membersOf(minion)
        now = 5000L
        cache.membersOf(minion)

        verify(exactly = 1) { island.members() }
    }

    @Test
    @DisplayName("members refresh after the window")
    fun membersRefreshAfterWindow() {
        cache.remember(minion, island)
        cache.membersOf(minion)
        now = 5001L
        cache.membersOf(minion)

        verify(exactly = 2) { island.members() }
    }

    @Test
    @DisplayName("a minion with no island has no members")
    fun minionNoIslandNoMembers() {
        cache.remember(minion, null)

        assertTrue(cache.membersOf(minion).isEmpty())
        assertTrue(cache.membersOf(UUID.randomUUID()).isEmpty())
    }

    @Test
    @DisplayName("a forgotten minion has no members")
    fun forgottenMinionNoMembers() {
        cache.remember(minion, island)
        cache.membersOf(minion)
        cache.forget(minion)

        assertTrue(cache.membersOf(minion).isEmpty())
    }

    @Test
    @DisplayName("remembering a new island drops the cached members")
    fun rememberingNewIslandDrops() {
        val other: UUID = UUID.randomUUID()
        cache.remember(minion, island)
        cache.membersOf(minion)
        cache.remember(minion, mockk { every { members() } returns listOf(other) })

        assertEquals(listOf(other), cache.membersOf(minion))
    }
}
