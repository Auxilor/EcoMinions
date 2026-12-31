package wiki.ecohub.ecominions.minions.service

import io.mockk.every
import io.mockk.mockk
import org.bukkit.OfflinePlayer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import wiki.ecohub.ecominions.api.island.MinionIsland
import wiki.ecohub.ecominions.api.minion.LimitBreach
import wiki.ecohub.ecominions.api.minion.LimitScope
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.core.islands.IslandLimits
import wiki.ecohub.ecominions.minions.MinionDefinitionFixture
import java.util.UUID

class MinionLimitsApiServiceTest {

    private val type = MinionDefinitionFixture().build()
    private val owner = mockk<OfflinePlayer> { every { uniqueId } returns UUID.randomUUID() }
    private val minion = mockk<Minion>(relaxed = true) { every { uuid } returns UUID.randomUUID() }
    private val island = mockk<MinionIsland>()
    private val minions = mockk<MinionService> {
        every { live.getByUuid(minion.uuid) } returns minion
        every { placed.count(owner.uniqueId) } returns 2
    }
    private val islandLimits = mockk<IslandLimits> { every { limitFor(island) } returns 9 }
    private val breach = LimitBreach(LimitScope.PLAYER, count = 6, max = 5)
    private val limits = mockk<MinionLimits> {
        every { players.limitFor(owner) } returns 5
        every { owners.capsFor(owner.uniqueId) } returns OwnerCaps(5, mapOf(MinionType.MINER to 3), mapOf(type.id to 1))
        every { breachOf(minion) } returns breach
    }
    private val manager = MinionLimitsApiService(minions, islandLimits, limits, MinionResolver(minions))

    @Test
    fun `owner counts delegate`() {
        assertEquals(2, manager.countOwnedBy(owner))
        assertEquals(5, manager.placementLimit(owner))
    }

    @Test
    fun `island limits delegate`() {
        assertEquals(9, manager.islandLimit(island))
    }

    @Test
    fun `caps come from the owner`() {
        assertEquals(3, manager.typeLimit(owner, MinionType.MINER))
        assertEquals(1, manager.minionLimit(owner, type))
    }

    @Test
    fun `a breach is reported`() {
        assertEquals(breach, manager.limitBreach(minion))
    }
}
