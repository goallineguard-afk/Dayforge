package com.habitvault.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habitvault.core.domain.model.Completion
import com.habitvault.core.domain.model.CompletionStatus
import com.habitvault.core.domain.model.Habit
import com.habitvault.core.domain.model.Streak
import com.habitvault.core.domain.repository.CompletionRepository
import com.habitvault.core.domain.repository.HabitRepository
import com.habitvault.core.util.StreakCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class HabitDetailUiState(
    val habit: Habit? = null,
    val completions: List<Completion> = emptyList(),
    val streak: Streak = Streak.ZERO,
    val totalCompletionsCount: Int = 0,
    val totalScheduledCount: Int = 0,
    val completionPercentage: Float = 0f,
    val recent7Days: List<Pair<LocalDate, Boolean>> = emptyList(),
    val recent30Days: List<Pair<LocalDate, Boolean>> = emptyList(),
    val isLoading: Boolean = true,
    /** Name of the habit this habit is stacked after, or null if not stacked */
    val stackedAfterHabitName: String? = null,
)

@HiltViewModel
class HabitDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val habitRepository: HabitRepository,
    private val completionRepository: CompletionRepository
) : ViewModel() {

    private val habitId: String = checkNotNull(savedStateHandle["habitId"])

    private val _uiState = MutableStateFlow(HabitDetailUiState())
    val uiState: StateFlow<HabitDetailUiState> = _uiState.asStateFlow()

    init {
        loadHabitDetail()
    }

    private fun loadHabitDetail() {
        viewModelScope.launch {
            combine(
                habitRepository.getAllHabitsIncludingArchived(),
                completionRepository.getCompletionsForHabit(habitId)
            ) { habits, completions ->
                val habit = habits.find { it.id == habitId }
                if (habit == null) {
                    HabitDetailUiState(isLoading = false)
                } else {
                    val today = LocalDate.now()
                    val completedDates = completions
                        .filter { it.status == CompletionStatus.COMPLETED }
                        .map { it.date }
                        .toSet()

                    // Calculate total scheduled occurrences since creation
                    val startDate = habit.createdAt.toLocalDate()
                    var totalScheduled = 0
                    var d = startDate
                    while (!d.isAfter(today)) {
                        if (habit.frequency.isExpectedOn(d, startDate)) {
                            totalScheduled++
                        }
                        d = d.plusDays(1)
                    }

                    val totalCompleted = completions.count { it.status == CompletionStatus.COMPLETED }
                    val percentage = if (totalScheduled > 0) (totalCompleted.toFloat() / totalScheduled.toFloat()) * 100f else 0f

                    // Calculate streak
                    val streak = StreakCalculator.calculate(
                        completions = completions,
                        frequency = habit.frequency,
                        today = today,
                        referenceDate = startDate
                    )

                    // Calculate 7-day history
                    val recent7 = (0..6).map { i ->
                        val date = today.minusDays((6 - i).toLong())
                        val isDone = completedDates.contains(date)
                        date to isDone
                    }

                    // Calculate 30-day history
                    val recent30 = (0..29).map { i ->
                        val date = today.minusDays((29 - i).toLong())
                        val isDone = completedDates.contains(date)
                        date to isDone
                    }

                    val stackedAfterName = habit.stackedAfterHabitId?.let { stackId ->
                        habits.find { it.id == stackId }?.name
                    }

                    HabitDetailUiState(
                        habit = habit,
                        completions = completions,
                        streak = streak,
                        totalCompletionsCount = totalCompleted,
                        totalScheduledCount = totalScheduled,
                        completionPercentage = percentage,
                        recent7Days = recent7,
                        recent30Days = recent30,
                        isLoading = false,
                        stackedAfterHabitName = stackedAfterName
                    )
                }
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun togglePause() {
        viewModelScope.launch {
            val habit = _uiState.value.habit ?: return@launch
            if (habit.paused) {
                habitRepository.resumeHabit(habit.id)
            } else {
                habitRepository.pauseHabit(habit.id)
            }
        }
    }

    fun archiveHabit(onComplete: () -> Unit) {
        viewModelScope.launch {
            habitRepository.archiveHabit(habitId)
            onComplete()
        }
    }

    fun deleteHabitPermanently(onComplete: () -> Unit) {
        viewModelScope.launch {
            habitRepository.deleteHabitAndHistory(habitId)
            onComplete()
        }
    }
}
