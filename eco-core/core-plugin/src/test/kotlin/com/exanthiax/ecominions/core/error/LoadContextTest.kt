package com.exanthiax.ecominions.core.error

import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.config.ViolationContext

class LoadContextTest {

    @Test
    @DisplayName("exposes the violation context libreforge compilation needs")
    fun exposesViolationContext() {
        val violations = mockk<ViolationContext>()
        val context = LoadContext(violations, LoadReport())

        assertSame(violations, context.violationContext)
    }
}
