package wiki.ecohub.ecominions.minions.service

import io.mockk.every
import io.mockk.mockk
import io.mockk.spyk
import io.mockk.verify
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.entity.Player
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.ecominions.api.island.IslandPrivilege
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.core.event.EventDispatcher
import wiki.ecohub.ecominions.core.islands.IslandLimits
import wiki.ecohub.ecominions.core.islands.IslandMinionIndex
import wiki.ecohub.ecominions.core.islands.IslandRegistry
import wiki.ecohub.ecominions.core.islands.MinionAccess
import wiki.ecohub.ecominions.minions.MinionDefinitionFixture
import wiki.ecohub.ecominions.minions.model.MinionSettings
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.ecominions.minions.model.OverLimitMode
import wiki.ecohub.ecominions.minions.model.SellPricingSettings
import wiki.ecohub.ecominions.testsupport.FakeIsland
import wiki.ecohub.ecominions.testsupport.FakeIslandProvider
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class PlacementServiceTest {
    private val world = mockk<World>(relaxed = true) { every { name } returns "world" }
    private val location = Location(world, 1.0, 64.0, 2.0)
    private val ownerId = UUID.randomUUID()
    private val memberId = UUID.randomUUID()
    private val island = FakeIsland(provider = "fake", id = "island", owner = ownerId, members = mutableSetOf(memberId))
    private val provider = spyk(FakeIslandProvider("fake").apply { claim(island, location) })
    private val registry = IslandRegistry { }.apply { register(provider) }
    private val settings = SettingsHolder(
        MinionSettings(
            hologramOffset = 1.6,
            hologramRefreshTicks = 20,
            invulnerable = true,
            showRegenMarker = true,
            regenMarkerFallback = Material.AIR,
            clearSeededOnPickup = false,
            hardSlotCap = 54,
            offlineEnabled = true,
            offlineEfficiency = 1.0,
            limitsEnabled = true,
            defaultLimit = 5,
            permissionOverrides = true,
            sellPricing = SellPricingSettings(autoFromEcoShop = false, multiplier = 1.0),
            islandLimitsEnabled = true,
            defaultIslandLimit = 10
        )
    )
    private var minionEntries = emptyList<String>()
    private var limitEntries = emptyList<String>()
    private val index = IslandMinionIndex(
        { minionEntries }, { minionEntries = it },
        { limitEntries }, { limitEntries = it }
    )
    private val minionService = mockk<MinionService>()
    private val events = mockk<EventDispatcher> { every { dispatch(any()) } returns false }
    private val placedData = ConcurrentHashMap<UUID, List<String>>()
    private val placed = PlacedMinionRegistry({ placedData[it].orEmpty() }, { id, entries -> placedData[id] = entries })
    private val coal = MinionDefinitionFixture(id = "coal", limit = 2).build()
    private val definitions = listOf(MinionDefinitionFixture().build(), coal).associateBy { it.id }
    private val limits = MinionLimits(
        settings, placed, { definitions[it] },
        OwnerCapsService(settings, { definitions.values }, { null }, { emptyList() }, { _, _ -> }),
        PlacementLimits(settings),
        IslandMinionLimits(settings, index, IslandLimits(settings, index) { null }) { null }
    )
    private val placement = PlacementService(
        minionService,
        mockk(relaxed = true),
        PlacementRules(
            mockk(relaxed = true), limits, MinionAccess(registry, settings), registry, settings
        ) { _, _ -> true },
        mockk(relaxed = true),
        mockk(relaxed = true),
        events
    )
    private val state = MinionState(definition = MinionDefinitionFixture().build())

    private fun owns(owner: UUID, count: Int, typeId: String = "stone") =
        repeat(count) { placed.add(owner, UUID.randomUUID(), typeId) }

    private fun player(id: UUID, admin: Boolean = false): Player {
        val standing = Location(world, 0.0, 64.0, 0.0)
        return mockk<Player> {
            every { uniqueId } returns id
            every { location } returns standing
            every { hasPermission("ecominions.admin") } returns admin
        }
    }

    private fun fillIsland(count: Int) = repeat(count) { index.record(island, UUID.randomUUID()) }

    private fun placeAllowed(): Player {
        island.allowed[memberId] = mutableSetOf(IslandPrivilege.PLACE)
        return player(memberId)
    }

    @Test
    @DisplayName("placing on a full island is refused with the limit")
    fun placingFullIslandRefusedLimit() {
        val member = placeAllowed()
        owns(member.uniqueId, 0)
        fillIsland(10)

        assertEquals(PlacementService.PlaceResult.IslandLimitReached(10), placement.place(member, state, location))
    }

    @Test
    fun `admins bypass the island limit`() {
        val admin = player(memberId, admin = true)
        owns(admin.uniqueId, 0)
        fillIsland(10)

        assertEquals(PlacementService.PlaceResult.Cancelled, placement.place(admin, state, location))
    }

    @Test
    @DisplayName("per-player limit still applies on an island")
    fun perPlayerLimitStillApplies() {
        val member = placeAllowed()
        owns(member.uniqueId, 5)
        fillIsland(1)

        assertEquals(PlacementService.PlaceResult.LimitReached(5), placement.place(member, state, location))
    }

    @Test
    @DisplayName("the island privilege is checked before the player limit")
    fun islandPrivilegeCheckedBefore() {
        val member = player(memberId)
        owns(member.uniqueId, 5)

        assertEquals(PlacementService.PlaceResult.NoIslandPermission, placement.place(member, state, location))
    }

    @Test
    @DisplayName("placing looks the island up once")
    fun placingLooksIslandUpOnce() {
        val member = placeAllowed()
        owns(member.uniqueId, 0)

        placement.place(member, state, location)

        verify(exactly = 1) { provider.islandAt(any()) }
    }

    @Test
    @DisplayName("placing with privileges and island limits off never looks the island up")
    fun placingPrivilegesIslandLimits() {
        settings.update(settings.value.copy(islandPrivileges = false, islandLimitsEnabled = false))
        val member = player(memberId)
        owns(member.uniqueId, 0)
        fillIsland(10)

        assertEquals(PlacementService.PlaceResult.Cancelled, placement.place(member, state, location))
        verify(exactly = 0) { provider.islandAt(any()) }
    }

    @Test
    @DisplayName("picking up without the pickup privilege reports no island permission")
    fun pickingUpWithoutPickup() {
        island.allowed[memberId] = mutableSetOf(IslandPrivilege.PLACE, IslandPrivilege.USE)
        val minionState = MinionState(definition = MinionDefinitionFixture().build(), owner = ownerId)
        val minionLocation = location
        val minion = mockk<Minion> {
            every { state } returns minionState
            every { location } returns minionLocation
        }

        assertEquals(PlacementService.PickUpResult.NoIslandPermission, placement.pickUp(player(memberId), minion))
    }

    @Test
    @DisplayName("placing past a minion limit is refused")
    fun placingPastMinionLimitRefused() {
        val member = placeAllowed()
        owns(member.uniqueId, 2, "coal")

        assertEquals(
            PlacementService.PlaceResult.MinionLimitReached(coal, 2),
            placement.place(member, MinionState(definition = coal), location)
        )
    }

    @Test
    @DisplayName("placing past a type limit is refused")
    fun placingPastTypeLimitRefused() {
        settings.update(settings.value.copy(typeLimitsEnabled = true, typeLimits = mapOf(MinionType.MINER to 2)))
        val member = placeAllowed()
        owns(member.uniqueId, 2)

        assertEquals(
            PlacementService.PlaceResult.TypeLimitReached(MinionType.MINER, 2),
            placement.place(member, state, location)
        )
    }

    @Test
    @DisplayName("limits count the owner not the placer")
    fun limitsCountOwnerNotPlacer() {
        val member = placeAllowed()
        owns(ownerId, 5)

        assertEquals(
            PlacementService.PlaceResult.LimitReached(5),
            placement.place(member, state.copy(owner = ownerId), location)
        )
    }

    @Test
    @DisplayName("inactive mode never refuses for limits")
    fun inactiveModeNeverRefusesLimits() {
        settings.update(settings.value.copy(overLimit = OverLimitMode.INACTIVE))
        val member = placeAllowed()
        owns(member.uniqueId, 5)
        fillIsland(10)

        assertEquals(PlacementService.PlaceResult.Cancelled, placement.place(member, state, location))
    }
}
