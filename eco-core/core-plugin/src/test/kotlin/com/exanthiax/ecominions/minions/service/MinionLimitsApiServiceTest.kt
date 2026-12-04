package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.api.island.MinionIsland
import com.exanthiax.ecominions.api.minion.LimitBreach
import com.exanthiax.ecominions.api.minion.LimitScope
import com.exanthiax.ecominions.api.minion.MinionType
import com.exanthiax.ecominions.core.islands.IslandLimits
import com.exanthiax.ecominions.minions.MinionDefinitionFixture
import io.mockk.every
import io.mockk.mockk
import org.bukkit.OfflinePlayer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

class MinionLimitsApiServiceTest {

    private val type = MinionDefinitionFixture.build()
    private val owner = mockk<OfflinePlayer> { every { uniqueId } returns UUID.randomUUID() }
    private val minion = mockk<Minion>(relaxed = true) { every { uuid } returns UUID.randomUUID() }
    private val island = mockk<MinionIsland>()
    private val minions = mockk<MinionService> {
        every { getByUuid(minion.uuid) } returns minion
        every { countOwnedBy(owner) } returns 2
        every { placementLimit(owner) } returns 5
    }
    private val islandLimits = mockk<IslandLimits> { every { limitFor(island) } returns 9 }
    private val breach = LimitBreach(LimitScope.PLAYER, count = 6, max = 5)
    private val limits = mockk<MinionLimits> {
        every { capsFor(owner.uniqueId) } returns OwnerCaps(5, mapOf(MinionType.MINER to 3), mapOf(type.id to 1))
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
