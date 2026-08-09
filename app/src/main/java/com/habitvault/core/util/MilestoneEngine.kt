package com.habitvault.core.util

import com.habitvault.core.domain.model.Completion
import com.habitvault.core.domain.model.CompletionStatus
import com.habitvault.core.domain.model.Habit
import com.habitvault.core.domain.model.Milestone
import java.time.LocalDate

object MilestoneEngine {

    fun evaluateMilestones(
        habits: List<Habit>,
        completions: List<Completion>,
        today: LocalDate = LocalDate.now()
    ): List<Milestone> {
        val completedList = completions.filter { it.status == CompletionStatus.COMPLETED }
        val totalCompletions = completedList.size

        // Calculate max streak across all habits
        val maxStreak = habits.maxOfOrNull { habit ->
            val habitCompletions = completions.filter { it.habitId == habit.id }
            StreakCalculator.calculate(
                completions = habitCompletions,
                frequency = habit.frequency,
                today = today,
                referenceDate = habit.createdAt.toLocalDate()
            ).longestStreak
        } ?: 0

        // Calculate if any 7-day period was a Perfect Week (100% of scheduled occurrences completed)
        val hasPerfectWeek = checkPerfectWeek(habits, completions, today)

        return listOf(
            Milestone(
                id = "m_first_steps",
                title = "First Steps",
                description = "Completed your first habit",
                iconEmoji = "🌱",
                isUnlocked = totalCompletions >= 1
            ),
            Milestone(
                id = "m_10_club",
                title = "10 Club",
                description = "Reached 10 total completions",
                iconEmoji = "🎯",
                isUnlocked = totalCompletions >= 10
            ),
            Milestone(
                id = "m_50_completions",
                title = "Half-Century",
                description = "Reached 50 total completions",
                iconEmoji = "🔥",
                isUnlocked = totalCompletions >= 50
            ),
            Milestone(
                id = "m_100_completions",
                title = "Centurion",
                description = "Reached 100 total completions",
                iconEmoji = "🏆",
                isUnlocked = totalCompletions >= 100
            ),
            Milestone(
                id = "m_7_day_streak",
                title = "Unbroken Week",
                description = "Maintained a 7-day streak on any habit",
                iconEmoji = "⚡",
                isUnlocked = maxStreak >= 7
            ),
            Milestone(
                id = "m_30_day_streak",
                title = "Iron Consistency",
                description = "Maintained a 30-day streak on any habit",
                iconEmoji = "💎",
                isUnlocked = maxStreak >= 30
            ),
            Milestone(
                id = "m_perfect_week",
                title = "Perfect Week",
                description = "100% completion of all scheduled habits in a 7-day window",
                iconEmoji = "⭐",
                isUnlocked = hasPerfectWeek
            )
        )
    }

    private fun checkPerfectWeek(
        habits: List<Habit>,
        completions: List<Completion>,
        today: LocalDate
    ): Boolean {
        if (habits.isEmpty() || completions.isEmpty()) return false

        val completedKeys = completions
            .filter { it.status == CompletionStatus.COMPLETED }
            .map { "${it.habitId}_${it.date}" }
            .toSet()

        // Check recent 7 days
        val last7Days = (0..6).map { today.minusDays(it.toLong()) }
        var totalScheduled = 0
        var totalCompleted = 0

        for (date in last7Days) {
            for (habit in habits) {
                if (!habit.archived && habit.frequency.isExpectedOn(date, habit.createdAt.toLocalDate())) {
                    totalScheduled++
                    if (completedKeys.contains("${habit.id}_$date")) {
                        totalCompleted++
                    }
                }
            }
        }

        return totalScheduled > 0 && totalScheduled == totalCompleted
    }
}
