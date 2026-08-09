package com.habitvault.presentation.home.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * In-memory habit templates. No database — just pre-populated suggestions
 * the user can review and approve before creating.
 */
data class HabitTemplate(
    val name: String,
    val emoji: String,
    val description: String,
    val habits: List<String>
)

object HabitTemplates {
    val all = listOf(
        HabitTemplate(
            name = "Morning Routine",
            emoji = "🌅",
            description = "Start every day with intention",
            habits = listOf("Drink water", "Stretch / move", "Plan the day", "No phone first 30 min")
        ),
        HabitTemplate(
            name = "Fitness",
            emoji = "💪",
            description = "Build an active lifestyle",
            habits = listOf("Exercise", "Walk 7,000 steps", "Stretch after workout", "Track calories")
        ),
        HabitTemplate(
            name = "Student",
            emoji = "📚",
            description = "Consistent study habits",
            habits = listOf("Study session", "Review notes", "Read 20 pages", "Plan tomorrow")
        ),
        HabitTemplate(
            name = "Reading",
            emoji = "📖",
            description = "Make reading a daily ritual",
            habits = listOf("Read 15 minutes", "Journal reflections", "No-screen hour")
        ),
        HabitTemplate(
            name = "Mindfulness",
            emoji = "🧘",
            description = "Inner calm and clarity",
            habits = listOf("Meditate 10 minutes", "Gratitude journal", "Digital detox period", "Breathing exercise")
        ),
        HabitTemplate(
            name = "Sleep Hygiene",
            emoji = "🌙",
            description = "Wind down and rest well",
            habits = listOf("No caffeine after 2pm", "Screen off 1h before bed", "Consistent sleep time", "Log sleep")
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitTemplateSheet(
    onDismiss: () -> Unit,
    onConfirmTemplate: (List<String>) -> Unit
) {
    var selected by remember { mutableStateOf<HabitTemplate?>(null) }
    val selectedHabits = remember { mutableStateListOf<String>() }

    if (selected == null) {
        // Template picker
        ModalBottomSheet(onDismissRequest = onDismiss) {
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                Text("Quick-Start Templates",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold)
                Text("Pick a template to pre-fill habits. Review and remove any you don't want before adding.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))

                HabitTemplates.all.forEach { template ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        shape = RoundedCornerShape(16.dp),
                        onClick = {
                            selected = template
                            selectedHabits.clear()
                            selectedHabits.addAll(template.habits)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(template.emoji, style = MaterialTheme.typography.headlineMedium)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(template.name, style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold)
                                Text(template.description, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${template.habits.size} habits", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    } else {
        // Review & confirm selected template
        val template = selected!!
        ModalBottomSheet(onDismissRequest = onDismiss) {
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${template.emoji} ${template.name}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f))
                    IconButton(onClick = { selected = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Back to templates")
                    }
                }
                Text("Remove habits you don't want, then tap Add All.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))

                selectedHabits.toList().forEach { habitName ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("• $habitName",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f))
                        IconButton(onClick = { selectedHabits.remove(habitName) }) {
                            Icon(Icons.Default.Close, contentDescription = "Remove",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (selectedHabits.isNotEmpty()) {
                            onConfirmTemplate(selectedHabits.toList())
                        }
                    },
                    enabled = selectedHabits.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Add ${selectedHabits.size} Habit${if (selectedHabits.size != 1) "s" else ""}")
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}
