package com.exanthiax.ecominions.core.api

import com.exanthiax.ecominions.api.fuel.FuelsManager
import com.exanthiax.ecominions.api.island.IslandsManager
import com.exanthiax.ecominions.api.menu.MenusManager
import com.exanthiax.ecominions.api.minion.MinionActionsManager
import com.exanthiax.ecominions.api.minion.MinionItemsManager
import com.exanthiax.ecominions.api.minion.MinionLimitsManager
import com.exanthiax.ecominions.api.minion.MinionPlacementManager
import com.exanthiax.ecominions.api.minion.MinionsManager
import com.exanthiax.ecominions.api.upgrade.UpgradesManager
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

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
