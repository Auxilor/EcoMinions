package com.exanthiax.ecominions.minions.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class UpgradeCodecTest {

    @Test
    @DisplayName("encoding then decoding preserves every tier")
    fun encodingDecodingPreservesEvery() {
        val upgrades = mapOf("speed" to 3, "capacity" to 1)

        assertEquals(upgrades, UpgradeCodec.decode(UpgradeCodec.encode(upgrades)))
    }

    @Test
    @DisplayName("an empty map encodes to an empty string")
    fun emptyMapEncodesEmptyString() {
        assertEquals("", UpgradeCodec.encode(emptyMap()))
    }

    @Test
    @DisplayName("blank data decodes to no upgrades")
    fun blankDataDecodesNoUpgrades() {
        assertTrue(UpgradeCodec.decode("").isEmpty())
    }

    @Test
    @DisplayName("entries without a tier are dropped")
    fun entriesWithoutTierDropped() {
        assertEquals(mapOf("speed" to 2), UpgradeCodec.decode("speed:2,capacity"))
    }

    @Test
    @DisplayName("entries with a non-numeric tier are dropped")
    fun entriesNonNumericTierDropped() {
        assertEquals(mapOf("speed" to 2), UpgradeCodec.decode("speed:2,fortune:many"))
    }
}
