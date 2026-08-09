package com.habitvault.presentation.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habitvault.core.domain.model.CompletionStatus
import com.habitvault.core.domain.model.DisciplineScore
import com.habitvault.core.domain.model.Milestone
import com.habitvault.core.domain.repository.CompletionRepository
import com.habitvault.core.domain.repository.HabitRepository
import com.habitvault.core.domain.usecase.GetDisciplineScoreUseCase
import com.habitvault.core.util.MilestoneEngine
import com.habitvault.presentation.stats.components.WeeklyReviewData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

data class TrendPoint(
    val date: LocalDate,
    val completionPercentage: Int
)

data class StatsUiState(
    val disciplineScore: DisciplineScore? = null,
    val weeklyStats: WeeklyStatsUiModel = WeeklyStatsUiModel(),
    val monthlyStats: MonthlyStatsUiModel = MonthlyStatsUiModel(),
    val weeklyReview: WeeklyReviewData = WeeklyReviewData(),
    val milestones: List<Milestone> = emptyList(),
    val trend7Days: List<TrendPoint> = emptyList(),
    val trend30Days: List<TrendPoint> = emptyList(),
    val trend90Days: List<TrendPoint> = emptyList()
)

data class WeeklyStatsUiModel(
    val completedCount: Int = 0,
    val missedCount: Int = 0,
    val completionRate: Int = 0
)

data class MonthlyStatsUiModel(
    val completedCount: Int = 0,
    val bestStreak: Int = 0,
    val avgDisciplineScore: Int = 0
)

