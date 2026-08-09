package com.habitvault.core.domain.model

import java.time.LocalDate

data class Streak(
    val currentStreak: Int,
    val longestStreak: Int,
    val isActive: Boolean,
    val lastCompletedDate: LocalDate?,
) {
    companion object {
        val ZERO = Streak(
            currentStreak = 0,
            longestStreak = 0,
            isActive = false,
            lastCompletedDate = null,
        )
    }
}

data class WeeklyConsistencyStreak(
    val currentWeeks: Int,
    val longestWeeks: Int,
    val thisWeekCount: Int,
    val thisWeekTarget: Int,
    val isActive: Boolean
) {
    companion object {
        val ZERO = WeeklyConsistencyStreak(
            currentWeeks = 0,
            longestWeeks = 0,
            thisWeekCount = 0,
            thisWeekTarget = 0,
            isActive = false
        )
    }
}
