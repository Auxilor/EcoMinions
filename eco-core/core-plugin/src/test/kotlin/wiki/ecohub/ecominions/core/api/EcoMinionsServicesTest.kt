package wiki.ecohub.ecominions.core.api

import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import wiki.ecohub.ecominions.api.fuel.FuelsManager
import wiki.ecohub.ecominions.api.island.IslandsManager
import wiki.ecohub.ecominions.api.menu.MenusManager
import wiki.ecohub.ecominions.api.minion.MinionActionsManager
import wiki.ecohub.ecominions.api.minion.MinionItemsManager
import wiki.ecohub.ecominions.api.minion.MinionLimitsManager
import wiki.ecohub.ecominions.api.minion.MinionPlacementManager
import wiki.ecohub.ecominions.api.minion.MinionsManager
import wiki.ecohub.ecominions.api.upgrade.UpgradesManager

class EcoMinionsServicesTest {

    private val minions = mockk<MinionsManager>()
    private val limits = mockk<MinionLimitsManager>()
    private val items = mockk<MinionItemsManager>()
    private val placement = mockk<MinionPlacementManager>()
    private val actions = mockk<MinionActionsManager>()
    private val upgrades = mockk<UpgradesManager>()
    private val fuels = mockk<FuelsManager>()
    private val menus = mockk<MenusManager>()
    private val islands = mockk<IslandsManager>()
    private val api = EcoMinionsServices(
        MinionManagers(minions, limits, items, placement, actions),
        upgrades,
        fuels,
        menus,
        islands
    )

    @Test
    fun `minion managers are exposed`() {
        assertSame(minions, api.minions())
        assertSame(limits, api.limits())
        assertSame(items, api.items())
        assertSame(placement, api.placement())
        assertSame(actions, api.actions())
    }

    @Test
    fun `other managers are exposed`() {
        assertSame(upgrades, api.upgrades())
        assertSame(fuels, api.fuels())
        assertSame(menus, api.menus())
        assertSame(islands, api.islands())
    }
}