sealed class StatsUiEvent {
    data object OnExportData : StatsUiEvent()
}

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val getDisciplineScoreUseCase: GetDisciplineScoreUseCase,
    private val completionRepository: CompletionRepository,
    private val habitRepository: HabitRepository
) : ViewModel() {

    private val _exportEvent = MutableSharedFlow<String>()
    val exportEvent: SharedFlow<String> = _exportEvent.asSharedFlow()

    private val today = LocalDate.now()
    private val startOfWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    private val endOfWeek = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
    
    private val startOfMonth = today.withDayOfMonth(1)
    private val endOfMonth = today.withDayOfMonth(today.lengthOfMonth())

    val uiState: StateFlow<StatsUiState> = combine(
        getDisciplineScoreUseCase(),
        habitRepository.getAllHabitsIncludingArchived(),
        completionRepository.getAllCompletions()
    ) { score, habits, completions ->

        val activeHabits = habits.filter { !it.archived && !it.paused }
        val completedList = completions.filter { it.status == CompletionStatus.COMPLETED }
        val completedKeys = completedList.map { "${it.habitId}_${it.date}" }.toSet()

        // 1. Weekly Performance Calculations (Percentage-Based)
        val weekDates = (0..6).map { startOfWeek.plusDays(it.toLong()) }
        var weeklyScheduledTotal = 0
        var weeklyCompletedTotal = 0
        val dayStats = mutableMapOf<DayOfWeek, Pair<Int, Int>>() // DayOfWeek -> (completed, scheduled)

        for (date in weekDates) {
            val dayOfWeek = date.dayOfWeek
            var dayScheduled = 0
            var dayCompleted = 0
            for (h in activeHabits) {
                if (h.frequency.isExpectedOn(date, h.createdAt.toLocalDate())) {
                    dayScheduled++
                    if (completedKeys.contains("${h.id}_$date")) {
                        dayCompleted++
                    }
                }
            }
            weeklyScheduledTotal += dayScheduled
            weeklyCompletedTotal += dayCompleted
            dayStats[dayOfWeek] = Pair(dayCompleted, dayScheduled)
        }

        val weeklyOverallPct = if (weeklyScheduledTotal > 0) (weeklyCompletedTotal * 100 / weeklyScheduledTotal) else 0

        // Find Best Day by Percentage (completed / scheduled)
        val bestDayEntry = dayStats.entries
            .filter { it.value.second > 0 }
            .maxByOrNull { it.value.first.toFloat() / it.value.second.toFloat() }

        val bestDayName = bestDayEntry?.key?.name?.lowercase()?.replaceFirstChar { it.uppercase() }
        val bestDayPct = bestDayEntry?.let { ((it.value.first.toFloat() / it.value.second.toFloat()) * 100).toInt() } ?: 0

        // Calculate Habit Performance by Percentage over the week
        val habitWeekStats = activeHabits.mapNotNull { h ->
            var scheduled = 0
            var completed = 0
            for (date in weekDates) {
                if (h.frequency.isExpectedOn(date, h.createdAt.toLocalDate())) {
                    scheduled++
                    if (completedKeys.contains("${h.id}_$date")) completed++
                }
            }
            if (scheduled > 0) {
                val pct = (completed * 100) / scheduled
                Triple(h.name, pct, scheduled)
            } else null
        }

        val bestHabit = habitWeekStats.maxByOrNull { it.second }
        // Habit needing attention: lowest percentage among habits scheduled >= 2 times
        val needsAttentionHabit = habitWeekStats.filter { it.third >= 2 }.minByOrNull { it.second }

        val weeklyReview = WeeklyReviewData(
            totalScheduled = weeklyScheduledTotal,
            totalCompleted = weeklyCompletedTotal,
            weeklyPercentage = weeklyOverallPct,
            bestHabitName = bestHabit?.first,
            bestHabitPercentage = bestHabit?.second ?: 0,
            needsAttentionHabitName = needsAttentionHabit?.first,
            needsAttentionPercentage = needsAttentionHabit?.second ?: 0,
            bestDayName = bestDayName,
            bestDayPercentage = bestDayPct
        )

        // 2. Evaluate Milestones (Derived strictly from data)
        val milestones = MilestoneEngine.evaluateMilestones(habits, completions, today)

        // 3. Calculate Trend Points (7, 30, 90 days)
        val trend7 = calculateTrends(activeHabits, completedKeys, 7, today)
        val trend30 = calculateTrends(activeHabits, completedKeys, 30, today)
        val trend90 = calculateTrends(activeHabits, completedKeys, 90, today)

        StatsUiState(
            disciplineScore = score,
            weeklyStats = WeeklyStatsUiModel(
                completedCount = weeklyCompletedTotal,
                missedCount = (weeklyScheduledTotal - weeklyCompletedTotal).coerceAtLeast(0),
                completionRate = weeklyOverallPct
            ),
            monthlyStats = MonthlyStatsUiModel(
                completedCount = completedList.count { it.date >= startOfMonth && it.date <= endOfMonth },
                bestStreak = score.breakdown.maxOfOrNull { (it.completionRate / 10).toInt() } ?: 0,
                avgDisciplineScore = score.overall
            ),
            weeklyReview = weeklyReview,
            milestones = milestones,
            trend7Days = trend7,
            trend30Days = trend30,
            trend90Days = trend90
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StatsUiState()
    )

    private fun calculateTrends(
        habits: List<com.habitvault.core.domain.model.Habit>,
        completedKeys: Set<String>,
        daysCount: Int,
        today: LocalDate
    ): List<TrendPoint> {
        return (0 until daysCount).map { i ->
            val date = today.minusDays((daysCount - 1 - i).toLong())
            var scheduled = 0
            var completed = 0
            for (h in habits) {
                if (h.frequency.isExpectedOn(date, h.createdAt.toLocalDate())) {
                    scheduled++
                    if (completedKeys.contains("${h.id}_$date")) completed++
                }
            }
            val pct = if (scheduled > 0) (completed * 100 / scheduled) else 0
            TrendPoint(date, pct)
        }
    }

    fun onEvent(event: StatsUiEvent) {
        when (event) {
            is StatsUiEvent.OnExportData -> exportData()
        }
    }

    private fun exportData() {
        viewModelScope.launch {
            val habits = habitRepository.getAllHabitsList()
            val allCompletions = completionRepository.getAllCompletions().first()
            
            val jsonHabits = JSONArray()
            habits.forEach { h -> 
                val j = JSONObject()
                j.put("id", h.id)
                j.put("name", h.name)
                j.put("description", h.description)
                j.put("color", h.color.name)
                j.put("archived", h.archived)
                jsonHabits.put(j)
            }
            
            val jsonCompletions = JSONArray()
            allCompletions.forEach { c ->
                val j = JSONObject()
                j.put("id", c.id)
                j.put("habitId", c.habitId)
                j.put("date", c.date.toString())
                j.put("status", c.status.name)
                jsonCompletions.put(j)
            }

            val dataObj = JSONObject()
            dataObj.put("habits", jsonHabits)
            dataObj.put("completions", jsonCompletions)
            dataObj.put("goals", JSONArray())
            dataObj.put("journal", JSONArray())

            val exportObj = JSONObject()
            exportObj.put("schemaVersion", 2)
            exportObj.put("exportedAt", java.time.LocalDateTime.now().toString())
            exportObj.put("app", "Dayforge")
            exportObj.put("version", "1.0.0")
            exportObj.put("data", dataObj)

            _exportEvent.emit(exportObj.toString(2))
        }
    }
}
