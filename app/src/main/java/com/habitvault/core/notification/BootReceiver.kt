package com.habitvault.core.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.habitvault.core.domain.repository.HabitRepository
import com.habitvault.data.repository.UserPreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var habitRepository: HabitRepository

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val scheduler = NotificationScheduler(context)
            CoroutineScope(Dispatchers.IO).launch {
                val habits = habitRepository.getAllHabits().first()
                habits.forEach { habit ->
                    if (habit.reminderEnabled && !habit.paused && !habit.archived) {
                        scheduler.scheduleHabitReminder(habit)
                    }
                }

                val summaryEnabled = userPreferencesRepository.dailySummaryEnabled.first()
                if (summaryEnabled) {
                    val summaryTime = userPreferencesRepository.dailySummaryTime.first()
                    val parts = summaryTime.split(":")
                    val hour = parts.getOrNull(0)?.toIntOrNull() ?: 20
                    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
                    scheduler.scheduleDailySummary(hour, minute)
                }
            }
        }
    }
}
