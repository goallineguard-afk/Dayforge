package com.habitvault.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sleep_logs",
    indices = [Index(value = ["date"], unique = true)]
)
data class SleepEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    
    @ColumnInfo(name = "date")
    val date: String,  // YYYY-MM-DD
    
    @ColumnInfo(name = "bedtime")
    val bedtime: String?,  // HH:mm
    
    @ColumnInfo(name = "wake_time")
    val wakeTime: String?,  // HH:mm
    
    @ColumnInfo(name = "duration_minutes")
    val durationMinutes: Int?,
    
    @ColumnInfo(name = "quality")
    val quality: Int?  // 1-4
)
