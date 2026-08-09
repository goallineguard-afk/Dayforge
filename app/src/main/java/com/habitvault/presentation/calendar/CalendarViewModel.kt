package com.habitvault.presentation.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habitvault.core.domain.model.Completion
import com.habitvault.core.domain.model.CompletionStatus
import com.habitvault.core.domain.model.Habit
import com.habitvault.core.domain.repository.CompletionRepository
import com.habitvault.core.domain.repository.HabitRepository
import com.habitvault.core.util.StreakCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

enum class HabitCategory { COMPLETED, MISSED, REST }

data class DayHabitDetail(
    val habitId: String,
    val habitName: String,
    val category: HabitCategory,
    val colorHex: String,
    val note: String? = null
)

enum class DayStatus { ALL_COMPLETED, PARTIAL, NONE_COMPLETED, REST }

data class DayState(
    val date: LocalDate,
    val totalExpected: Int,
    val totalCompleted: Int,
    val status: DayStatus
)

data class SelectedDateDetail(
    val date: LocalDate,
    val completionPercentage: Int,
    val completedHabits: List<DayHabitDetail>,
    val missedHabits: List<DayHabitDetail>,
    val restHabits: List<DayHabitDetail>,
    val activeStreakCount: Int
)

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val dayStates: Map<LocalDate, DayState> = emptyMap(),
    val selectedDate: LocalDate? = null,
    val selectedDateDetail: SelectedDateDetail? = null,
    val hasNoHabits: Boolean = false,
    val monthCompletionRate: Int = 0
)

