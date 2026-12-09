package com.exanthiax.ecominions.minions.model

import com.exanthiax.ecominions.levelling.model.LevellingSpec
import com.exanthiax.ecominions.minions.MinionDefinitionFixture
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.modules.progression.curve.LevelCurve
import wiki.ecohub.rules.condition.ConditionList

class MinionDefinitionLevellingTest {

    @Test
    @DisplayName("a type without a levelling block cannot level")
    fun typeWithoutLevellingBlock() {
        val type = MinionDefinitionFixture.build()

        assertFalse(type.levelling.enabled)
        assertEquals(1, type.levelling.maxLevel)
    }

    @Test
    @DisplayName("a levelling type reports the curve's max level")
    fun levellingTypeReportsCurveMax() {
        val type = MinionDefinitionFixture.build(
            levelling = LevellingSpec(
                enabled = true,
                curve = LevelCurve.Requirements(listOf(50.0, 125.0), startLevel = 1, configuredMaxLevel = null),
                gainMethods = emptyList(),
                conditions = ConditionList(emptyList()),
                levelUpEffects = null
            )
        )

        assertEquals(3, type.levelling.maxLevel)
    }
}
