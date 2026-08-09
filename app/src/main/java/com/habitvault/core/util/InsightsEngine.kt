package com.habitvault.core.util

import com.habitvault.core.domain.model.Completion
import com.habitvault.core.domain.model.CompletionStatus
import com.habitvault.core.domain.model.Habit
import java.time.DayOfWeek
import java.time.LocalDate

data class HabitInsight(
    val title: String,
    val description: String,
    val iconType: InsightIconType = InsightIconType.LIGHTNING
)

enum class InsightIconType { FIRE, LIGHTNING, TARGET, STAR }

object InsightsEngine {
    fun generateInsights(
        habits: List<Habit>,
        completions: List<Completion>,
        today: LocalDate = LocalDate.now()
    ): List<HabitInsight> {
        if (habits.isEmpty()) {
            return listOf(
                HabitInsight(
                    "Welcome to HabitVault",
                    "Add your first habit to begin tracking consistency and unlocking personalized insights.",
                    InsightIconType.STAR
                )
            )
        }

        val insights = mutableListOf<HabitInsight>()
        val completedList = completions.filter { it.status == CompletionStatus.COMPLETED }

        if (completedList.isNotEmpty()) {
            // Find most active day of week
            val dayCounts = completedList.groupBy { it.date.dayOfWeek }
            val bestDay = dayCounts.maxByOrNull { it.value.size }?.key
            if (bestDay != null) {
                val dayName = bestDay.name.lowercase().replaceFirstChar { it.uppercase() }
                insights.add(
                    HabitInsight(
                        "Peak Performance Day",
                        "You complete the most habits on ${dayName}s! Keep the momentum going.",
                        InsightIconType.FIRE
                    )
                )
            }
        }

        // Recent 7-day consistency
        val last7Days = (0..6).map { today.minusDays(it.toLong()) }
        val recentCompletions = completedList.count { it.date in last7Days }
        if (recentCompletions >= 5) {
            insights.add(
                HabitInsight(
                    "On a Roll!",
                    "You've logged $recentCompletions completions in the past 7 days. Consistency is key!",
                    InsightIconType.LIGHTNING
                )
            )
        } else {
            insights.add(
                HabitInsight(
                    "Building Momentum",
                    "Focus on small daily wins to boost your overall Discipline Score.",
                    InsightIconType.TARGET
                )
            )
        }

        return insights
    }
}
