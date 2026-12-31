package wiki.ecohub.ecominions.minions.service

import io.mockk.every
import io.mockk.mockk
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import wiki.ecohub.ecominions.levelling.service.MinionXpService
import java.util.UUID

class MinionActionsApiServiceTest {

    private val minion = mockk<Minion>(relaxed = true) { every { uuid } returns UUID.randomUUID() }
    private val player = mockk<Player>()
    private val minions = mockk<MinionService> { every { live.getByUuid(minion.uuid) } returns minion }
    private val xp = mockk<MinionXpService> {
        every { grant(minion, 5.0) } returns true
        every { setLevel(minion, 3) } returns true
    }
    private val compacting = mockk<MinionCompactService> { every { compact(minion) } returns true }
    private val selling = mockk<SellService> { every { sellStorage(minion) } returns 12.5 }
    private val collector = mockk<MinionCollectService> {
        every { collect(player, minion) } returns null
        every { claimExperience(player, minion) } returns 8
    }
    private val identity = mockk<MinionIdentityService> {
        every { rename(null, minion, "Bob") } returns true
        every { setOwner(minion, any<OfflinePlayer>()) } returns true
    }
    private val manager =
        MinionActionsApiService(xp, compacting, selling, collector, identity, MinionResolver(minions))

    @Test
    fun `levels delegate`() {
        assertTrue(manager.giveXp(minion, 5.0))
        assertTrue(manager.setLevel(minion, 3))
    }

    @Test
    fun `storage actions delegate`() {
        assertTrue(manager.compact(minion))
        assertEquals(12.5, manager.sell(minion))
        assertEquals(0, manager.collect(minion, player))
        assertEquals(8, manager.claimExperience(minion, player))
    }

    @Test
    fun `identity has no player`() {
        assertTrue(manager.rename(minion, "Bob"))
        assertTrue(manager.setOwner(minion, mockk()))
    }
}
