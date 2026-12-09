package com.exanthiax.ecominions.minions.service

import org.bukkit.Location
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class BlockPositionsTest {

    @Test
    @DisplayName("round trips positive and negative positions")
    fun roundTripsPositiveNegative() {
        for ((x, y, z) in listOf(
            Triple(0, 0, 0),
            Triple(first = 700, second = -61, third = 700),
            Triple(first = -30_000, second = 319, third = -12_345),
            Triple(first = 29_999_999, second = -64, third = -29_999_999)
        )) {
            val unpacked = BlockPositions.unpack(
                null,
                BlockPositions.pack(Location(null, x.toDouble(), y.toDouble(), z.toDouble()))
            )

            assertEquals(
                Triple(first = x, second = y, third = z),
                Triple(first = unpacked.blockX, second = unpacked.blockY, third = unpacked.blockZ)
            )
        }
    }
}
