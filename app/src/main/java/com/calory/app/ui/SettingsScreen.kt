package com.calory.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.calory.app.data.AiEngine
import com.calory.app.data.AiModel
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen(vm: CaloryViewModel) {
    val current by vm.settings.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current

    var engine by remember(current) { mutableStateOf(current.engine) }
    var apiKey by remember(current) { mutableStateOf(current.apiKey) }
    var showKey by remember { mutableStateOf(false) }
    var model by remember(current) { mutableStateOf(current.model) }
    var calories by remember(current) { mutableStateOf(current.calorieGoal.toString()) }
    var protein by remember(current) { mutableStateOf(current.proteinGoalG.toString()) }
    var carbs by remember(current) { mutableStateOf(current.carbsGoalG.toString()) }
    var fat by remember(current) { mutableStateOf(current.fatGoalG.toString()) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(saved) {
        if (saved) { delay(2000); saved = false }
    }

    val number = KeyboardOptions(keyboardType = KeyboardType.Number)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Food recognition", style = MaterialTheme.typography.titleMedium)
                AiEngine.entries.forEach { e ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = engine == e, onClick = { engine = e }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = engine == e, onClick = { engine = e })
                        Column {
                            Text(e.label)
                            Text(e.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (engine == AiEngine.CLAUDE) Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Claude API", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Photos are analyzed with your own Claude API key. The key is stored only on this phone " +
                        "and is sent only to api.anthropic.com.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it.trim() },
                    label = { Text("API key (sk-ant-…)") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Show key")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "Get a key at console.anthropic.com",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.clickable { uri.openUri("https://console.anthropic.com/settings/keys") },
                )
                Spacer(Modifier.height(4.dp))
                Text("Model", style = MaterialTheme.typography.titleSmall)
                AiModel.entries.forEach { m ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = model == m, onClick = { model = m }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = model == m, onClick = { model = m })
                        Column {
                            Text(m.label)
                            Text(m.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Daily goals", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = calories,
                    onValueChange = { calories = it.filter(Char::isDigit) },
                    label = { Text("Calories (kcal)") },
                    singleLine = true,
                    keyboardOptions = number,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(protein, { protein = it.filter(Char::isDigit) }, label = { Text("Protein g") },
                        singleLine = true, keyboardOptions = number, modifier = Modifier.weight(1f))
                    OutlinedTextField(carbs, { carbs = it.filter(Char::isDigit) }, label = { Text("Carbs g") },
                        singleLine = true, keyboardOptions = number, modifier = Modifier.weight(1f))
                    OutlinedTextField(fat, { fat = it.filter(Char::isDigit) }, label = { Text("Fat g") },
                        singleLine = true, keyboardOptions = number, modifier = Modifier.weight(1f))
                }
            }
        }

        Button(
            onClick = {
                vm.saveSettings(
                    current.copy(
                        engine = engine,
                        apiKey = apiKey,
                        model = model,
                        calorieGoal = calories.toIntOrNull()?.coerceIn(500, 10000) ?: current.calorieGoal,
                        proteinGoalG = protein.toIntOrNull() ?: current.proteinGoalG,
                        carbsGoalG = carbs.toIntOrNull() ?: current.carbsGoalG,
                        fatGoalG = fat.toIntOrNull() ?: current.fatGoalG,
                    )
                )
                saved = true
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (saved) "Saved ✓" else "Save") }

        Text(
            "AI estimates are approximate. Always check portions and numbers before logging.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
