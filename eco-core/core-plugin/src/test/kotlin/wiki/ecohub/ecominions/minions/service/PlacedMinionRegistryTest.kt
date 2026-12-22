package wiki.ecohub.ecominions.minions.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class PlacedMinionRegistryTest {
    private val data = ConcurrentHashMap<UUID, List<String>>()
    private val registry = PlacedMinionRegistry({ data[it].orEmpty() }, { owner, entries -> data[owner] = entries })
    private val owner = UUID.randomUUID()

    @Test
    @DisplayName("counts every minion and each type")
    fun countsEveryMinionEachType() {
        registry.add(owner, UUID.randomUUID(), "stone")
        registry.add(owner, UUID.randomUUID(), "stone")
        registry.add(owner, UUID.randomUUID(), "coal")

        assertEquals(3, registry.count(owner))
        assertEquals(2, registry.count(owner, "stone"))
        assertEquals(1, registry.count(owner, "coal"))
    }

    /** A minion records itself every time its chunk loads, so adding twice must not count twice. */
    @Test
    @DisplayName("adding the same minion again is a no-op")
    fun addingSameMinionAgainNoOp() {
        val minion = UUID.randomUUID()
        registry.add(owner, minion, "stone")
        registry.add(owner, minion, "stone")

        assertEquals(1, registry.count(owner))
    }

    @Test
    @DisplayName("removing forgets only that minion")
    fun removingForgetsOnlyMinion() {
        val kept = UUID.randomUUID()
        val removed = UUID.randomUUID()
        registry.add(owner, kept, "stone")
        registry.add(owner, removed, "stone")

        registry.remove(owner, removed)

        assertEquals(listOf("$kept:stone"), data[owner])
    }

    @Test
    @DisplayName("clearing forgets everything for that owner")
    fun clearingForgetsEverythingOwner() {
        registry.add(owner, UUID.randomUUID(), "stone")

        registry.clear(owner)

        assertEquals(0, registry.count(owner))
    }

    @Test
    fun `entries keep placement order`() {
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()
        registry.add(owner, first, "coal")
        registry.add(owner, second, "stone")

        assertEquals(listOf(PlacedEntry(first, "coal"), PlacedEntry(second, "stone")), registry.entries(owner))
    }
}
