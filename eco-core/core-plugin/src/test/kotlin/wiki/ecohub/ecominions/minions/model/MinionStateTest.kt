package wiki.ecohub.ecominions.minions.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.ecominions.levelling.model.LevellingSpec
import wiki.ecohub.ecominions.minions.MinionDefinitionFixture
import wiki.ecohub.modules.progression.curve.LevelCurve
import wiki.ecohub.rules.condition.ConditionList
import java.util.UUID

class MinionStateTest {

    private val type = MinionDefinitionFixture().build()

    private val levellingType = MinionDefinitionFixture(
        levelling = LevellingSpec(
            enabled = true,
            curve = LevelCurve.Requirements(listOf(50.0, 125.0), startLevel = 1, configuredMaxLevel = null),
            gainMethods = emptyList(),
            conditions = ConditionList(emptyList()),
            levelUpEffects = null
        )
    ).build()

    @Test
    fun `a fresh minion is level one`() {
        assertEquals(1, MinionState(definition = type).level)
    }

    @Test
    @DisplayName("level is one plus the sum of purchased tiers")
    fun levelOnePlusSumPurchasedTiers() {
        val state = MinionState(definition = type)
            .withUpgrade("speed", 3)
            .withUpgrade("capacity", 2)

        assertEquals(6, state.level)
    }

    @Test
    @DisplayName("buying a higher tier replaces the old one instead of stacking")
    fun buyingHigherTierReplacesOldOne() {
        val state = MinionState(definition = type)
            .withUpgrade("speed", 1)
            .withUpgrade("speed", 4)

        assertEquals(4, state.upgradeLevel("speed"))
        assertEquals(5, state.level)
    }

    @Test
    @DisplayName("an unbought upgrade reads as tier zero")
    fun unboughtUpgradeReadsTierZero() {
        assertEquals(0, MinionState(definition = type).upgradeLevel("fortune"))
    }

    @Test
    @DisplayName("states with equal contents are equal despite the byte array")
    fun statesEqualContentsEqual() {
        val first = MinionState(definition = type, inventoryBytes = byteArrayOf(1, 2, 3))
        val second = MinionState(definition = type, inventoryBytes = byteArrayOf(1, 2, 3))

        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
    }

    @Test
    @DisplayName("buying an upgrade does not move the level of a levelling minion")
    fun buyingUpgradeNotMoveLevel() {
        val state = MinionState(definition = levellingType, storedLevel = 2)
            .withUpgrade("speed", 3)

        assertEquals(2, state.level)
    }

    @Test
    @DisplayName("a levelling minion carries its xp")
    fun levellingMinionCarriesXp() {
        val state = MinionState(definition = levellingType).withXp(xp = 30.0, level = 2)

        assertEquals(30.0, state.xp)
        assertEquals(2, state.level)
    }

    @Test
    @DisplayName("a level is clamped to the curve's maximum on read")
    fun levelClampedCurveMaximumRead() {
        val state = MinionState(definition = levellingType, storedLevel = 99)

        assertEquals(3, state.level)
    }

    @Test
    @DisplayName("a non-levelling minion is never at max level")
    fun nonLevellingMinionNeverAtMax() {
        assertFalse(MinionState(definition = type).isAtMaxLevel)
    }

    @Test
    @DisplayName("stored experience is part of equality")
    fun storedExperiencePartEquality() {
        val definition = MinionDefinitionFixture().build()

        assertNotEquals(MinionState(definition), MinionState(definition).withStoredExperience(3))
    }

    @Test
    @DisplayName("withStoredExperience keeps everything else")
    fun withStoredExperienceKeeps() {
        val owner = UUID.randomUUID()
        val state = MinionState(MinionDefinitionFixture().build(), owner = owner, xp = 4.0)

        val updated = state.withStoredExperience(9)

        assertEquals(9, updated.storedExperience)
        assertEquals(owner, updated.owner)
        assertEquals(4.0, updated.xp)
    }
}
