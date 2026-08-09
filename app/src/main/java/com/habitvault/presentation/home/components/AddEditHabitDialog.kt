package com.habitvault.presentation.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitvault.core.domain.model.DayOfWeek
import com.habitvault.core.domain.model.Frequency
import com.habitvault.core.domain.model.Habit
import com.habitvault.core.domain.model.HabitCategory
import com.habitvault.core.domain.model.HabitColor

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddEditHabitDialog(
    initialHabit: Habit? = null,
    availableHabitsForStacking: List<Habit> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, frequency: Frequency, color: HabitColor, category: HabitCategory, stackedAfterHabitId: String?) -> Unit
) {
    var name by remember { mutableStateOf(initialHabit?.name ?: "") }
    var description by remember { mutableStateOf(initialHabit?.description ?: "") }
    var selectedColor by remember { mutableStateOf(initialHabit?.color ?: HabitColor.MINT) }
    var selectedCategory by remember { mutableStateOf(initialHabit?.category ?: HabitCategory.OTHER) }
    var selectedStackId by remember { mutableStateOf(initialHabit?.stackedAfterHabitId) }
    var showStackDropdown by remember { mutableStateOf(false) }

    var frequencyType by remember {
        mutableStateOf(
            when (initialHabit?.frequency) {
                is Frequency.SpecificDays -> "SpecificDays"
                is Frequency.Interval -> "Interval"
                is Frequency.TimesPerWeek -> "TimesPerWeek"
                else -> "Daily"
            }
        )
    }

    var selectedDays by remember {
        mutableStateOf(
            (initialHabit?.frequency as? Frequency.SpecificDays)?.days ?: setOf(DayOfWeek.MONDAY)
        )
    }

    var intervalDays by remember {
        mutableStateOf(
            ((initialHabit?.frequency as? Frequency.Interval)?.everyNDays ?: 2).toString()
        )
    }

    var timesPerWeek by remember {
        mutableStateOf(
            ((initialHabit?.frequency as? Frequency.TimesPerWeek)?.timesPerWeek ?: 3)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialHabit == null) "Create New Habit" else "Edit Habit",
                fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ── Name ──────────────────────────────────────────────────────
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                // ── Description ───────────────────────────────────────────────
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp)
                )

                // ── Color ─────────────────────────────────────────────────────
                Text("Color", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HabitColor.entries.forEach { habitColor ->
                        val parsedColor = Color(android.graphics.Color.parseColor(habitColor.hex))
                        val isSelected = habitColor == selectedColor
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(parsedColor)
                                .then(
                                    if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                )
                                .clickable { selectedColor = habitColor }
                        )
                    }
                }

                // ── Category ──────────────────────────────────────────────────
                Text("Category", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HabitCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = cat == selectedCategory,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // ── Frequency ─────────────────────────────────────────────────
                Text("Frequency", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = frequencyType == "Daily",
                        onClick = { frequencyType = "Daily" },
                        label = { Text("Daily") })
                    FilterChip(selected = frequencyType == "SpecificDays",
                        onClick = { frequencyType = "SpecificDays" },
                        label = { Text("Specific Days") })
                    FilterChip(selected = frequencyType == "TimesPerWeek",
                        onClick = { frequencyType = "TimesPerWeek" },
                        label = { Text("Times / Week") })
                    FilterChip(selected = frequencyType == "Interval",
                        onClick = { frequencyType = "Interval" },
                        label = { Text("Every N Days") })
                }

                // ── Specific Days picker ───────────────────────────────────────
                if (frequencyType == "SpecificDays") {
                    Text("Select Days", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DayOfWeek.entries.forEach { day ->
                            val isDaySelected = selectedDays.contains(day)
                            FilterChip(
                                selected = isDaySelected,
                                onClick = {
                                    selectedDays = if (isDaySelected) {
                                        if (selectedDays.size > 1) selectedDays - day else selectedDays
                                    } else {
                                        selectedDays + day
                                    }
                                },
                                label = { Text(day.name.take(3), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                // ── Times per week picker ─────────────────────────────────────
                if (frequencyType == "TimesPerWeek") {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("$timesPerWeek times per week",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold)
                        }
                        Slider(
                            value = timesPerWeek.toFloat(),
                            onValueChange = { timesPerWeek = it.toInt() },
                            valueRange = 1f..7f,
                            steps = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "✓ Streak counts consecutive successful weeks",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // ── Interval picker ───────────────────────────────────────────
                if (frequencyType == "Interval") {
                    OutlinedTextField(
                        value = intervalDays,
                        onValueChange = { intervalDays = it.filter { c -> c.isDigit() } },
                        label = { Text("Every N Days") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                // ── Habit Stacking ────────────────────────────────────────────
                if (availableHabitsForStacking.isNotEmpty()) {
                    Text("Stack After (Optional)", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val stackedHabit = availableHabitsForStacking.find { it.id == selectedStackId }
                    ExposedDropdownMenuBox(
                        expanded = showStackDropdown,
                        onExpandedChange = { showStackDropdown = it }
                    ) {
                        OutlinedTextField(
                            value = stackedHabit?.name ?: "None (tap to select)",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showStackDropdown) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            label = { Text("Do this after…") }
                        )
                        ExposedDropdownMenu(
                            expanded = showStackDropdown,
                            onDismissRequest = { showStackDropdown = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("None") },
                                onClick = { selectedStackId = null; showStackDropdown = false }
                            )
                            availableHabitsForStacking
                                .filter { it.id != initialHabit?.id }
                                .forEach { habit ->
                                    DropdownMenuItem(
                                        text = { Text(habit.name) },
                                        onClick = { selectedStackId = habit.id; showStackDropdown = false }
                                    )
                                }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val frequency = when (frequencyType) {
                        "SpecificDays" -> Frequency.SpecificDays(selectedDays)
                        "Interval" -> Frequency.Interval(intervalDays.toIntOrNull()?.coerceIn(1, 365) ?: 2)
                        "TimesPerWeek" -> Frequency.TimesPerWeek(timesPerWeek)
                        else -> Frequency.Daily
                    }
                    onSave(name.trim(), description.trim(), frequency, selectedColor, selectedCategory, selectedStackId)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
