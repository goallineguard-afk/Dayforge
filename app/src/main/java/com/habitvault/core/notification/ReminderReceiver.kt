package com.habitvault.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.habitvault.MainActivity
import com.habitvault.core.domain.model.Completion
import com.habitvault.core.domain.model.CompletionStatus
import com.habitvault.core.domain.repository.CompletionRepository
import com.habitvault.core.domain.repository.HabitRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var habitRepository: HabitRepository

    @Inject
    lateinit var completionRepository: CompletionRepository

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action

        if (action == ACTION_MARK_COMPLETE) {
            val habitId = intent.getStringExtra(EXTRA_HABIT_ID) ?: return
            val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
            
            CoroutineScope(Dispatchers.IO).launch {
                val today = LocalDate.now()
                completionRepository.insertCompletion(
                    Completion(
                        id = UUID.randomUUID().toString(),
                        habitId = habitId,
                        date = today,
                        status = CompletionStatus.COMPLETED
                    )
                )
                if (notificationId != -1) {
                    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    manager.cancel(notificationId)
                }
            }
            return
        }

        if (action == ACTION_HABIT_REMINDER) {
            val habitId = intent.getStringExtra(EXTRA_HABIT_ID) ?: return
            val habitName = intent.getStringExtra(EXTRA_HABIT_NAME) ?: "Habit"

            CoroutineScope(Dispatchers.IO).launch {
                val habit = habitRepository.getHabitById(habitId) ?: return@launch
                val today = LocalDate.now()

                // Check schedule awareness and active status
                if (habit.archived || habit.paused || !habit.frequency.isExpectedOn(today, habit.createdAt.toLocalDate())) {
                    return@launch
                }

                // Check if already completed today
                val status = completionRepository.getCompletionStatus(habitId, today)
                if (status == CompletionStatus.COMPLETED) {
                    return@launch
                }

                showHabitNotification(context, habit.id, habit.name, habit.description)
            }
            return
        }

        if (action == ACTION_DAILY_SUMMARY) {
            CoroutineScope(Dispatchers.IO).launch {
                val activeHabits = habitRepository.getAllHabits().first()
                val today = LocalDate.now()
                val scheduledToday = activeHabits.filter {
                    !it.paused && !it.archived && it.frequency.isExpectedOn(today, it.createdAt.toLocalDate())
                }

                if (scheduledToday.isNotEmpty()) {
                    showSummaryNotification(context, scheduledToday.size)
                }
            }
            return
        }
    }

    private fun showHabitNotification(context: Context, habitId: String, name: String, description: String) {
        val notificationManager = ContextCompat.getSystemService(
            context, NotificationManager::class.java
        ) as NotificationManager

        val channelId = "dayforge_reminders"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Dayforge Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                this.description = "Local scheduled reminders for active habits"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notificationId = NotificationScheduler.getHabitRequestCode(habitId)

        // Action 1: Open App
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action 2: Complete Habit
        val completeIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_MARK_COMPLETE
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val completePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 10000,
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Dayforge")
            .setContentText("Time for: $name")
            .setStyle(NotificationCompat.BigTextStyle().bigText(if (description.isNotBlank()) "$name • $description" else "Time to build your day: $name"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .addAction(android.R.drawable.checkbox_on_background, "Complete", completePendingIntent)
            .addAction(android.R.drawable.ic_menu_view, "Open Dayforge", openPendingIntent)
            .build()

        notificationManager.notify(notificationId, notification)
    }

    private fun showSummaryNotification(context: Context, count: Int) {
        val notificationManager = ContextCompat.getSystemService(
            context, NotificationManager::class.java
        ) as NotificationManager

        val channelId = "dayforge_summary"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Dayforge Daily Summary",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                this.description = "Daily habit schedule summary"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java)
        val openPendingIntent = PendingIntent.getActivity(
            context,
            99999,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Dayforge Summary")
            .setContentText("You have $count habits scheduled for today.")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .build()

        notificationManager.notify(99999, notification)
    }

    companion object {
        const val ACTION_HABIT_REMINDER = "com.habitvault.ACTION_HABIT_REMINDER"
        const val ACTION_DAILY_SUMMARY = "com.habitvault.ACTION_DAILY_SUMMARY"
        const val ACTION_MARK_COMPLETE = "com.habitvault.ACTION_MARK_COMPLETE"
        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_HABIT_NAME = "extra_habit_name"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
