package wiki.ecohub.ecominions.minions.service

import io.mockk.every
import io.mockk.mockk
import org.bukkit.Material
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import wiki.ecohub.ecominions.api.event.MinionDepositEvent
import wiki.ecohub.ecominions.core.event.RecordingEventDispatcher
import wiki.ecohub.ecominions.fuel.model.Fuel
import wiki.ecohub.ecominions.fuel.service.FuelService
import wiki.ecohub.ecominions.minions.MinionDefinitionFixture
import wiki.ecohub.ecominions.minions.model.BreederSettings
import wiki.ecohub.ecominions.minions.model.FeederSettings
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.ecominions.minions.model.MinionStats
import wiki.ecohub.ecominions.minions.model.MinionStorage
import wiki.ecohub.ecominions.testsupport.FakeItemLookup
import java.util.concurrent.CopyOnWriteArrayList

class MinionInputTest {

    private val stats = MinionStats(
        MinionDefinition.BaseStats(
            speedTicks = "20",
            efficiencyTicks = "5",
            radius = "2",
            storageSlots = "1",
            maxStorageSlots = "54",
            hardSlotCap = 54,
            regenDelayTicks = "60"
        ),
        level = 1
    )

    private val saved = CopyOnWriteArrayList<Minion>()

    private val coal = Fuel(
        id = "coal",
        displayName = "Coal",
        itemLookup = "coal",
        durationTicks = 1_000L,
        speedMultiplier = 1.0
    )
    private val fuels = mockk<FuelService> {
        every { matching(any()) } answers { coal.takeIf { firstArg<ItemStack>().type == Material.COAL } }
    }

    private val events = RecordingEventDispatcher()
    private val input = inputWith(events)
    private val player = mockk<Player>(relaxed = true)

    private fun inputWith(dispatcher: RecordingEventDispatcher) = MinionInput(fuels, { saved += it }, dispatcher)

    private fun minion(definition: MinionDefinition, slots: Int = 1): Minion = Minion(
        state = MinionState(definition = definition),
        entity = mockk<ArmorStand>(relaxed = true),
        storage = MinionStorage(slots) { a, b -> a.type == b.type },
        stats = stats
    )

    private fun feeder() = minion(MinionDefinitionFixture(feeder = FeederSettings(listOf("coal"))).build())

    private fun breeder() = minion(
        MinionDefinitionFixture(
            breeder = BreederSettings(emptyList(), listOf(FakeItemLookup.testable(Material.WHEAT)), "8")
        ).build()
    )

    @Test
    fun `refuses items off the list`() {
        val subject = feeder()

        assertEquals(MinionInput.Deposit.Refused, input.deposit(player, subject, ItemStack(Material.BLAZE_ROD, 5)))

        assertEquals(0, subject.storage.used)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `accepts listed fuel and food`() {
        assertTrue(input.accepts(feeder().state.definition, ItemStack(Material.COAL)))
        assertTrue(input.accepts(breeder().state.definition, ItemStack(Material.WHEAT)))
        assertFalse(input.accepts(breeder().state.definition, ItemStack(Material.COAL)))
    }

    @Test
    fun `deposit keeps the leftover`() {
        val subject = breeder()
        subject.storage.add(ItemStack(Material.WHEAT, 60))

        assertEquals(MinionInput.Deposit.Accepted(4), input.deposit(player, subject, ItemStack(Material.WHEAT, 10)))

        assertEquals(64, subject.storage.getItem(0)?.amount)
        assertEquals(listOf(subject), saved)
    }

    @Test
    fun `cancelled deposit is a no-op`() {
        val subject = breeder()
        val cancelling = inputWith(RecordingEventDispatcher(allow = false))

        assertEquals(MinionInput.Deposit.Cancelled, cancelling.deposit(player, subject, ItemStack(Material.WHEAT, 10)))

        assertEquals(0, subject.storage.used)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `a full minion accepts nothing`() {
        val subject = breeder()
        subject.storage.add(ItemStack(Material.WHEAT, 64))

        assertEquals(MinionInput.Deposit.Accepted(0), input.deposit(player, subject, ItemStack(Material.WHEAT, 10)))
        assertTrue(saved.isEmpty())
        assertTrue(events.events.isEmpty())
    }

    @Test
    fun `deposit event has fit amount`() {
        val subject = breeder()
        subject.storage.add(ItemStack(Material.WHEAT, 60))

        input.deposit(player, subject, ItemStack(Material.WHEAT, 10))

        assertEquals(4, events.last<MinionDepositEvent>().item.amount)
    }

    @Test
    fun `deposit event carries the item`() {
        val subject = breeder()

        input.deposit(player, subject, ItemStack(Material.WHEAT, 10))

        val event = events.last<MinionDepositEvent>()
        assertSame(player, event.player)
        assertSame(subject, event.minion)
        assertEquals(10, event.item.amount)
    }

    @Test
    fun `refused item fires no event`() {
        input.deposit(player, feeder(), ItemStack(Material.BLAZE_ROD, 5))

        assertTrue(events.events.isEmpty())
    }

    @Test
    fun `a miner takes no input`() {
        assertFalse(input.takesInput(MinionDefinitionFixture().build()))
        assertTrue(input.takesInput(feeder().state.definition))
        assertTrue(input.takesInput(breeder().state.definition))
    }
}
