package com.habitvault.core.util

import com.habitvault.core.domain.model.Completion
import com.habitvault.core.domain.model.CompletionStatus
import com.habitvault.core.domain.model.Frequency
import com.habitvault.core.domain.model.Streak
import java.time.LocalDate

object StreakCalculator {
    fun calculate(
        completions: List<Completion>,
        frequency: Frequency,
        today: LocalDate = LocalDate.now(),
        referenceDate: LocalDate = LocalDate.of(2024, 1, 1),
        pausedDates: Set<LocalDate> = emptySet()
    ): Streak {
        val completedDates = completions
            .filter { it.status == CompletionStatus.COMPLETED }
            .map { it.date }
            .distinct()
            .sortedDescending()

        if (completedDates.isEmpty()) {
            return Streak.ZERO
        }

        val currentStreak = calculateCurrentStreak(completedDates, frequency, today, referenceDate, pausedDates)
        val longestStreak = calculateLongestStreak(completedDates, frequency, referenceDate, today, pausedDates)
        val isActive = currentStreak > 0

        return Streak(
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            isActive = isActive,
            lastCompletedDate = completedDates.firstOrNull()
        )
    }

    private fun calculateCurrentStreak(
        completedDates: List<LocalDate>,
        frequency: Frequency,
        today: LocalDate,
        referenceDate: LocalDate,
        pausedDates: Set<LocalDate>
    ): Int {
        val completedSet = completedDates.toSet()
        var streak = 0
        var checkDate = today

        fun isExpected(date: LocalDate): Boolean {
            if (pausedDates.contains(date)) return false
            return frequency.isExpectedOn(date, referenceDate)
        }

        if (completedSet.contains(checkDate)) {
            streak++
            checkDate = checkDate.minusDays(1)
        } else if (isExpected(checkDate)) {
            // Today is scheduled but not completed yet -> streak from yesterday remains active
            checkDate = checkDate.minusDays(1)
        } else {
            // Not scheduled or paused -> does not break streak
            checkDate = checkDate.minusDays(1)
        }

        while (true) {
            if (completedSet.contains(checkDate)) {
                streak++
                checkDate = checkDate.minusDays(1)
            } else if (isExpected(checkDate)) {
                break
            } else {
                checkDate = checkDate.minusDays(1)
            }
            if (java.time.temporal.ChronoUnit.DAYS.between(checkDate, today) > 3650) break
        }

        return streak
    }

    private fun calculateLongestStreak(
        completedDates: List<LocalDate>,
        frequency: Frequency,
        referenceDate: LocalDate,
        today: LocalDate,
        pausedDates: Set<LocalDate>
    ): Int {
        if (completedDates.isEmpty()) return 0
        val minDate = completedDates.minOrNull() ?: return 0
        val completedSet = completedDates.toSet()

        fun isExpected(date: LocalDate): Boolean {
            if (pausedDates.contains(date)) return false
            return frequency.isExpectedOn(date, referenceDate)
        }

        var longest = 0
        var current = 0
        var checkDate = minDate

        while (!checkDate.isAfter(today)) {
            if (completedSet.contains(checkDate)) {
                current++
                longest = maxOf(longest, current)
            } else if (isExpected(checkDate)) {
                if (checkDate != today) {
                    current = 0
                }
            }
            checkDate = checkDate.plusDays(1)
        }
        return maxOf(longest, current)
    }
    
    fun calculateWeeklyConsistency(
        completions: List<Completion>,
        timesPerWeek: Int,
        today: LocalDate = LocalDate.now(),
        pausedDates: Set<LocalDate> = emptySet()
    ): com.habitvault.core.domain.model.WeeklyConsistencyStreak {
        val completedDates = completions
            .filter { it.status == CompletionStatus.COMPLETED }
            .map { it.date }
            .distinct()
            .toSet()

        if (completedDates.isEmpty() && pausedDates.isEmpty()) {
            return com.habitvault.core.domain.model.WeeklyConsistencyStreak.ZERO
        }

        val minDate = (completedDates + pausedDates).minOrNull() ?: today
        var currentWeekStart = today.minusDays(today.dayOfWeek.value.toLong() - 1) // Monday

        var currentWeeks = 0
        var longestWeeks = 0
        var currentStreak = 0

        var checkWeekStart = minDate.minusDays(minDate.dayOfWeek.value.toLong() - 1)
        
        var thisWeekCount = 0
        var thisWeekTarget = timesPerWeek

        while (!checkWeekStart.isAfter(currentWeekStart)) {
            val weekEnd = checkWeekStart.plusDays(6)
            var count = 0
            var pausedCount = 0
            
            for (i in 0..6L) {
                val d = checkWeekStart.plusDays(i)
                if (d.isAfter(today)) break
                if (pausedDates.contains(d)) {
                    pausedCount++
                } else if (completedDates.contains(d)) {
                    count++
                }
            }
            
            // Adjust target if paused days > 0
            val effectiveTarget = maxOf(1, timesPerWeek - pausedCount)
            val isCurrentWeek = checkWeekStart == currentWeekStart
            
            if (isCurrentWeek) {
                thisWeekCount = count
                thisWeekTarget = effectiveTarget
            }

            val isSuccessful = count >= effectiveTarget
            
            if (isSuccessful) {
                currentStreak++
                longestWeeks = maxOf(longestWeeks, currentStreak)
            } else {
                if (!isCurrentWeek) {
                    currentStreak = 0
                }
            }

            if (isCurrentWeek) {
                currentWeeks = currentStreak
            }

            checkWeekStart = checkWeekStart.plusWeeks(1)
        }

        return com.habitvault.core.domain.model.WeeklyConsistencyStreak(
            currentWeeks = currentWeeks,
            longestWeeks = longestWeeks,
            thisWeekCount = thisWeekCount,
            thisWeekTarget = thisWeekTarget,
            isActive = currentWeeks > 0
        )
    }
}
