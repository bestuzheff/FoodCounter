package com.bestuzheff.foodcounter.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.domain.model.WeekSummary
import com.bestuzheff.foodcounter.ui.common.formatDate
import com.bestuzheff.foodcounter.ui.common.formatKcal
import com.bestuzheff.foodcounter.ui.common.formatMacro
import com.bestuzheff.foodcounter.ui.common.formatWeekdayShort
import com.bestuzheff.foodcounter.ui.components.MealPickerSheet
import com.bestuzheff.foodcounter.ui.components.ProgressBar
import com.bestuzheff.foodcounter.ui.theme.macroColors
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenGoals: () -> Unit,
    onScan: (LocalDate) -> Unit,
    onAdd: (LocalDate, MealType) -> Unit,
) {
    val viewModel: HomeViewModel = hiltViewModel()
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    var mealPickerOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Главная")
                        Text(
                            text = formatDate(ui.date),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                CalorieCard(
                    ui = ui,
                    onOpenGoals = onOpenGoals,
                )
            }
            item {
                MacroCards(ui)
            }
            item {
                WeekChartCard(
                    week = ui.week,
                    goalKcal = ui.goals.kcal,
                )
            }
            item {
                QuickActions(
                    onScan = { onScan(ui.date) },
                    onAdd = { mealPickerOpen = true },
                )
            }
        }
    }

    if (mealPickerOpen) {
        MealPickerSheet(
            onDismiss = { mealPickerOpen = false },
            onSelect = { meal ->
                mealPickerOpen = false
                onAdd(ui.date, meal)
            },
        )
    }
}

@Composable
private fun CalorieCard(
    ui: HomeUiState,
    onOpenGoals: () -> Unit,
) {
    val totals = ui.totals
    val goal = ui.goals.kcal
    val remaining = ui.remainingKcal
    val progress = (ui.kcalProgress ?: 0f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        label = "calorie-progress",
    )
    val overGoal = remaining != null && remaining < 0
    val ringColor = if (overGoal) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.macroColors.kcal
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Калории сегодня",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth(),
            )

            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                    val strokeWidth = 16.dp.toPx()
                    val inset = strokeWidth / 2
                    val arcSize = Size(
                        width = size.width - strokeWidth,
                        height = size.height - strokeWidth,
                    )
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatKcal(totals.kcal),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 44.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    Text(
                        text = "ккал съедено",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (goal != null) {
                        Text(
                            text = "из $goal",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            when {
                goal == null -> {
                    Text(
                        text = "Цель по калориям не задана",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onOpenGoals) {
                        Text("Задать цель")
                    }
                }
                remaining != null && remaining >= 0 -> {
                    Text(
                        text = "Осталось $remaining ккал",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                else -> {
                    Text(
                        text = "Превышение на ${-(remaining ?: 0)} ккал",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun MacroCards(ui: HomeUiState) {
    val totals = ui.totals
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MacroCard(
            label = "Белки",
            value = totals.protein,
            goal = ui.goals.protein,
            color = MaterialTheme.macroColors.protein,
            modifier = Modifier.weight(1f),
        )
        MacroCard(
            label = "Жиры",
            value = totals.fat,
            goal = ui.goals.fat,
            color = MaterialTheme.macroColors.fat,
            modifier = Modifier.weight(1f),
        )
        MacroCard(
            label = "Углеводы",
            value = totals.carbs,
            goal = ui.goals.carbs,
            color = MaterialTheme.macroColors.carbs,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MacroCard(
    label: String,
    value: Double,
    goal: Double?,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val progress = goal?.takeIf { it > 0 }?.let { (value / it).toFloat() }
    val overGoal = progress != null && progress > 1f
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = formatMacro(value),
                style = MaterialTheme.typography.titleLarge,
                color = if (overGoal) MaterialTheme.colorScheme.error else color,
                maxLines = 1,
            )
            if (goal != null) {
                Text(
                    text = "из ${formatMacro(goal)} г",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                ProgressBar(
                    fraction = progress ?: 0f,
                    height = 5.dp,
                    progressColor = if (overGoal) MaterialTheme.colorScheme.error else color,
                )
            } else {
                Text(
                    text = "цель не задана",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun daysWithDataText(count: Int): String = when {
    count % 10 == 1 && count % 100 != 11 -> "$count день с записями"
    count % 10 in 2..4 && count % 100 !in 12..14 -> "$count дня с записями"
    else -> "$count дней с записями"
}

@Composable
private fun WeekChartCard(
    week: WeekSummary,
    goalKcal: Int?,
) {
    val maxValue = week.maxKcal.coerceAtLeast(1.0)
    val average = week.averageKcal
    val selectedDate = week.days.lastOrNull()?.date

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Последние 7 дней",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = if (average == null) {
                            "Нет данных за неделю"
                        } else {
                            "В среднем ${formatKcal(average)} ккал · ${daysWithDataText(week.daysWithData)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (goalKcal != null) {
                    Text(
                        text = "Цель $goalKcal",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                week.days.forEach { day ->
                    val fraction = (day.nutrition.kcal / maxValue).toFloat().coerceIn(0f, 1f)
                    val isSelected = day.date == selectedDate
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Box(
                            modifier = Modifier
                                .height(82.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .fillMaxHeight(fraction.coerceAtLeast(if (day.hasEntries) 0.04f else 0f))
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.macroColors.kcal
                                        } else {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                        }
                                    ),
                            )
                        }
                        Text(
                            text = formatWeekdayShort(day.date),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
            }
            Text(
                text = "Высота столбика — калории за день. Выбранный день выделен.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QuickActions(
    onScan: () -> Unit,
    onAdd: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onScan,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.QrCodeScanner, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Сканировать")
        }
        FilledTonalButton(
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Добавить")
        }
    }
}
