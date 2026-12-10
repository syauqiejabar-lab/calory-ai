package com.calory.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ListItem
import com.calory.app.local.NutritionDb
import com.calory.app.local.NutritionInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.calory.app.data.MealType
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReviewScreen(vm: CaloryViewModel, onClose: () -> Unit) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val d = draft
    var confirmDelete by remember { mutableStateOf(false) }
    var showFoodSearch by remember { mutableStateOf(false) }

    val close = {
        vm.discardDraft()
        onClose()
    }
    BackHandler { close() }

    if (d == null) {
        // Nothing to review (e.g. after process death); go back.
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TextButton(onClick = onClose) { Text("Back") }
        }
        return
    }
    val isExisting = d.existingTimestamp != null

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(if (isExisting) "Edit meal" else "Review meal") },
                navigationIcon = {
                    IconButton(onClick = close) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    if (isExisting) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete meal")
                        }
                    }
                },
            )
        },
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().padding(16.dp).imePadding(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Total", style = MaterialTheme.typography.labelMedium)
                    Text("${d.totalCalories} kcal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { vm.saveDraft(onClose) },
                    enabled = !d.analyzing && d.items.isNotEmpty(),
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isExisting) "Save changes" else "Log meal")
                }
            }
        },
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            d.photoPath?.let { path ->
                AsyncImage(
                    model = File(path),
                    contentDescription = "Meal photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp).clip(RoundedCornerShape(16.dp)),
                )
            }

            if (d.analyzing) {
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.height(28.dp).width(28.dp))
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text("Analyzing your food…", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Claude is identifying items and estimating portions.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            d.error?.let { msg ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(msg, color = MaterialTheme.colorScheme.onErrorContainer)
                        if (d.photoBytes != null) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { vm.reanalyze() }) { Text("Try again") }
                                OutlinedButton(onClick = { vm.addItem() }) { Text("Enter by hand") }
                            }
                        }
                    }
                }
            }

            if (d.notFood) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Text(
                        if (d.usedOnDevice) "No food recognized in this photo. Pick a dish below, choose one from the food list, or enter it by hand."
                        else "Claude didn't find any food in this photo. Add a hint below and try again, or enter items by hand.",
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            if (!d.analyzing && (d.notes != null || d.confidence != null) && !d.notFood) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            d.confidence?.let {
                                Text(
                                    (if (d.usedOnDevice) "On-device estimate" else "Claude estimate") + " · $it confidence",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                            d.notes?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                "Check the numbers and edit anything that looks off before saving.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            if (d.usedOnDevice && d.predictions.isNotEmpty() && !d.analyzing) {
                Text("Not right? Tap the correct dish:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    d.predictions.forEach { p ->
                        val selected = d.items.firstOrNull()?.name.equals(
                            p.label.replace('_', ' ').replaceFirstChar { it.uppercase() }, ignoreCase = true
                        )
                        FilterChip(
                            selected = selected,
                            onClick = { vm.choosePrediction(p.label) },
                            label = { Text("${p.label.replace('_', ' ')} ${(p.score * 100).toInt()}%") },
                        )
                    }
                }
            }

            if (d.photoBytes != null && !d.analyzing && !d.usedOnDevice) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = d.hint,
                        onValueChange = { v -> vm.updateDraft { it.copy(hint = v) } },
                        label = { Text("Hint for AI (optional)") },
                        placeholder = { Text("e.g. 2 eggs, fried in butter") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { vm.reanalyze() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Re-analyze with hint")
                    }
                }
            }

            OutlinedTextField(
                value = d.title,
                onValueChange = { v -> vm.updateDraft { it.copy(title = v) } },
                label = { Text("Meal name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MealType.entries.forEach { type ->
                    FilterChip(
                        selected = d.mealType == type,
                        onClick = { vm.updateDraft { it.copy(mealType = type) } },
                        label = { Text(type.label) },
                    )
                }
            }

            Text("Food items", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            d.items.forEach { item ->
                ItemEditor(
                    item = item,
                    onChange = { updated -> vm.updateItem(item.key) { updated } },
                    onRemove = { vm.removeItem(item.key) },
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showFoodSearch = true }, enabled = !d.analyzing) {
                    Icon(Icons.Default.Search, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Food list")
                }
                OutlinedButton(onClick = { vm.addItem() }, enabled = !d.analyzing) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Blank item")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showFoodSearch) {
        FoodSearchDialog(
            onPick = { vm.addFromDb(it); showFoodSearch = false },
            onDismiss = { showFoodSearch = false },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this meal?") },
            text = { Text("It will be removed from your log.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteMeal(d.id)
                    vm.discardDraft()
                    onClose()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ItemEditor(item: EditableItem, onChange: (EditableItem) -> Unit, onRemove: () -> Unit) {
    val number = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = item.name,
                    onValueChange = { onChange(item.copy(name = it)) },
                    label = { Text("Food") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRemove) { Icon(Icons.Default.Delete, contentDescription = "Remove item") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = item.portion,
                    onValueChange = { onChange(item.copy(portion = it)) },
                    label = { Text("Portion") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f),
                )
                OutlinedTextField(
                    value = item.calories,
                    onValueChange = { onChange(item.copy(calories = it.filterNumber())) },
                    label = { Text("kcal") },
                    singleLine = true,
                    keyboardOptions = number,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = item.protein,
                    onValueChange = { onChange(item.copy(protein = it.filterNumber())) },
                    label = { Text("Protein g") },
                    singleLine = true,
                    keyboardOptions = number,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = item.carbs,
                    onValueChange = { onChange(item.copy(carbs = it.filterNumber())) },
                    label = { Text("Carbs g") },
                    singleLine = true,
                    keyboardOptions = number,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = item.fat,
                    onValueChange = { onChange(item.copy(fat = it.filterNumber())) },
                    label = { Text("Fat g") },
                    singleLine = true,
                    keyboardOptions = number,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun String.filterNumber(): String {
    val cleaned = replace(',', '.').filter { it.isDigit() || it == '.' }
    val firstDot = cleaned.indexOf('.')
    return if (firstDot < 0) cleaned else cleaned.substring(0, firstDot + 1) + cleaned.substring(firstDot + 1).replace(".", "")
}

@Composable
private fun FoodSearchDialog(onPick: (NutritionInfo) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val results = if (query.isBlank()) NutritionDb.all.take(30) else NutritionDb.search(query, 30)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add from food list") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search, e.g. laksa") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(results, key = { it.name + it.serving }) { f ->
                        ListItem(
                            headlineContent = { Text(f.name) },
                            supportingContent = { Text("${f.serving} · P ${f.proteinG.toInt()}g C ${f.carbsG.toInt()}g F ${f.fatG.toInt()}g") },
                            trailingContent = { Text("${f.calories} kcal") },
                            modifier = Modifier.clickable { onPick(f) },
                        )
                    }
                    if (results.isEmpty()) {
                        item { Text("No match. Use \"Blank item\" to type it in.", modifier = Modifier.padding(8.dp)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
