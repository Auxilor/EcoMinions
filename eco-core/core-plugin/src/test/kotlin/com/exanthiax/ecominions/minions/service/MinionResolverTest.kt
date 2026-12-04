package com.exanthiax.ecominions.minions.service

import com.exanthiax.ecominions.minions.MinionDefinitionFixture
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.UUID
import com.exanthiax.ecominions.api.minion.Minion as ApiMinion
import com.exanthiax.ecominions.api.minion.MinionDefinition as ApiMinionDefinition

class MinionResolverTest {

    private val type = MinionDefinitionFixture.build()
    private val minion = mockk<Minion>(relaxed = true) { every { uuid } returns UUID.randomUUID() }
    private val minions = mockk<MinionService> {
        every { getByUuid(minion.uuid) } returns minion
        every { getByUuid(neq(minion.uuid)) } returns null
        every { getType(type.id) } returns type
        every { getType(neq(type.id)) } returns null
    }
    private val resolver = MinionResolver(minions)

    @Test
    fun `loaded ones resolve`() {
        assertSame(minion, resolver.minion(minion))
        assertSame(minion, resolver.changing(minion))
        assertSame(type, resolver.definition(type))
    }

    @Test
    fun `unknown ones throw`() {
        val stranger = mockk<ApiMinion> { every { uuid } returns UUID.randomUUID() }
        val unknown = mockk<ApiMinionDefinition> { every { id } returns "nope" }

        assertThrows<IllegalArgumentException> { resolver.minion(stranger) }
        assertThrows<IllegalArgumentException> { resolver.definition(unknown) }
    }
}
