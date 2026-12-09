package com.exanthiax.ecominions.levelling.service

import com.exanthiax.ecominions.levelling.model.LevellingSpec
import com.exanthiax.ecominions.minions.MinionDefinitionFixture
import com.exanthiax.ecominions.minions.model.MinionState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.modules.progression.curve.LevelCurve
import wiki.ecohub.rules.condition.ConditionList

class MinionXpServiceTest {

    private fun typeWith(curve: LevelCurve) = MinionDefinitionFixture.build(
        levelling = LevellingSpec(
            enabled = true,
            curve = curve,
            gainMethods = emptyList(),
            conditions = ConditionList(emptyList()),
            levelUpEffects = null
        )
    )

    private val laddered = typeWith(
        LevelCurve.Requirements(listOf(100.0, 200.0, 300.0), startLevel = 1, configuredMaxLevel = null)
    )

    @Test
    @DisplayName("xp below the requirement banks without levelling")
    fun xpBelowRequirementBanksWithout() {
        val state = MinionState(definition = laddered)

        val result = MinionXpService.progress(state, 40.0)

        assertEquals(1, result.newState.level)
        assertEquals(40.0, result.newState.xp)
        assertNull(result.levelsGained)
    }

    @Test
    @DisplayName("crossing a requirement levels up and keeps the remainder")
    fun crossingRequirementLevelsUp() {
        val state = MinionState(definition = laddered)

        val result = MinionXpService.progress(state, 130.0)

        assertEquals(2, result.newState.level)
        assertEquals(30.0, result.newState.xp)
        assertEquals(2..2, result.levelsGained)
    }

    @Test
    @DisplayName("one grant may cross several levels")
    fun oneGrantMayCrossSeveralLevels() {
        val state = MinionState(definition = laddered)

        val result = MinionXpService.progress(state, 100.0 + 200.0 + 10.0)

        assertEquals(3, result.newState.level)
        assertEquals(10.0, result.newState.xp)
        assertEquals(2..3, result.levelsGained)
    }

    @Test
    fun `xp stops accruing at max level`() {
        val state = MinionState(definition = laddered, storedLevel = 4)

        val result = MinionXpService.progress(state, 5000.0)

        assertEquals(4, result.newState.level)
        assertEquals(0.0, result.newState.xp)
        assertNull(result.levelsGained)
    }

    @Test
    @DisplayName("a non-levelling minion banks nothing")
    fun nonLevellingMinionBanksNothing() {
        val state = MinionState(definition = MinionDefinitionFixture.build())

        val result = MinionXpService.progress(state, 500.0)

        assertEquals(0.0, result.newState.xp)
        assertNull(result.levelsGained)
    }

    @Test
    @DisplayName("a degenerate curve terminates instead of looping")
    fun degenerateCurveTerminates() {
        val zeroed = typeWith(
            LevelCurve.Formula("0", startLevel = 1, configuredMaxLevel = 100) { _, _ -> 0.0 }
        )

        val result = MinionXpService.progress(MinionState(definition = zeroed), 10.0)

        assertEquals(1, result.newState.level)
        assertNull(result.levelsGained)
    }
}
