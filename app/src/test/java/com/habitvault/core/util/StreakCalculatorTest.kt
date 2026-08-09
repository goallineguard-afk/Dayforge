package com.habitvault.core.util

import com.habitvault.core.domain.model.Completion
import com.habitvault.core.domain.model.CompletionStatus
import com.habitvault.core.domain.model.Frequency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    @Test
    fun `test daily habit with consecutive completions`() {
        val completions = listOf(
            createCompletion(LocalDate.of(2024, 1, 1)),
            createCompletion(LocalDate.of(2024, 1, 2)),
            createCompletion(LocalDate.of(2024, 1, 3))
        )
        val streak = StreakCalculator.calculate(
            completions = completions,
            frequency = Frequency.Daily,
            today = LocalDate.of(2024, 1, 3),
            referenceDate = LocalDate.of(2024, 1, 1)
        )
        assertEquals(3, streak.currentStreak)
        assertTrue(streak.isActive)
    }

    @Test
    fun `test daily habit with gap breaks streak`() {
        val completions = listOf(
            createCompletion(LocalDate.of(2024, 1, 1)),
            createCompletion(LocalDate.of(2024, 1, 3)) // Gap on Jan 2
        )
        val streak = StreakCalculator.calculate(
            completions = completions,
            frequency = Frequency.Daily,
            today = LocalDate.of(2024, 1, 3),
            referenceDate = LocalDate.of(2024, 1, 1)
        )
        assertEquals(1, streak.currentStreak)
        assertEquals(1, streak.longestStreak)
    }

    @Test
    fun `active habit paused for 10 days then resumed preserves unbroken streak`() {
        // 5 consecutive completed days (Jan 1 .. Jan 5)
        val beforePause = (1..5).map { day -> createCompletion(LocalDate.of(2024, 1, day)) }
        // Paused period: Jan 6 .. Jan 15 (10 days)
        val pausedDays = (6..15).map { day -> LocalDate.of(2024, 1, day) }.toSet()
        // Resumed and completed on Jan 16
        val afterResume = listOf(createCompletion(LocalDate.of(2024, 1, 16)))

        val allCompletions = beforePause + afterResume

        val streak = StreakCalculator.calculate(
            completions = allCompletions,
            frequency = Frequency.Daily,
            today = LocalDate.of(2024, 1, 16),
            referenceDate = LocalDate.of(2024, 1, 1),
            pausedDates = pausedDays
        )

        // 5 completions before pause + 1 completion after resume = 6 consecutive streak days
        assertEquals(6, streak.currentStreak)
        assertTrue(streak.isActive)
    }

    @Test
    fun `test empty completions returns zero`() {
        val streak = StreakCalculator.calculate(
            completions = emptyList(),
            frequency = Frequency.Daily,
            today = LocalDate.now(),
            referenceDate = LocalDate.now()
        )
        assertEquals(0, streak.currentStreak)
    }

    private fun createCompletion(date: LocalDate): Completion {
        return Completion(
            id = "c_${date}",
            habitId = "h1",
            date = date,
            status = CompletionStatus.COMPLETED
        )
    }
}
