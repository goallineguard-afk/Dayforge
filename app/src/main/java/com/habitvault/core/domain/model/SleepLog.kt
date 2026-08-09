package com.habitvault.core.domain.model

import java.time.LocalDate
import java.util.UUID

enum class SleepQuality(val label: String) {
    POOR("Poor"),
    FAIR("Fair"),
    GOOD("Good"),
    GREAT("Great");
    
    companion object {
        fun fromInt(value: Int): SleepQuality = entries.getOrElse(value - 1) { FAIR }
    }
}

data class SleepLog(
    val id: String = UUID.randomUUID().toString(),
    val date: LocalDate,
    val bedtime: String? = null,  // HH:mm
    val wakeTime: String? = null,  // HH:mm
    val durationMinutes: Int? = null,
    val quality: SleepQuality? = null
) {
    val durationFormatted: String get() {
        val mins = durationMinutes ?: return ""
        val h = mins / 60
        val m = mins % 60
        return if (m == 0) "${h}h" else "${h}h ${m}m"
    }
}
