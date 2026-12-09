package com.exanthiax.ecominions.minions.service.behaviour

import com.exanthiax.ecominions.api.minion.MinionType
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class MinionBehavioursTest {

    private val miner = mockk<MinerBehaviour>()
    private val woodcutter = mockk<WoodcutterBehaviour>()
    private val farmer = mockk<FarmerBehaviour>()
    private val behaviours = MinionBehaviours(miner, woodcutter, farmer)

    @Test
    @DisplayName("maps each type to its behaviour")
    fun mapsEachTypeBehaviour() {
        assertSame(miner, behaviours[MinionType.MINER])
        assertSame(woodcutter, behaviours[MinionType.WOODCUTTER])
        assertSame(farmer, behaviours[MinionType.FARMER])
    }

    @Test
    @DisplayName("every block type has a behaviour")
    fun everyBlockTypeBehaviour() {
        for (type in listOf(MinionType.MINER, MinionType.WOODCUTTER, MinionType.FARMER)) {
            assertNotNull(behaviours[type], "no behaviour for $type")
        }
    }

    @Test
    @DisplayName("types that break no blocks have no behaviour")
    fun typesBreakNoBlocksNoBehaviour() {
        for (type in listOf(MinionType.SLAYER, MinionType.FISHING, MinionType.COLLECTOR)) {
            assertThrows(IllegalStateException::class.java) { behaviours[type] }
        }
    }
}
