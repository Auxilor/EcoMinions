package wiki.ecohub.ecominions.minions.service.activity

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.Entity
import org.bukkit.entity.ExperienceOrb
import org.bukkit.entity.Item
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.core.event.EventDispatcher
import wiki.ecohub.ecominions.core.event.RecordingEventDispatcher
import wiki.ecohub.ecominions.effectssystem.MinionTriggerDispatch
import wiki.ecohub.ecominions.minions.MinionDefinitionFixture
import wiki.ecohub.ecominions.minions.model.CollectionSettings
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.ecominions.minions.model.MinionStats
import wiki.ecohub.ecominions.minions.model.MinionStorage
import wiki.ecohub.ecominions.minions.service.ExperienceSink
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.service.WorkAreaEntities
import wiki.ecohub.ecominions.testsupport.FakeItemLookup
import java.util.concurrent.CopyOnWriteArrayList

class CollectionActivityTest {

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

    private val items = CopyOnWriteArrayList<Item>()
    private val orbs = CopyOnWriteArrayList<ExperienceOrb>()
    private val entities = object : WorkAreaEntities {
        @Suppress("UNCHECKED_CAST")
        override fun <T : Entity> find(minion: Minion, type: Class<T>): List<T> = when (type) {
            Item::class.java -> items as List<T>
            ExperienceOrb::class.java -> orbs as List<T>
            else -> emptyList()
        }
    }
    private val sink = mockk<ExperienceSink>(relaxed = true)

    private fun minion(settings: CollectionSettings = CollectionSettings(emptyList(), true), slots: Int = 1) = Minion(
        state = MinionState(definition = MinionDefinitionFixture(
            type = MinionType.COLLECTOR,
            collection = settings
        ).build()),
        entity = mockk<ArmorStand>(relaxed = true),
        storage = MinionStorage(slots) { a, b -> a.type == b.type },
        stats = stats
    )

    private fun dispatch(minion: Minion) = mockk<MinionTriggerDispatch>(relaxed = true) {
        every { storeAndDispatchCollect(minion, any()) } answers { minion.storage.store(secondArg()) }
    }

    private fun activity(
        minion: Minion,
        events: EventDispatcher = RecordingEventDispatcher(),
        isMinionItem: (ItemStack) -> Boolean = { false },
        canWork: (Minion, Block) -> Boolean = { _, _ -> true }
    ) = CollectionActivity(
        entities,
        ActivityServices(dispatch(minion), events, sink) { true },
        isMinionItem,
        canWork = canWork
    )

    @Test
    @DisplayName("leaves items and orbs where the owner cannot build")
    fun leavesItemsOrbsWhereOwner() {
        val subject = minion()
        val dropped = item(ItemStack(Material.COBBLESTONE))
        items += dropped
        orbs += mockk<ExperienceOrb>(relaxed = true) { every { isValid } returns true; every { experience } returns 3 }

        assertEquals(ActivityResult.BUSY, activity(subject, canWork = { _, _ -> false }).act(subject, 0L))

        verify(exactly = 0) { dropped.remove() }
        verify(exactly = 0) { sink.store(any(), 3) }
    }

    private fun item(stack: ItemStack, pickupDelay: Int = 0): Item {
        var current = stack
        return mockk<Item>(relaxed = true).also { mock ->
            every { mock.isValid } returns true
            every { mock.pickupDelay } returns pickupDelay
            every { mock.itemStack } answers { current }
            every { mock.itemStack = any() } answers { current = firstArg() }
        }
    }

    @Test
    @DisplayName("collects a ready item into storage")
    fun collectsReadyItemIntoStorage() {
        val subject = minion()
        val dropped = item(ItemStack(Material.COBBLESTONE, 10))
        items += dropped

        assertEquals(ActivityResult.WORKED, activity(subject).act(subject, 0L))

        assertEquals(10, subject.storage.count { it.type == Material.COBBLESTONE })
        verify { dropped.remove() }
    }

    @Test
    @DisplayName("skips an item that still has a pickup delay")
    fun skipsItemStillPickupDelay() {
        val subject = minion()
        items += item(ItemStack(Material.COBBLESTONE), pickupDelay = 10)

        assertEquals(ActivityResult.BUSY, activity(subject).act(subject, 0L))
    }

    @Test
    fun `skips a minion item`() {
        val subject = minion()
        items += item(ItemStack(Material.ARMOR_STAND))

        assertEquals(
            ActivityResult.BUSY,
            activity(subject, isMinionItem = { it.type == Material.ARMOR_STAND }).act(subject, 0L)
        )
    }

    @Test
    @DisplayName("respects the target item filter")
    fun respectsTargetItemFilter() {
        val subject = minion(CollectionSettings(listOf(FakeItemLookup.testable(Material.DIAMOND)), true))
        items += item(ItemStack(Material.COBBLESTONE))

        assertEquals(ActivityResult.BUSY, activity(subject).act(subject, 0L))
    }

    @Test
    @DisplayName("a stack that only partly fits is split")
    fun stackOnlyPartlyFitsSplit() {
        val subject = minion()
        subject.storage.add(ItemStack(Material.COBBLESTONE, 54))
        val dropped = item(ItemStack(Material.COBBLESTONE, 64))
        items += dropped

        assertEquals(ActivityResult.WORKED, activity(subject).act(subject, 0L))

        assertEquals(54, dropped.itemStack.amount)
        verify(exactly = 0) { dropped.remove() }
    }

    @Test
    fun `absorbs experience orbs`() {
        val subject = minion()
        val first = mockk<ExperienceOrb>(relaxed = true) {
            every { isValid } returns true
            every { experience } returns 3
        }
        val second = mockk<ExperienceOrb>(relaxed = true) {
            every { isValid } returns true
            every { experience } returns 4
        }
        orbs += listOf(first, second)

        assertEquals(ActivityResult.WORKED, activity(subject).act(subject, 0L))

        verify { sink.store(subject, 7) }
        verify { first.remove() }
        verify { second.remove() }
    }

    @Test
    @DisplayName("nothing in range waits with nothing-to-collect")
    fun nothingRangeWaitsNothing() {
        val subject = minion()

        assertEquals(ActivityResult.BUSY, activity(subject).act(subject, 0L))
        assertEquals("nothing-to-collect", subject.blockedReason)
    }

    @Test
    @DisplayName("a cancelled collect event leaves the item")
    fun cancelledCollectEventLeaves() {
        val subject = minion()
        val dropped = item(ItemStack(Material.COBBLESTONE))
        items += dropped

        activity(subject, RecordingEventDispatcher(allow = false)).act(subject, 0L)

        verify(exactly = 0) { dropped.remove() }
        assertEquals(0, subject.storage.count { true })
    }

    @Test
    fun `no offline progress`() {
        val subject = minion()

        assertNull(activity(subject).offlineCycle(subject))
    }
}
