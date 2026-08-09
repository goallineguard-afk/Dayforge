package com.habitvault.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habitvault.core.domain.model.EnergyLevel
import com.habitvault.core.domain.model.EnergyLog
import com.habitvault.core.domain.model.Frequency
import com.habitvault.core.domain.model.Habit
import com.habitvault.core.domain.model.HabitCategory
import com.habitvault.core.domain.model.HabitColor
import com.habitvault.core.domain.repository.CompletionRepository
import com.habitvault.core.domain.repository.EnergyRepository
import com.habitvault.core.domain.repository.HabitRepository
import com.habitvault.core.domain.usecase.GetTodayHabitsUseCase
import com.habitvault.core.domain.usecase.ToggleHabitCompletionUseCase
import com.habitvault.core.util.InsightsEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getTodayHabitsUseCase: GetTodayHabitsUseCase,
    private val toggleHabitCompletionUseCase: ToggleHabitCompletionUseCase,
    private val habitRepository: HabitRepository,
    private val completionRepository: CompletionRepository,
    private val energyRepository: EnergyRepository,
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow<HabitCategory?>(null)
    private val _searchQuery = MutableStateFlow("")

    val uiState: StateFlow<HomeUiState> = combine(
        getTodayHabitsUseCase(),
        habitRepository.getAllHabits(),
        completionRepository.getAllCompletions(),
        _selectedCategory,
        _searchQuery
    ) { habits, allHabits, allCompletions, category, query ->
        val completedCount = habits.count { it.isCompleted }
        val percentage = if (habits.isNotEmpty()) (completedCount * 100 / habits.size) else 0
        val insights = InsightsEngine.generateInsights(allHabits, allCompletions)

        HomeUiState(
            habits = habits,
            topInsight = insights.firstOrNull(),
            completionPercentage = percentage,
            totalCurrentStreak = habits
                .filter { !it.isWeeklyConsistency }
                .sumOf { it.streak.currentStreak },
            totalLongestStreak = habits
                .filter { !it.isWeeklyConsistency }
                .maxOfOrNull { it.streak.longestStreak } ?: 0,
            totalCompleted = completedCount,
            totalHabits = habits.size,
            isLoading = false,
            selectedCategory = category,
            searchQuery = query,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(isLoading = true)
    )

    /** Today's energy (loaded separately from main state for simplicity) */
    private val _todayEnergy = MutableStateFlow<EnergyLevel?>(null)
    val todayEnergy: StateFlow<EnergyLevel?> = _todayEnergy.asStateFlow()

    init {
        loadTodayEnergy()
    }

    private fun loadTodayEnergy() {
        viewModelScope.launch {
            val log = energyRepository.getByDate(LocalDate.now())
            _todayEnergy.value = log?.level
        }
    }

    fun onEvent(event: HomeUiEvent) {
        when (event) {
            is HomeUiEvent.OnAddHabitWithName -> addHabit(event.name)
            is HomeUiEvent.OnCreateHabit -> createDetailedHabit(
                event.name, event.description, event.frequency, event.color,
                event.category, event.stackedAfterHabitId
            )
            is HomeUiEvent.OnUpdateHabit -> updateHabit(
                event.habit, event.name, event.description, event.frequency, event.color,
                event.category, event.stackedAfterHabitId
            )
            is HomeUiEvent.OnToggleHabit -> toggleHabit(event.habitId)
            is HomeUiEvent.OnDeleteHabit -> deleteHabit(event.habitId)
            is HomeUiEvent.OnThemeToggle -> { }
            is HomeUiEvent.OnRefresh -> { }
            is HomeUiEvent.OnCategoryFilter -> _selectedCategory.value = event.category
            is HomeUiEvent.OnSearchQuery -> _searchQuery.value = event.query
            is HomeUiEvent.OnEnergyCheckin -> logEnergy(event.level)
            is HomeUiEvent.OnCreateHabitFromTemplate -> createFromTemplate(event.names)
        }
    }

    private fun logEnergy(level: EnergyLevel) {
        viewModelScope.launch {
            val log = EnergyLog(date = LocalDate.now(), level = level)
            energyRepository.save(log)
            _todayEnergy.value = level
        }
    }

    private fun createFromTemplate(names: List<String>) {
        viewModelScope.launch {
            names.forEach { name ->
                val habit = Habit(
                    name = name.trim(),
                    frequency = Frequency.Daily,
                    color = HabitColor.MINT,
                    orderIndex = habitRepository.getNextOrderIndex()
                )
                habitRepository.insertHabit(habit)
            }
        }
    }

    private fun addHabit(name: String) {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return

        viewModelScope.launch {
            val habit = Habit(
                name = trimmedName,
                frequency = Frequency.Daily,
                color = HabitColor.MINT,
                orderIndex = habitRepository.getNextOrderIndex()
            )
            habitRepository.insertHabit(habit)
        }
    }

    private fun createDetailedHabit(
        name: String,
        description: String,
        frequency: Frequency,
        color: HabitColor,
        category: HabitCategory,
        stackedAfterHabitId: String?
    ) {
        viewModelScope.launch {
            val habit = Habit(
                name = name,
                description = description,
                frequency = frequency,
                color = color,
                category = category,
                stackedAfterHabitId = stackedAfterHabitId,
                orderIndex = habitRepository.getNextOrderIndex()
            )
            habitRepository.insertHabit(habit)
        }
    }

    private fun updateHabit(
        existingHabit: Habit,
        name: String,
        description: String,
        frequency: Frequency,
        color: HabitColor,
        category: HabitCategory,
        stackedAfterHabitId: String?
    ) {
        viewModelScope.launch {
            val updated = existingHabit.copy(
                name = name,
                description = description,
                frequency = frequency,
                color = color,
                category = category,
                stackedAfterHabitId = stackedAfterHabitId
            )
            habitRepository.updateHabit(updated)
        }
    }

    private fun toggleHabit(habitId: String) {
        viewModelScope.launch {
            toggleHabitCompletionUseCase(habitId)
        }
    }

    private fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            habitRepository.deleteHabit(habitId)
        }
    }
}
