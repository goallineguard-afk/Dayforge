package com.habitvault.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habitvault.core.domain.model.Frequency
import com.habitvault.core.domain.model.Habit
import com.habitvault.core.domain.model.HabitColor
import com.habitvault.core.domain.repository.HabitRepository
import com.habitvault.data.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HabitTemplate(
    val name: String,
    val description: String,
    val timeBlock: String, // "Morning", "Afternoon", "Evening"
    val color: HabitColor
)

data class TemplatePack(
    val id: String,
    val title: String,
    val description: String,
    val habits: List<HabitTemplate>
)

data class OnboardingUiState(
    val selectedPackId: String = "healthy",
    val selectedHabitNames: Set<String> = emptySet(),
    val isCompleted: Boolean = false
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val templatePacks = listOf(
        TemplatePack(
            id = "healthy",
            title = "Healthy Lifestyle",
            description = "Build core physical health and daily hydration routines.",
            habits = listOf(
                HabitTemplate("Morning Water", "Hydrate immediately upon waking", "Morning", HabitColor.MINT),
                HabitTemplate("30m Walk", "Outdoor movement or steps target", "Afternoon", HabitColor.SKY),
                HabitTemplate("Evening Stretch", "Unwind muscles before sleep", "Evening", HabitColor.VIOLET)
            )
        ),
        TemplatePack(
            id = "productivity",
            title = "Productivity",
            description = "Focus on deep work execution and daily priority planning.",
            habits = listOf(
                HabitTemplate("Daily Planning", "Plan top 3 outcomes for the day", "Morning", HabitColor.AMBER),
                HabitTemplate("Deep Work 45m", "Uninterrupted focus session", "Afternoon", HabitColor.SLATE),
                HabitTemplate("Complete priority task", "Finish the day's single most impactful task", "Afternoon", HabitColor.MINT)
            )
        ),
        TemplatePack(
            id = "mindfulness",
            title = "Mindfulness",
            description = "Cultivate mental clarity, gratitude, and stress resilience.",
            habits = listOf(
                HabitTemplate("10m Meditation", "Breathing or guided mindfulness", "Morning", HabitColor.VIOLET),
                HabitTemplate("Gratitude Journal", "Record 3 things you are grateful for", "Evening", HabitColor.AMBER),
                HabitTemplate("Evening Unplug", "Screen-free 30 mins before bed", "Evening", HabitColor.SLATE)
            )
        ),
        TemplatePack(
            id = "minimalist",
            title = "Minimalist",
            description = "High-impact essential habits for a simple daily routine.",
            habits = listOf(
                HabitTemplate("Read 15m", "Read books for learning or enjoyment", "Evening", HabitColor.MINT),
                HabitTemplate("Daily Exercise", "Bodyweight, gym, or cardio session", "Morning", HabitColor.ROSE)
            )
        )
    )

    private val _uiState = MutableStateFlow(
        OnboardingUiState(
            selectedHabitNames = templatePacks.first().habits.map { it.name }.toSet()
        )
    )
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun selectPack(packId: String) {
        val pack = templatePacks.firstOrNull { it.id == packId } ?: return
        _uiState.value = _uiState.value.copy(
            selectedPackId = packId,
            selectedHabitNames = pack.habits.map { it.name }.toSet()
        )
    }

    fun toggleHabitSelection(habitName: String) {
        val current = _uiState.value.selectedHabitNames.toMutableSet()
        if (current.contains(habitName)) {
            current.remove(habitName)
        } else {
            current.add(habitName)
        }
        _uiState.value = _uiState.value.copy(selectedHabitNames = current)
    }

    fun applySelectedHabits() {
        viewModelScope.launch {
            val selectedPack = templatePacks.firstOrNull { it.id == _uiState.value.selectedPackId }
            if (selectedPack != null) {
                var order = habitRepository.getNextOrderIndex()
                selectedPack.habits.forEach { tmpl ->
                    if (_uiState.value.selectedHabitNames.contains(tmpl.name)) {
                        val habit = Habit(
                            name = tmpl.name,
                            description = "${tmpl.description} • [${tmpl.timeBlock}]",
                            frequency = Frequency.Daily,
                            color = tmpl.color,
                            orderIndex = order++
                        )
                        habitRepository.insertHabit(habit)
                    }
                }
            }
            userPreferencesRepository.setCompletedOnboarding(true)
            _uiState.value = _uiState.value.copy(isCompleted = true)
        }
    }

    fun skipOnboarding() {
        viewModelScope.launch {
            userPreferencesRepository.setCompletedOnboarding(true)
            _uiState.value = _uiState.value.copy(isCompleted = true)
        }
    }
}
