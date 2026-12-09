package com.exanthiax.ecominions.minions.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class KillSampleTest {
    @Test
    @DisplayName("the sample keeps the newest ten")
    fun sampleKeepsNewestTen() {
        val sample = (1..12).fold(emptyList<KillRecord>()) { kept, experience ->
            KillSample.append(kept, KillRecord(emptyList(), experience))
        }

        assertEquals((3..12).toList(), sample.map { it.experience })
    }
}
