package com.habitvault.core.util

import com.habitvault.core.domain.model.Completion
import com.habitvault.core.domain.model.CompletionStatus
import com.habitvault.core.domain.model.Frequency
import com.habitvault.core.domain.model.Habit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MilestoneEngineTest {

    @Test
    fun `evaluating milestones with 1 completion unlocks First Steps`() {
        val today = LocalDate.of(2024, 1, 30)
        val habit = Habit(
            id = "h1",
            name = "Exercise",
            frequency = Frequency.Daily,
            createdAt = today.minusDays(10).atStartOfDay()
        )
        val completions = listOf(
            Completion(id = "c1", habitId = "h1", date = today, status = CompletionStatus.COMPLETED)
        )

        val milestones = MilestoneEngine.evaluateMilestones(listOf(habit), completions, today)

        val firstSteps = milestones.find { it.id == "m_first_steps" }
        val tenClub = milestones.find { it.id == "m_10_club" }

        assertTrue(firstSteps?.isUnlocked == true)
        assertEquals(false, tenClub?.isUnlocked)
    }

    @Test
    fun `evaluating perfect week when all scheduled habits completed in 7 days`() {
        val today = LocalDate.of(2024, 1, 30)
        val habit = Habit(
            id = "h1",
            name = "Read",
            frequency = Frequency.Daily,
            createdAt = today.minusDays(30).atStartOfDay()
        )

        val completions = (0..6).map { i ->
            Completion(
                id = "c_$i",
                habitId = "h1",
                date = today.minusDays(i.toLong()),
                status = CompletionStatus.COMPLETED
            )
        }

        val milestones = MilestoneEngine.evaluateMilestones(listOf(habit), completions, today)
        val perfectWeek = milestones.find { it.id == "m_perfect_week" }
        val unbrokenWeek = milestones.find { it.id == "m_7_day_streak" }

        assertTrue(perfectWeek?.isUnlocked == true)
        assertTrue(unbrokenWeek?.isUnlocked == true)
    }
}
