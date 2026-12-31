package wiki.ecohub.ecominions.minions.ui

import io.mockk.every
import io.mockk.mockk
import org.bukkit.entity.Player
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.modules.menus.menu.Menu
import java.util.concurrent.CopyOnWriteArrayList

class MenuViewersTest {

    private val refreshed = CopyOnWriteArrayList<Pair<Menu, Player>>()
    private val viewers = MenuViewers { menu, player -> refreshed += menu to player }

    private fun player(online: Boolean = true): Player =
        mockk<Player>(relaxed = true).also { every { it.isOnline } returns online }

    @Test
    @DisplayName("a watched menu is refreshed on every tick")
    fun watchedMenuRefreshedEveryTick() {
        val player = player()
        val menu = mockk<Menu>()

        viewers.watch(player, menu)
        viewers.tick()
        viewers.tick()

        assertEquals(listOf(menu to player, menu to player), refreshed)
    }

    @Test
    @DisplayName("a closed menu stops being refreshed")
    fun closedMenuStopsBeingRefreshed() {
        val player = player()
        val menu = mockk<Menu>()

        viewers.watch(player, menu)
        viewers.forget(player, menu)
        viewers.tick()

        assertEquals(emptyList<Pair<Menu, Player>>(), refreshed)
    }

    // Bukkit fires the close of the old inventory after the new one opens.
    @Test
    @DisplayName("closing the previous menu does not stop the one that replaced it")
    fun closingPreviousMenuNotStopOne() {
        val player = player()
        val previous = mockk<Menu>()
        val current = mockk<Menu>()

        viewers.watch(player, previous)
        viewers.watch(player, current)
        viewers.forget(player, previous)
        viewers.tick()

        assertEquals(listOf(current to player), refreshed)
    }

    @Test
    fun `an offline player is dropped`() {
        val player = player(online = false)

        viewers.watch(player, mockk())
        viewers.tick()
        viewers.tick()

        assertEquals(emptyList<Pair<Menu, Player>>(), refreshed)
    }
}
