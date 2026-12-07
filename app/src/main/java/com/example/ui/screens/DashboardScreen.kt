package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HabitItem
import com.example.ui.DashboardUiState
import com.example.ui.HabitWithStats
import com.example.ui.components.GoldenShieldBadge
import com.example.ui.components.HabitActionCard
import com.example.ui.components.QuickHabitChip
import com.example.ui.components.WeekDaysStrip

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onStartHabit: (HabitItem) -> Unit,
    onOpenStats: () -> Unit,
    onAddCustomHabit: (title: String, category: String, durationMinutes: Int) -> Unit,
    onAdjustHabitCount: (habitId: String, delta: Int) -> Unit,
    onUpdateHabitDuration: (habitId: String, durationMinutes: Int) -> Unit,
    onRemoveHabit: (habitId: String) -> Unit,
    onRestoreDefaultHabits: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showManagerSheet by remember { mutableStateOf(false) }

    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            MaterialTheme.colorScheme.background,
        ),
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 104.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${stringResource(R.string.streak_label, uiState.streakDays)} \uD83D\uDD25",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    GoldenShieldBadge(
                        streakDays = uiState.streakDays,
                        onClick = onOpenStats,
                    )
                }
            }

            item {
                WeekDaysStrip(
                    days = uiState.weekDays,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }

            item {
                DailyProgressCard(
                    completedCount = uiState.completedPrimaryTodayCount,
                    totalCount = uiState.totalPrimaryCount,
                    progressFraction = uiState.dailyProgressFraction,
                    progressPercent = uiState.dailyProgressPercent,
                )
            }

            items(
                items = uiState.primaryHabits,
                key = { it.habit.id },
            ) { item ->
                HabitActionCard(
                    item = item,
                    onStartClick = onStartHabit,
                )
            }

            if (uiState.quickHabits.isNotEmpty()) {
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.more_habits_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(
                                items = uiState.quickHabits,
                                key = { it.habit.id },
                            ) { item ->
                                QuickHabitChip(
                                    item = item,
                                    onClick = onStartHabit,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.student_credit),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("student_credit_footer"),
                    )
                }
            }
        }

        // Prominent Golden Plus (+) FAB in the corner to edit/adjust/add habits
        FloatingActionButton(
            onClick = { showManagerSheet = true },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 8.dp,
                pressedElevation = 10.dp,
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .size(60.dp)
                .border(2.dp, Color.White, CircleShape)
                .testTag("add_habit_fab"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.add_habit_cd),
                modifier = Modifier.size(30.dp),
            )
        }
    }

    if (showManagerSheet) {
        HabitManagerBottomSheet(
            habits = uiState.allHabitsStats,
            hasHiddenDefaults = uiState.hasHiddenDefaults,
            onDismiss = { showManagerSheet = false },
            onAddHabit = onAddCustomHabit,
            onAdjustCount = onAdjustHabitCount,
            onUpdateDuration = onUpdateHabitDuration,
            onRemoveHabit = onRemoveHabit,
            onRestoreDefaults = onRestoreDefaultHabits,
        )
    }
}

