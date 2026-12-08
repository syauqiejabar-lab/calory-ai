package com.calory.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.calory.app.data.DayTotals
import com.calory.app.data.totals
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")

@Composable
fun HistoryScreen(vm: CaloryViewModel, onOpenDay: (String) -> Unit) {
    val meals by vm.meals.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()

    val days: List<DayTotals> = meals.groupBy { it.date }
        .map { (date, list) -> list.totals(date) }
        .sortedByDescending { it.date }

    val last7 = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()).toString() }
        .map { date -> days.firstOrNull { it.date == date } ?: DayTotals(date, 0, 0.0, 0.0, 0.0, 0) }
    val logged = last7.filter { it.mealCount > 0 }
    val avg = if (logged.isEmpty()) 0 else logged.sumOf { it.calories } / logged.size

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("History", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Last 7 days", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Average $avg kcal on logged days · goal ${settings.calorieGoal}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    WeekChart(last7, settings.calorieGoal)
                    Row(Modifier.fillMaxWidth()) {
                        last7.forEach {
                            Text(
                                LocalDate.parse(it.date).dayOfWeek.name.take(1),
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
        }
        if (days.isEmpty()) {
            item { Text("No meals logged yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(days, key = { it.date }) { day ->
            DayRow(day, settings.calorieGoal) { onOpenDay(day.date) }
        }
    }
}

@Composable
private fun WeekChart(days: List<DayTotals>, goal: Int) {
    val primary = MaterialTheme.colorScheme.primary
    val over = MaterialTheme.colorScheme.error
    val line = MaterialTheme.colorScheme.outline
    val maxVal = maxOf(goal, days.maxOfOrNull { it.calories } ?: 0).coerceAtLeast(1) * 1.1f
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        val slot = size.width / days.size
        val barW = slot * 0.55f
        days.forEachIndexed { i, d ->
            val h = size.height * (d.calories / maxVal)
            drawRoundRect(
                color = if (d.calories > goal) over else primary,
                topLeft = Offset(i * slot + (slot - barW) / 2, size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(6.dp.toPx()),
            )
        }
        val gy = size.height * (1 - goal / maxVal)
        drawLine(
            line, Offset(0f, gy), Offset(size.width, gy),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
        )
    }
}

@Composable
private fun DayRow(day: DayTotals, goal: Int, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    val date = LocalDate.parse(day.date)
                    val label = when (date) {
                        LocalDate.now() -> "Today"
                        LocalDate.now().minusDays(1) -> "Yesterday"
                        else -> date.format(dayFormat)
                    }
                    Text(label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${day.mealCount} meals · P ${day.proteinG.toInt()}g · C ${day.carbsG.toInt()}g · F ${day.fatG.toInt()}g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text("${day.calories} kcal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { if (goal > 0) (day.calories.toFloat() / goal).coerceIn(0f, 1f) else 0f },
                color = if (day.calories > goal) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                strokeCap = StrokeCap.Round,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayScreen(vm: CaloryViewModel, date: String, onBack: () -> Unit, onOpenReview: () -> Unit) {
    val meals by vm.meals.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val dayMeals = meals.filter { it.date == date }
    val totals = dayMeals.totals(date)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(LocalDate.parse(date).format(dayFormat)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                vm.startManual()
                vm.updateDraft { it.copy(date = date) }
                onOpenReview()
            }) { Icon(Icons.Default.Add, contentDescription = "Add meal to this day") }
        },
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CalorieRing(totals.calories, settings.calorieGoal, 150.dp)
                        Spacer(Modifier.height(12.dp))
                        MacroRow(
                            totals.proteinG, totals.carbsG, totals.fatG,
                            settings.proteinGoalG, settings.carbsGoalG, settings.fatGoalG,
                        )
                    }
                }
            }
            items(dayMeals, key = { it.id }) { meal ->
                MealCard(meal) {
                    vm.startEdit(meal)
                    onOpenReview()
                }
            }
        }
    }
}
