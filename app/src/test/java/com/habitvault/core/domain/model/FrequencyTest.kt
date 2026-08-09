package com.habitvault.core.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FrequencyTest {

    @Test
    fun `Daily isExpectedOn returns true for any date`() {
        val frequency = Frequency.Daily
        val date = LocalDate.of(2024, 1, 1)
        assertTrue(frequency.isExpectedOn(date))
    }

    @Test
    fun `SpecificDays isExpectedOn matches correct days`() {
        val frequency = Frequency.SpecificDays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY))
        val monday = LocalDate.of(2024, 1, 1) // Jan 1, 2024 is Monday
        val tuesday = LocalDate.of(2024, 1, 2)
        val wednesday = LocalDate.of(2024, 1, 3)

        assertTrue(frequency.isExpectedOn(monday))
        assertFalse(frequency.isExpectedOn(tuesday))
        assertTrue(frequency.isExpectedOn(wednesday))
    }

    @Test
    fun `Interval isExpectedOn works across year boundaries`() {
        val frequency = Frequency.Interval(2) // Every 2 days
        val refDate = LocalDate.of(2023, 12, 30)
        
        val dec30 = LocalDate.of(2023, 12, 30) // Day 0 -> expected
        val dec31 = LocalDate.of(2023, 12, 31) // Day 1 -> not expected
        val jan1 = LocalDate.of(2024, 1, 1)   // Day 2 -> expected

        assertTrue(frequency.isExpectedOn(dec30, refDate))
        assertFalse(frequency.isExpectedOn(dec31, refDate))
        assertTrue(frequency.isExpectedOn(jan1, refDate))
    }
}
