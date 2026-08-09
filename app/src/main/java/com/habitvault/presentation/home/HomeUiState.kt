package com.habitvault.presentation.home

import com.habitvault.core.domain.model.EnergyLevel
import com.habitvault.core.domain.model.HabitCategory
import com.habitvault.core.domain.usecase.TodayHabit
import com.habitvault.core.util.HabitInsight

data class HomeUiState(
    val habits: List<TodayHabit> = emptyList(),
    val topInsight: HabitInsight? = null,
    val completionPercentage: Int = 0,
    val totalCurrentStreak: Int = 0,
    val totalLongestStreak: Int = 0,
    val totalCompleted: Int = 0,
    val totalHabits: Int = 0,
    val isLoading: Boolean = false,
    val isDarkTheme: Boolean = false,
    // Category filter
    val selectedCategory: HabitCategory? = null,
    // Energy check-in
    val todayEnergyLevel: EnergyLevel? = null,
    // Search
    val searchQuery: String = "",
) {
    /** Habits filtered by search query and category */
    val filteredHabits: List<TodayHabit> get() {
        var list = habits
        if (searchQuery.isNotBlank()) {
            list = list.filter { it.habit.name.contains(searchQuery, ignoreCase = true) }
        }
        if (selectedCategory != null) {
            list = list.filter { it.habit.category == selectedCategory }
        }
        return list
    }

    /** All categories present in today's habit list */
    val usedCategories: Set<HabitCategory> get() = habits.map { it.habit.category }.toSet()
}
