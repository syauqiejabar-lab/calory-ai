package com.calory.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AiEngine(val label: String, val description: String) {
    ON_DEVICE("On-device (free)", "Runs on your phone. Works offline, no account or key needed."),
    CLAUDE("Claude AI", "More accurate, handles mixed plates. Needs your own Claude API key."),
}

data class AppSettings(
    val engine: AiEngine = AiEngine.ON_DEVICE,
    val apiKey: String = "",
    val model: AiModel = AiModel.OPUS,
    val calorieGoal: Int = 2000,
    val proteinGoalG: Int = 120,
    val carbsGoalG: Int = 250,
    val fatGoalG: Int = 65,
)

enum class AiModel(val id: String, val label: String, val description: String) {
    OPUS("claude-opus-5-5", "Claude Opus 5.5", "Most accurate (default)"),
    SONNET("claude-sonnet-5-5", "Claude Sonnet 5.5", "Faster, cheaper"),
    HAIKU("claude-haiku-5-5", "Claude Haiku 5.5", "Fastest, cheapest"),
}

/**
 * Settings live in app-private SharedPreferences. The API key never leaves the device
 * except in requests to api.anthropic.com, and app backups are turned off.
 */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun read() = AppSettings(
        engine = runCatching { AiEngine.valueOf(prefs.getString("engine", AiEngine.ON_DEVICE.name)!!) }
            .getOrDefault(AiEngine.ON_DEVICE),
        apiKey = prefs.getString("api_key", "") ?: "",
        model = runCatching { AiModel.valueOf(prefs.getString("model", AiModel.OPUS.name)!!) }
            .getOrDefault(AiModel.OPUS),
        calorieGoal = prefs.getInt("calorie_goal", 2000),
        proteinGoalG = prefs.getInt("protein_goal", 120),
        carbsGoalG = prefs.getInt("carbs_goal", 250),
        fatGoalG = prefs.getInt("fat_goal", 65),
    )

    fun save(s: AppSettings) {
        prefs.edit()
            .putString("engine", s.engine.name)
            .putString("api_key", s.apiKey.trim())
            .putString("model", s.model.name)
            .putInt("calorie_goal", s.calorieGoal)
            .putInt("protein_goal", s.proteinGoalG)
            .putInt("carbs_goal", s.carbsGoalG)
            .putInt("fat_goal", s.fatGoalG)
            .apply()
        _settings.value = read()
    }
}
