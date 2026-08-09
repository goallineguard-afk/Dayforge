package com.habitvault.presentation.home

import com.habitvault.core.domain.model.EnergyLevel
import com.habitvault.core.domain.model.Frequency
import com.habitvault.core.domain.model.Habit
import com.habitvault.core.domain.model.HabitCategory
import com.habitvault.core.domain.model.HabitColor

sealed class HomeUiEvent {
    data class OnAddHabitWithName(val name: String) : HomeUiEvent()
    data class OnCreateHabit(
        val name: String,
        val description: String,
        val frequency: Frequency,
        val color: HabitColor,
        val category: HabitCategory = HabitCategory.OTHER,
        val stackedAfterHabitId: String? = null
    ) : HomeUiEvent()
    data class OnUpdateHabit(
        val habit: Habit,
        val name: String,
        val description: String,
        val frequency: Frequency,
        val color: HabitColor,
        val category: HabitCategory = HabitCategory.OTHER,
        val stackedAfterHabitId: String? = null
    ) : HomeUiEvent()
    data class OnToggleHabit(val habitId: String) : HomeUiEvent()
    data class OnDeleteHabit(val habitId: String) : HomeUiEvent()
    data class OnCategoryFilter(val category: HabitCategory?) : HomeUiEvent()
    data class OnSearchQuery(val query: String) : HomeUiEvent()
    data class OnEnergyCheckin(val level: EnergyLevel) : HomeUiEvent()
    data class OnCreateHabitFromTemplate(val names: List<String>) : HomeUiEvent()
    data object OnThemeToggle : HomeUiEvent()
    data object OnRefresh : HomeUiEvent()
}
