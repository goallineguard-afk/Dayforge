package com.habitvault.core.domain.usecase

import com.habitvault.core.domain.model.CompletionStatus
import com.habitvault.core.domain.model.Frequency
import com.habitvault.core.domain.model.Habit
import com.habitvault.core.domain.model.Streak
import com.habitvault.core.domain.model.WeeklyConsistencyStreak
import com.habitvault.core.domain.repository.CompletionRepository
import com.habitvault.core.domain.repository.HabitRepository
import com.habitvault.core.util.StreakCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import javax.inject.Inject

class GetTodayHabitsUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
    private val completionRepository: CompletionRepository,
) {
    operator fun invoke(today: LocalDate = LocalDate.now()): Flow<List<TodayHabit>> {
        return combine(
            habitRepository.getAllHabits(),
            completionRepository.getCompletionsForDate(today)
        ) { habits, todayCompletions ->
            val expectedHabits = habits.filter { habit ->
                !habit.archived && habit.frequency.isExpectedOn(today, habit.createdAt.toLocalDate())
            }

            expectedHabits.map { habit ->
                val isCompleted = todayCompletions.any {
                    it.habitId == habit.id && it.status == CompletionStatus.COMPLETED
                }

                val fullCompletions = completionRepository.getCompletionsForHabitSuspend(habit.id)

                if (habit.frequency is Frequency.TimesPerWeek) {
                    // Weekly consistency mode — count successful weeks, not days
                    val weeklyStreak = StreakCalculator.calculateWeeklyConsistency(
                        completions = fullCompletions,
                        timesPerWeek = habit.frequency.timesPerWeek,
                        today = today
                    )
                    TodayHabit(
                        habit = habit,
                        isCompleted = isCompleted,
                        streak = Streak.ZERO,  // Not used for TimesPerWeek
                        weeklyConsistency = weeklyStreak
                    )
                } else {
                    val streak = StreakCalculator.calculate(
                        completions = fullCompletions,
                        frequency = habit.frequency,
                        today = today,
                        referenceDate = habit.createdAt.toLocalDate()
                    )
                    TodayHabit(habit = habit, isCompleted = isCompleted, streak = streak)
                }
            }
        }
    }
}

data class TodayHabit(
    val habit: Habit,
    val isCompleted: Boolean,
    val streak: Streak,
    val weeklyConsistency: WeeklyConsistencyStreak? = null,
) {
    /** True if this habit uses weekly consistency tracking instead of daily streaks */
    val isWeeklyConsistency: Boolean get() = weeklyConsistency != null
}
