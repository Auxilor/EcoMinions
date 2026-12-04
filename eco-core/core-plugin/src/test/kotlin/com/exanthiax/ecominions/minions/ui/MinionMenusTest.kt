package com.exanthiax.ecominions.minions.ui

import com.exanthiax.ecominions.minions.service.Minion
import com.exanthiax.ecominions.minions.service.MinionResolver
import com.exanthiax.ecominions.minions.service.MinionService
import com.exanthiax.ecominions.upgrades.ui.UpgradeListMenu
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.bukkit.entity.Player
import org.junit.jupiter.api.Test
import java.util.UUID

class MinionMenusTest {

    private val minion = mockk<Minion>(relaxed = true) { every { uuid } returns UUID.randomUUID() }
    private val player = mockk<Player>(relaxed = true)
    private val mainMenu = mockk<MainMenu>(relaxed = true)
    private val upgradeListMenu = mockk<UpgradeListMenu>(relaxed = true)
    private val typeSelectMenu = mockk<TypeSelectMenu>(relaxed = true)
    private val minions = mockk<MinionService> { every { getByUuid(minion.uuid) } returns minion }
    private val menus =
        MinionMenus(mainMenu, upgradeListMenu, typeSelectMenu, MinionResolver(minions), mockk(relaxed = true))

    @Test
    fun `minion menus open`() {
        menus.openMain(player, minion)
        menus.openUpgrades(player, minion)

        verify { mainMenu.open(player, minion) }
        verify { upgradeListMenu.open(player, minion) }
    }

    @Test
    fun `type select opens`() {
        menus.openTypeSelect(player)

        verify { typeSelectMenu.open(player) }
    }

    @Test
    fun `closing closes`() {
        menus.close(player)

        verify { player.closeInventory() }
    }
}
