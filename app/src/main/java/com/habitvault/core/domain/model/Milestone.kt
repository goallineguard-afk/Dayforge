package com.habitvault.core.domain.model

data class Milestone(
    val id: String,
    val title: String,
    val description: String,
    val iconEmoji: String,
    val isUnlocked: Boolean = false
)
