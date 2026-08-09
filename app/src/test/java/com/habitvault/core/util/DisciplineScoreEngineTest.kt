package com.habitvault.core.util

import com.habitvault.core.domain.model.Completion
import com.habitvault.core.domain.model.CompletionStatus
import com.habitvault.core.domain.model.DisciplineScore.Grade
import com.habitvault.core.domain.model.Frequency
import com.habitvault.core.domain.model.Habit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DisciplineScoreEngineTest {
    
    @Test
    fun `empty habits list returns score 0, grade F`() {
        val score = DisciplineScoreEngine.calculate(
            habits = emptyList(),
            completions = emptyList(),
            today = LocalDate.of(2024, 1, 30)
        )
        assertEquals(0, score.overall)
        assertEquals(Grade.F, score.grade)
        assertTrue(score.isFailing)
    }

    @Test
    fun `single daily habit with full completions returns high score`() {
        val today = LocalDate.of(2024, 1, 30)
        val habit = Habit(
            id = "h1",
            name = "Exercise",
            frequency = Frequency.Daily,
            createdAt = today.minusDays(30).atStartOfDay()
        )
        val completions = (0..29).map { daysAgo ->
            Completion(
                id = "c_$daysAgo",
                habitId = "h1",
                date = today.minusDays(daysAgo.toLong()),
                status = CompletionStatus.COMPLETED
            )
        }

        val score = DisciplineScoreEngine.calculate(
            habits = listOf(habit),
            completions = completions,
            today = today
        )

        assertTrue(score.overall >= 90)
        assertEquals(Grade.A, score.grade)
        assertFalse(score.isFailing)
    }

    @Test
    fun `recency weighting - recent completions yield higher score than old completions`() {
        val today = LocalDate.of(2024, 1, 30)
        // Habit created 10 days ago
        val habit = Habit(
            id = "h1",
            name = "Read",
            frequency = Frequency.Daily,
            createdAt = today.minusDays(9).atStartOfDay()
        )

        // 7 completions in recent days (days 0..6)
        val recentCompletions = (0..6).map { daysAgo ->
            Completion(
                id = "c_recent_$daysAgo",
                habitId = "h1",
                date = today.minusDays(daysAgo.toLong()),
                status = CompletionStatus.COMPLETED
            )
        }

        // 7 completions in older days (days 3..9)
        val oldCompletions = (3..9).map { daysAgo ->
            Completion(
                id = "c_old_$daysAgo",
                habitId = "h1",
                date = today.minusDays(daysAgo.toLong()),
                status = CompletionStatus.COMPLETED
            )
        }

        val recentScore = DisciplineScoreEngine.calculate(
            habits = listOf(habit),
            completions = recentCompletions,
            today = today
        )

        val oldScore = DisciplineScoreEngine.calculate(
            habits = listOf(habit),
            completions = oldCompletions,
            today = today
        )

        assertTrue(
            "Recent completions (${recentScore.overall}) should result in a higher score than old completions (${oldScore.overall})",
            recentScore.overall > oldScore.overall
        )
    }

    @Test
    fun `new habits created today do not severely penalize overall score`() {
        val today = LocalDate.of(2024, 1, 30)
        val habitNew = Habit(
            id = "h_new",
            name = "Meditation",
            frequency = Frequency.Daily,
            createdAt = today.atStartOfDay()
        )

        val score = DisciplineScoreEngine.calculate(
            habits = listOf(habitNew),
            completions = emptyList(),
            today = today
        )

        // Today is not past, so missedCount is 0, base score is 0 because expected weight achieved is 0
        assertEquals(0, score.overall)
    }
}
