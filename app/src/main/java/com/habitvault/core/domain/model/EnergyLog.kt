package com.habitvault.core.domain.model

import java.time.LocalDate
import java.util.UUID

enum class EnergyLevel(val label: String, val emoji: String) {
    LOW("Low", "😴"),
    OKAY("Okay", "😐"),
    GOOD("Good", "😊"),
    GREAT("Great", "🚀");
    
    val numericValue: Int get() = ordinal + 1
    
    companion object {
        fun fromInt(value: Int): EnergyLevel = entries.getOrElse(value - 1) { OKAY }
    }
}

data class EnergyLog(
    val id: String = UUID.randomUUID().toString(),
    val date: LocalDate,
    val level: EnergyLevel
)
