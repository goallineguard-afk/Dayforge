package com.habitvault.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "daily_energy",
    indices = [Index(value = ["date"], unique = true)]
)
data class EnergyEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    
    @ColumnInfo(name = "date")
    val date: String,  // YYYY-MM-DD
    
    @ColumnInfo(name = "level")
    val level: Int  // 1=Low, 2=Okay, 3=Good, 4=Great
)