@Composable
private fun DailyProgressCard(
    completedCount: Int,
    totalCount: Int,
    progressFraction: Float,
    progressPercent: Int,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(stiffness = 300f),
        label = "daily_progress_bar",
    )

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = com.example.ui.theme.WarmIvorySurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_progress_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.daily_progress_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(
                        R.string.daily_progress_summary,
                        completedCount,
                        totalCount,
                        progressPercent,
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.testTag("daily_progress_label"),
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .testTag("daily_progress_bar"),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                strokeCap = StrokeCap.Round,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitManagerBottomSheet(
    habits: List<HabitWithStats>,
    hasHiddenDefaults: Boolean,
    onDismiss: () -> Unit,
    onAddHabit: (title: String, category: String, durationMinutes: Int) -> Unit,
    onAdjustCount: (habitId: String, delta: Int) -> Unit,
    onUpdateDuration: (habitId: String, durationMinutes: Int) -> Unit,
    onRemoveHabit: (habitId: String) -> Unit,
    onRestoreDefaults: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newTitle by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf("") }
    var newDurationMinutes by remember { mutableIntStateOf(10) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.manager_sheet_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.add_habit_cancel))
                    }
                }
            }

            // Section 1: Add New Habit
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.add_habit_dialog_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            label = { Text(stringResource(R.string.add_habit_name_label)) },
                            placeholder = { Text(stringResource(R.string.add_habit_name_placeholder)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_habit_title_input"),
                        )
                        OutlinedTextField(
                            value = newCategory,
                            onValueChange = { newCategory = it },
                            label = { Text(stringResource(R.string.add_habit_category_label)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_habit_category_input"),
                        )

                        // Duration stepper for new habit
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.manager_duration_label, newDurationMinutes),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                StepperIconButton(
                                    icon = Icons.Rounded.Remove,
                                    contentDescription = stringResource(R.string.manager_decrease_cd),
                                    enabled = newDurationMinutes > 1,
                                    onClick = {
                                        newDurationMinutes = (newDurationMinutes - 5).coerceAtLeast(1)
                                    },
                                )
                                Text(
                                    text = stringResource(R.string.habit_minutes_short, newDurationMinutes),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                                StepperIconButton(
                                    icon = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.manager_increase_cd),
                                    enabled = newDurationMinutes < 60,
                                    onClick = {
                                        newDurationMinutes = if (newDurationMinutes == 1) 5 else (newDurationMinutes + 5).coerceAtMost(60)
                                    },
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onAddHabit(newTitle, newCategory, newDurationMinutes)
                                newTitle = ""
                                newCategory = ""
                                newDurationMinutes = 10
                            },
                            enabled = newTitle.trim().isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("confirm_add_habit_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.add_habit_confirm))
                        }
                    }
                }
            }

            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.manager_current_habits),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            // Section 2: Edit Existing Habits (Increase/Decrease Count & Duration, Delete)
            items(
                items = habits,
                key = { it.habit.id },
            ) { item ->
                ManagerHabitRow(
                    item = item,
                    canRemove = habits.size > 1,
                    onIncreaseCount = { onAdjustCount(item.habit.id, 1) },
                    onDecreaseCount = { onAdjustCount(item.habit.id, -1) },
                    onIncreaseDuration = {
                        val next = if (item.habit.durationMinutes == 1) 5 else (item.habit.durationMinutes + 5).coerceAtMost(60)
                        onUpdateDuration(item.habit.id, next)
                    },
                    onDecreaseDuration = {
                        val next = (item.habit.durationMinutes - 5).coerceAtLeast(1)
                        onUpdateDuration(item.habit.id, next)
                    },
                    onRemove = { onRemoveHabit(item.habit.id) },
                )
            }

            if (hasHiddenDefaults) {
                item {
                    OutlinedButton(
                        onClick = onRestoreDefaults,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.manager_restore_defaults))
                    }
                }
            }
        }
    }
}

@Composable
private fun ManagerHabitRow(
    item: HabitWithStats,
    canRemove: Boolean,
    onIncreaseCount: () -> Unit,
    onDecreaseCount: () -> Unit,
    onIncreaseDuration: () -> Unit,
    onDecreaseDuration: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.habit.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (canRemove) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.testTag("remove_habit_${item.habit.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.manager_delete_habit_cd),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            // Completion count stepper (+ / -)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.manager_count_label, item.completedCount),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StepperIconButton(
                        icon = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.manager_decrease_cd),
                        enabled = item.completedCount > 0,
                        onClick = onDecreaseCount,
                        modifier = Modifier.testTag("decrease_count_${item.habit.id}"),
                    )
                    Text(
                        text = item.completedCount.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    StepperIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.manager_increase_cd),
                        enabled = true,
                        onClick = onIncreaseCount,
                        modifier = Modifier.testTag("increase_count_${item.habit.id}"),
                    )
                }
            }

            // Duration stepper (+ / -)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.manager_duration_label, item.habit.durationMinutes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StepperIconButton(
                        icon = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.manager_decrease_cd),
                        enabled = item.habit.durationMinutes > 1,
                        onClick = onDecreaseDuration,
                    )
                    Text(
                        text = stringResource(R.string.habit_minutes_short, item.habit.durationMinutes),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    StepperIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.manager_increase_cd),
                        enabled = item.habit.durationMinutes < 60,
                        onClick = onIncreaseDuration,
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        },
        modifier = modifier.size(36.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                },
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
