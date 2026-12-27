package com.policyboss.policybosspro.ui.components.datePicker

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class DateConstraintTest {

    private val today = LocalDate.now(ZoneOffset.UTC)
    private fun millis(date: LocalDate) = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    private fun opensOn(start: LocalDate, end: LocalDate): LocalDate =
        Instant.ofEpochMilli(DateConstraint.Between(millis(start), millis(end)).getInitialDisplayedMonthMillis()!!)
            .atZone(ZoneOffset.UTC).toLocalDate()

    @Test
    fun `a range around today opens on today, not on its last month`() {
        assertEquals(today, opensOn(today.minusDays(120), today.plusMonths(2)))
    }

    @Test
    fun `a past or future range opens on its nearest day`() {
        assertEquals(today.minusMonths(6), opensOn(today.minusYears(25), today.minusMonths(6)))
        assertEquals(today.plusDays(5), opensOn(today.plusDays(5), today.plusMonths(2)))
    }
}
