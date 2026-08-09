package com.habitvault.presentation.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitvault.core.domain.model.Habit
import com.habitvault.core.domain.model.HabitCategory
import com.habitvault.presentation.common.components.HabitCard
import com.habitvault.presentation.common.components.ProgressRing
import com.habitvault.presentation.home.components.AddEditHabitDialog
import com.habitvault.presentation.home.components.EnergyCheckinCard
import com.habitvault.presentation.home.components.HabitTemplateSheet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onSettingsClick: () -> Unit = {},
    onHabitClick: (String) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val todayEnergy by viewModel.todayEnergy.collectAsStateWithLifecycle()

    var newHabitName by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var habitToEdit by remember { mutableStateOf<Habit?>(null) }
    var habitToDelete by remember { mutableStateOf<Habit?>(null) }
    var showSearch by remember { mutableStateOf(false) }
    var showTemplateSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dayforge", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(onClick = { showSearch = !showSearch }) {
                        Icon(Icons.Default.Search, contentDescription = "Search habits")
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(
                    onClick = { showTemplateSheet = true },
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Text("Use Template", style = MaterialTheme.typography.labelMedium)
                }
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(20.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add habit")
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Header stats ────────────────────────────────────────────────────
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    ProgressRing(percentage = uiState.completionPercentage)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Today's Completion Rate",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "${uiState.totalCompleted} of ${uiState.totalHabits} completed today",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    // Streak stats (only for non-weekly habits)
                    if (uiState.totalLongestStreak > 0 || uiState.totalCurrentStreak > 0) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Current Streak", style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("${uiState.totalCurrentStreak}d",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold)
                                    Text("Active unbroken days",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Longest Streak", style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("${uiState.totalLongestStreak}d",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold)
                                    Text("Personal best",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // ── Energy check-in ──────────────────────────────────────────
                    EnergyCheckinCard(
                        currentLevel = todayEnergy,
                        onLevelSelected = { viewModel.onEvent(HomeUiEvent.OnEnergyCheckin(it)) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // ── Insight card ─────────────────────────────────────────────
                    uiState.topInsight?.let { insight ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = insight.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = insight.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // ── Search field (conditionally shown) ──────────────────────────────
            if (showSearch) {
                item {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = { viewModel.onEvent(HomeUiEvent.OnSearchQuery(it)) },
                        placeholder = { Text("Search habits…") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { showSearch = false })
                    )
                }
            }

            // ── Quick-add ────────────────────────────────────────────────────────
            item {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = newHabitName,
                    onValueChange = { newHabitName = it },
                    placeholder = { Text("Quick add habit…") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (newHabitName.isNotBlank()) {
                            viewModel.onEvent(HomeUiEvent.OnAddHabitWithName(newHabitName))
                            newHabitName = ""
                        }
                    }),
                    trailingIcon = {
                        TextButton(onClick = {
                            if (newHabitName.isNotBlank()) {
                                viewModel.onEvent(HomeUiEvent.OnAddHabitWithName(newHabitName))
                                newHabitName = ""
                            }
                        }) { Text("Add") }
                    }
                )
            }

            // ── Category filter chips ─────────────────────────────────────────────
            if (uiState.usedCategories.size > 1) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = uiState.selectedCategory == null,
                            onClick = { viewModel.onEvent(HomeUiEvent.OnCategoryFilter(null)) },
                            label = { Text("All") }
                        )
                        HabitCategory.entries
                            .filter { it in uiState.usedCategories }
                            .forEach { cat ->
                                FilterChip(
                                    selected = uiState.selectedCategory == cat,
                                    onClick = {
                                        viewModel.onEvent(
                                            HomeUiEvent.OnCategoryFilter(
                                                if (uiState.selectedCategory == cat) null else cat
                                            )
                                        )
                                    },
                                    label = { Text(cat.name.lowercase().replaceFirstChar { it.uppercase() }) }
                                )
                            }
                    }
                }
            }

            // ── Habit list ────────────────────────────────────────────────────────
            items(uiState.filteredHabits) { todayHabit ->
                HabitCard(
                    name = todayHabit.habit.name,
                    isCompleted = todayHabit.isCompleted,
                    streak = todayHabit.streak.currentStreak,
                    color = todayHabit.habit.color,
                    onClick = { onHabitClick(todayHabit.habit.id) },
                    onToggle = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.onEvent(HomeUiEvent.OnToggleHabit(todayHabit.habit.id))
                        coroutineScope.launch {
                            val action = if (todayHabit.isCompleted) "uncompleted" else "completed"
                            val result = snackbarHostState.showSnackbar(
                                message = "Habit $action",
                                actionLabel = "Undo",
                                duration = SnackbarDuration.Short
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                viewModel.onEvent(HomeUiEvent.OnToggleHabit(todayHabit.habit.id))
                            }
                        }
                    },
                    onLongClick = { habitToDelete = todayHabit.habit },
                    // Weekly consistency fields
                    weeklyCount = todayHabit.weeklyConsistency?.thisWeekCount,
                    weeklyTarget = todayHabit.weeklyConsistency?.thisWeekTarget,
                    weeklyStreakWeeks = todayHabit.weeklyConsistency?.currentWeeks
                )
            }

            if (uiState.filteredHabits.isEmpty() && !uiState.isLoading) {
                item { EmptyHabitsState(hasFilter = uiState.selectedCategory != null || uiState.searchQuery.isNotBlank()) }
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }

        // ── Add Habit Dialog ─────────────────────────────────────────────────────
        if (showAddDialog) {
            AddEditHabitDialog(
                availableHabitsForStacking = uiState.habits.map { it.habit },
                onDismiss = { showAddDialog = false },
                onSave = { name, description, frequency, color, category, stackedId ->
                    viewModel.onEvent(HomeUiEvent.OnCreateHabit(name, description, frequency, color, category, stackedId))
                    showAddDialog = false
                    coroutineScope.launch { snackbarHostState.showSnackbar("Habit created") }
                }
            )
        }

        habitToEdit?.let { habit ->
            AddEditHabitDialog(
                initialHabit = habit,
                availableHabitsForStacking = uiState.habits.map { it.habit },
                onDismiss = { habitToEdit = null },
                onSave = { name, description, frequency, color, category, stackedId ->
                    viewModel.onEvent(HomeUiEvent.OnUpdateHabit(habit, name, description, frequency, color, category, stackedId))
                    habitToEdit = null
                    coroutineScope.launch { snackbarHostState.showSnackbar("Habit updated") }
                }
            )
        }

        habitToDelete?.let { habit ->
            AlertDialog(
                onDismissRequest = { habitToDelete = null },
                title = { Text("Archive Habit") },
                text = { Text("Are you sure you want to remove '${habit.name}'? Your past completion history in the Calendar will remain intact.") },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            viewModel.onEvent(HomeUiEvent.OnDeleteHabit(habit.id))
                            habitToDelete = null
                            coroutineScope.launch { snackbarHostState.showSnackbar("Habit archived") }
                        }
                    ) { Text("Archive") }
                },
                dismissButton = {
                    TextButton(onClick = { habitToDelete = null }) { Text("Cancel") }
                }
            )
        }

        // ── Template Sheet ──────────────────────────────────────────────────────
        if (showTemplateSheet) {
            HabitTemplateSheet(
                onDismiss = { showTemplateSheet = false },
                onConfirmTemplate = { names ->
                    viewModel.onEvent(HomeUiEvent.OnCreateHabitFromTemplate(names))
                    showTemplateSheet = false
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("${names.size} habits created from template")
                    }
                }
            )
        }
    }
}


@Composable
private fun EmptyHabitsState(hasFilter: Boolean = false) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (hasFilter) {
            Text("No habits match your filter", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Try a different category or clear the search.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center)
        } else {
            Text("No habits scheduled for today", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Type a habit above for zero-friction creation, or tap '+' to configure custom schedule & colors.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
