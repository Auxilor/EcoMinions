package wiki.ecohub.ecominions.levelling.model

import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.config.Config
import wiki.ecohub.rules.argument.EffectArgumentList
import wiki.ecohub.rules.condition.ConditionList
import wiki.ecohub.rules.filter.FilterList
import wiki.ecohub.rules.trigger.DispatchedTrigger
import wiki.ecohub.rules.trigger.Trigger
import wiki.ecohub.rules.trigger.TriggerData

class MinionCounterTest {

    private val trigger = mockk<Trigger>(relaxed = true)
    private val otherTrigger = mockk<Trigger>(relaxed = true)
    private val config = mockk<Config>(relaxed = true)

    private fun dispatch(
        firing: Trigger = trigger,
        value: Double = 4.0
    ): DispatchedTrigger {
        val data = mockk<TriggerData>(relaxed = true)
        every { data.value } returns value

        val dispatched = mockk<DispatchedTrigger>(relaxed = true)
        every { dispatched.trigger } returns firing
        every { dispatched.data } returns data
        return dispatched
    }

    private fun counter(
        multiplier: String? = null,
        value: String? = null,
        filters: FilterList = FilterList(emptyList()),
        conditions: ConditionList = ConditionList(emptyList())
    ) = MinionCounter(
        trigger = trigger,
        config = config,
        requirements = MinionCounter.Requirements(conditions, filters, EffectArgumentList(emptyList())),
        amount = MinionCounter.Amount(multiplierExpression = multiplier, valueExpression = value) { expression, _ ->
            expression.toDouble()
        }
    )

    @Test
    @DisplayName("a bare counter grants the trigger value")
    fun bareCounterGrantsTriggerValue() {
        assertEquals(4.0, counter().amountFor(dispatch()))
    }

    @Test
    @DisplayName("a multiplier scales the trigger value")
    fun multiplierScalesTriggerValue() {
        assertEquals(10.0, counter(multiplier = "2.5").amountFor(dispatch()))
    }

    @Test
    @DisplayName("a value expression ignores the trigger value")
    fun valueExpressionIgnoresTrigger() {
        assertEquals(7.0, counter(value = "7").amountFor(dispatch(value = 100.0)))
    }

    @Test
    @DisplayName("a counter does not apply to a different trigger")
    fun counterNotApplyDifferent() {
        assertNull(counter().amountFor(dispatch(firing = otherTrigger)))
    }

    @Test
    @DisplayName("a counter does not apply when a filter rejects")
    fun counterNotApplyFilterRejects() {
        val rejecting = mockk<FilterList>(relaxed = true)
        every { rejecting.isMet(any()) } returns false

        assertNull(counter(filters = rejecting).amountFor(dispatch()))
    }

    @Test
    @DisplayName("a counter does not apply when a condition rejects")
    fun counterNotApplyCondition() {
        val rejecting = mockk<ConditionList>(relaxed = true)
        every { rejecting.areMetAndTrigger(any()) } returns false

        assertNull(counter(conditions = rejecting).amountFor(dispatch()))
    }
}