sealed class CalendarEvent {
    data object OnPreviousMonth : CalendarEvent()
    data object OnNextMonth : CalendarEvent()
    data class OnDateSelected(val date: LocalDate) : CalendarEvent()
    data object OnDismissDateDetails : CalendarEvent()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val completionRepository: CompletionRepository,
) : ViewModel() {

    private val _currentMonth = MutableStateFlow(YearMonth.now())
    private val _selectedDate = MutableStateFlow<LocalDate?>(null)

    // Lazy load completions strictly for the visible month range
    private val _monthCompletions = _currentMonth.flatMapLatest { month ->
        val startDate = month.atDay(1)
        val endDate = month.atEndOfMonth()
        completionRepository.getAllCompletionsInRange(startDate, endDate)
    }

    private val _allCompletions = completionRepository.getAllCompletions()

    @Suppress("UNCHECKED_CAST")
    val uiState: StateFlow<CalendarUiState> = combine(
        _currentMonth,
        _selectedDate,
        habitRepository.getAllHabitsIncludingArchived(),
        _monthCompletions,
        _allCompletions
    ) { flows ->
        val month = flows[0] as YearMonth
        val selectedDate = flows[1] as LocalDate?
        val habits = flows[2] as List<Habit>
        val monthCompletions = flows[3] as List<Completion>
        val allCompletions = flows[4] as List<Completion>

        val activeHabits = habits.filter { !it.archived }
        if (activeHabits.isEmpty() && habits.isEmpty()) {
            return@combine CalendarUiState(
                currentMonth = month,
                hasNoHabits = true
            )
        }

        val startDate = month.atDay(1)
        val endDate = month.atEndOfMonth()
        val today = LocalDate.now()

        val completionsByDate = monthCompletions.groupBy { it.date }
        val dayStates = mutableMapOf<LocalDate, DayState>()

        var totalMonthExpected = 0
        var totalMonthCompleted = 0

        for (day in 1..month.lengthOfMonth()) {
            val date = month.atDay(day)
            val dateCompletions = completionsByDate[date] ?: emptyList()

            // Include non-archived habits or archived habits created on/before this date
            val relevantHabits = habits.filter { h ->
                !h.archived || !h.createdAt.toLocalDate().isAfter(date)
            }

            var expected = 0
            var completed = 0

            relevantHabits.forEach { habit ->
                val isPaused = habit.paused
                if (!isPaused && habit.frequency.isExpectedOn(date, habit.createdAt.toLocalDate()) &&
                    !habit.createdAt.toLocalDate().isAfter(date)
                ) {
                    expected++
                    val isCompleted = dateCompletions.any {
                        it.habitId == habit.id && it.status == CompletionStatus.COMPLETED
                    }
                    if (isCompleted) completed++
                }
            }

            val status = when {
                expected == 0 -> DayStatus.REST
                completed >= expected -> DayStatus.ALL_COMPLETED
                completed > 0 -> DayStatus.PARTIAL
                date.isAfter(today) -> DayStatus.REST
                else -> DayStatus.NONE_COMPLETED
            }

            if (date <= today && expected > 0) {
                totalMonthExpected += expected
                totalMonthCompleted += completed
            }

            dayStates[date] = DayState(date, expected, completed, status)
        }

        val monthRate = if (totalMonthExpected > 0) {
            (totalMonthCompleted * 100) / totalMonthExpected
        } else 0

        // Compute detailed breakdown if date selected
        var selectedDetail: SelectedDateDetail? = null
        if (selectedDate != null) {
            val dateCompletions = completionsByDate[selectedDate] ?: emptyList()
            val relevantHabits = habits.filter { h ->
                !h.archived || !h.createdAt.toLocalDate().isAfter(selectedDate)
            }

            val completedList = mutableListOf<DayHabitDetail>()
            val missedList = mutableListOf<DayHabitDetail>()
            val restList = mutableListOf<DayHabitDetail>()

            var expectedOnDay = 0
            var completedOnDay = 0

            relevantHabits.forEach { habit ->
                val isExpected = habit.frequency.isExpectedOn(selectedDate, habit.createdAt.toLocalDate()) &&
                        !habit.createdAt.toLocalDate().isAfter(selectedDate)
                val comp = dateCompletions.firstOrNull { it.habitId == habit.id }
                val isCompleted = comp?.status == CompletionStatus.COMPLETED

                if (isExpected) {
                    expectedOnDay++
                    if (isCompleted) {
                        completedOnDay++
                        completedList.add(
                            DayHabitDetail(
                                habitId = habit.id,
                                habitName = habit.name,
                                category = HabitCategory.COMPLETED,
                                colorHex = habit.color.hex,
                                note = comp?.note
                            )
                        )
                    } else {
                        missedList.add(
                            DayHabitDetail(
                                habitId = habit.id,
                                habitName = habit.name,
                                category = HabitCategory.MISSED,
                                colorHex = habit.color.hex
                            )
                        )
                    }
                } else {
                    restList.add(
                        DayHabitDetail(
                            habitId = habit.id,
                            habitName = habit.name,
                            category = HabitCategory.REST,
                            colorHex = habit.color.hex
                        )
                    )
                }
            }

            val dayPercentage = if (expectedOnDay > 0) (completedOnDay * 100) / expectedOnDay else 100

            // Compute overall active streak on selected date
            var streakCount = 0
            if (activeHabits.isNotEmpty()) {
                val streaks = activeHabits.map { h ->
                    val hCompletions = allCompletions.filter { it.habitId == h.id }
                    StreakCalculator.calculate(hCompletions, h.frequency, selectedDate, h.createdAt.toLocalDate())
                }
                streakCount = streaks.map { it.currentStreak }.maxOrNull() ?: 0
            }

            selectedDetail = SelectedDateDetail(
                date = selectedDate,
                completionPercentage = dayPercentage,
                completedHabits = completedList,
                missedHabits = missedList,
                restHabits = restList,
                activeStreakCount = streakCount
            )
        }

        CalendarUiState(
            currentMonth = month,
            dayStates = dayStates,
            selectedDate = selectedDate,
            selectedDateDetail = selectedDetail,
            hasNoHabits = false,
            monthCompletionRate = monthRate
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CalendarUiState())

    fun onEvent(event: CalendarEvent) {
        when (event) {
            CalendarEvent.OnPreviousMonth -> {
                _currentMonth.value = _currentMonth.value.minusMonths(1)
            }
            CalendarEvent.OnNextMonth -> {
                _currentMonth.value = _currentMonth.value.plusMonths(1)
            }
            is CalendarEvent.OnDateSelected -> {
                _selectedDate.value = event.date
            }
            CalendarEvent.OnDismissDateDetails -> {
                _selectedDate.value = null
            }
        }
    }
}
