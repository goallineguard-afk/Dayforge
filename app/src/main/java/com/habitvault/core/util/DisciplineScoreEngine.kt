package com.habitvault.core.util

import com.habitvault.core.domain.model.Completion
import com.habitvault.core.domain.model.CompletionStatus
import com.habitvault.core.domain.model.DisciplineScore
import com.habitvault.core.domain.model.DisciplineScore.Grade
import com.habitvault.core.domain.model.Habit
import com.habitvault.core.domain.model.HabitScore
import com.habitvault.core.domain.model.HabitScore.Trend
import java.time.LocalDate
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * DisciplineScoreEngine calculates a global user discipline score and individual habit scores.
 *
 * Mathematical Model:
 * 1. Base Logic: If habits list is empty, overall score is 0, grade is F, and isFailing is true.
 * 2. Bounded Calculation: The final score for each habit is strictly coerced between 0.0 and 100.0.
 * 3. Expected Days: Only evaluated starting from maxOf(windowStart, habit.createdAt.toLocalDate()) up to today.
 *    This ensures new habits do not severely penalize the user for days before the habit existed.
 * 4. Recency Weighting for Completions:
 *    - 50% weight is applied to completed expected days in the last 7 days.
 *    - 30% weight is applied to completed expected days in days 8-14.
 *    - 20% weight is applied to completed expected days in older days of the window.
 *    This is calculated by assigning a weight of 0.5, 0.3, or 0.2 to each expected day depending on its age.
 *    The base score is (Achieved Weight / Expected Weight) * 100.
 * 5. Miss Penalty: (Missed Days ^ 2) * 2 is subtracted from the weighted base score.
 */
object DisciplineScoreEngine {
    private const val PASSING_THRESHOLD = 70
    private const val WINDOW_DAYS_DEFAULT = 30

    fun calculate(
        habits: List<Habit>,
        completions: List<Completion>,
        today: LocalDate = LocalDate.now(),
        windowDays: Int = WINDOW_DAYS_DEFAULT
    ): DisciplineScore {
        if (habits.isEmpty()) {
            return DisciplineScore(
                overall = 0, grade = Grade.F,
                breakdown = emptyList(), isFailing = true, windowDays = windowDays
            )
        }

        val windowStart = today.minusDays(windowDays.toLong() - 1)
        val completionsByHabit = completions.groupBy { it.habitId }

        val habitScores = habits.map { habit ->
            val habitCompletions = completionsByHabit[habit.id] ?: emptyList()
            calculateHabitScore(habit, habitCompletions, windowStart, today)
        }

        val overallScore = habitScores.map { it.score }.average().roundToInt()

        return DisciplineScore(
            overall = overallScore,
            grade = Grade.fromScore(overallScore),
            breakdown = habitScores,
            isFailing = overallScore < PASSING_THRESHOLD,
            windowDays = windowDays
        )
    }

    private fun calculateHabitScore(
        habit: Habit,
        completions: List<Completion>,
        windowStart: LocalDate,
        today: LocalDate
    ): HabitScore {
        val completedDates = completions
            .filter { it.status == CompletionStatus.COMPLETED }
            .map { it.date }
            .toSet()

        val missedDatesFromCompletions = completions
            .filter { it.status == CompletionStatus.MISSED }
            .map { it.date }
            .toSet()

        var expectedDaysCount = 0
        var actualCompletionsCount = 0
        var missedCount = 0

        var expectedWeight = 0.0
        var achievedWeight = 0.0

        val last7Days = (0..6).map { today.minusDays(it.toLong()) }.toSet()
        val last14Days = (0..13).map { today.minusDays(it.toLong()) }.toSet()

        fun getWeight(date: LocalDate): Double {
            return when {
                date in last7Days -> 0.5
                date in last14Days -> 0.3
                else -> 0.2
            }
        }

        var date = maxOf(windowStart, habit.createdAt.toLocalDate())
        while (!date.isAfter(today)) {
            if (habit.frequency.isExpectedOn(date, habit.createdAt.toLocalDate())) {
                expectedDaysCount++
                val dayWeight = getWeight(date)
                expectedWeight += dayWeight

                when {
                    completedDates.contains(date) -> {
                        actualCompletionsCount++
                        achievedWeight += dayWeight
                    }
                    missedDatesFromCompletions.contains(date) -> missedCount++
                    date.isBefore(today) -> missedCount++
                }
            }
            date = date.plusDays(1)
        }

        if (expectedDaysCount == 0 || expectedWeight == 0.0) {
            return HabitScore(
                habitId = habit.id, score = 0.0, trend = Trend.STABLE,
                completionRate = 0.0, missedCount = 0
            )
        }

        val baseScore = (achievedWeight / expectedWeight) * 100
        val missPenalty = missedCount.toDouble().pow(2) * 2
        val rawScore = baseScore - missPenalty
        val finalScore = rawScore.coerceIn(0.0, 100.0)
        
        val trend = calculateTrend(completedDates, today)
        val completionRate = (actualCompletionsCount.toDouble() / expectedDaysCount) * 100

        return HabitScore(
            habitId = habit.id, score = finalScore, trend = trend,
            completionRate = completionRate, missedCount = missedCount
        )
    }

    private fun calculateTrend(completedDates: Set<LocalDate>, today: LocalDate): Trend {
        val last7 = (0..6).map { today.minusDays(it.toLong()) }
        val prev7 = (7..13).map { today.minusDays(it.toLong()) }

        val last7Count = last7.count { it in completedDates }
        val prev7Count = prev7.count { it in completedDates }
        val diff = last7Count - prev7Count

        return when {
            diff >= 2 -> Trend.IMPROVING
            diff <= -2 -> Trend.DECLINING
            else -> Trend.STABLE
        }
    }
}
