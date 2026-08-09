package com.habitvault.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "description")
    val description: String,

    @ColumnInfo(name = "frequency_type")
    val frequencyType: String,

    @ColumnInfo(name = "frequency_value")
    val frequencyValue: String?,

    @ColumnInfo(name = "color")
    val color: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "archived", defaultValue = "0")
    val archived: Boolean = false,

    @ColumnInfo(name = "paused", defaultValue = "0")
    val paused: Boolean = false,

    @ColumnInfo(name = "order_index")
    val orderIndex: Int = 0,

    @ColumnInfo(name = "reminder_enabled", defaultValue = "0")
    val reminderEnabled: Boolean = false,

    @ColumnInfo(name = "reminder_time")
    val reminderTime: String? = null,

    @ColumnInfo(name = "category", defaultValue = "OTHER")
    val category: String = "OTHER",

    @ColumnInfo(name = "stacked_after_habit_id")
    val stackedAfterHabitId: String? = null,
)
