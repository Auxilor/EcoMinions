package com.exanthiax.ecominions.core.error

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class LoadReportTest {

    @Test
    @DisplayName("a clean load reports no violations")
    fun cleanLoadReportsNoViolations() {
        val report = LoadReport()
        report.recordLoaded("minion types", 15)
        report.recordLoaded("upgrades", 10)

        assertEquals("Loaded 15 minion types, 10 upgrades", report.summary())
    }

    @Test
    @DisplayName("violations are counted and surfaced")
    fun violationsCountedSurfaced() {
        val report = LoadReport()
        report.recordLoaded("minion types", 14)
        report.recordViolation()
        report.recordViolation()

        assertEquals(2, report.violationCount)
        assertEquals("Loaded 14 minion types (2 violations - see above)", report.summary())
    }

    @Test
    fun `a single violation is singular`() {
        val report = LoadReport()
        report.recordLoaded("minion types", 14)
        report.recordViolation()

        assertEquals("Loaded 14 minion types (1 violation - see above)", report.summary())
    }

    @Test
    @DisplayName("a reload starts the counts again")
    fun reloadStartsCountsAgain() {
        val report = LoadReport()
        report.recordViolation()
        report.recordLoaded("upgrades", 3)

        report.reset()
        report.recordLoaded("upgrades", 4)

        assertEquals(0, report.violationCount)
        assertEquals("Loaded 4 upgrades", report.summary())
    }

    @Test
    @DisplayName("an empty load says so rather than printing nothing")
    fun emptyLoadSaysSoRatherPrinting() {
        assertEquals("Loaded nothing", LoadReport().summary())
    }
}
