package com.calory.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.calory.app.ai.FoodAnalysisException
import com.calory.app.ai.FoodAnalyzer
import com.calory.app.ai.ImageUtils
import com.calory.app.data.AiEngine
import com.calory.app.data.AppSettings
import com.calory.app.local.FoodPrediction
import com.calory.app.local.FoodRecognizer
import com.calory.app.local.NutritionDb
import com.calory.app.local.NutritionInfo
import com.calory.app.data.FoodItem
import com.calory.app.data.MealEntry
import com.calory.app.data.MealRepository
import com.calory.app.data.MealType
import com.calory.app.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

/** One editable row on the review screen. Numbers are kept as text while the user types. */
data class EditableItem(
    val key: String = UUID.randomUUID().toString(),
    val name: String = "",
    val portion: String = "",
    val calories: String = "",
    val protein: String = "",
    val carbs: String = "",
    val fat: String = "",
) {
    fun toFoodItem() = FoodItem(
        name = name.trim().ifEmpty { "Food" },
        portion = portion.trim(),
        calories = calories.toDoubleOrNull()?.toInt()?.coerceAtLeast(0) ?: 0,
        proteinG = protein.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
        carbsG = carbs.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
        fatG = fat.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
    )

    companion object {
        fun from(f: FoodItem) = EditableItem(
            name = f.name,
            portion = f.portion,
            calories = f.calories.toString(),
            protein = f.proteinG.fmt(),
            carbs = f.carbsG.fmt(),
            fat = f.fatG.fmt(),
        )
    }
}

data class MealDraft(
    val id: String = UUID.randomUUID().toString(),
    val existingTimestamp: Long? = null,
    val date: String = LocalDate.now().toString(),
    val title: String = "",
    val mealType: MealType = defaultMealType(),
    val items: List<EditableItem> = emptyList(),
    val photoPath: String? = null,
    val photoBytes: ByteArray? = null,
    val notes: String? = null,
    val confidence: String? = null,
    val hint: String = "",
    val analyzing: Boolean = false,
    val error: String? = null,
    val notFood: Boolean = false,
    /** On-device matches (best first) so the user can switch to the right dish. */
    val predictions: List<FoodPrediction> = emptyList(),
    val usedOnDevice: Boolean = false,
) {
    val totalCalories: Int get() = items.sumOf { it.calories.toDoubleOrNull()?.toInt() ?: 0 }
}

class CaloryViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = MealRepository(app)
    private val settingsStore = SettingsStore(app)

    val meals: StateFlow<List<MealEntry>> = repo.meals
    val settings: StateFlow<AppSettings> = settingsStore.settings

    private val _draft = MutableStateFlow<MealDraft?>(null)
    val draft: StateFlow<MealDraft?> = _draft.asStateFlow()

    private var analysisJob: Job? = null

    init {
        viewModelScope.launch { repo.load() }
    }

    fun saveSettings(s: AppSettings) = settingsStore.save(s)

    // ---- Draft lifecycle ----

    /** Start a new entry from a photo (camera or gallery) and send it to Claude. */
    fun startFromPhoto(uri: Uri) {
        val draft = MealDraft(analyzing = true)
        _draft.value = draft
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            try {
                val jpeg = withContext(Dispatchers.IO) { ImageUtils.loadScaledJpeg(getApplication(), uri) }
                val path = withContext(Dispatchers.IO) { ImageUtils.savePhoto(getApplication(), jpeg, draft.id) }
                _draft.update { it?.copy(photoPath = path, photoBytes = jpeg) }
                runAnalysis()
            } catch (e: Exception) {
                _draft.update { it?.copy(analyzing = false, error = e.message ?: "Couldn't open that photo.") }
            }
        }
    }

    /** Re-run the AI on the same photo, using the hint the user typed. */
    fun reanalyze() {
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch { runAnalysis() }
    }

    private suspend fun runAnalysis() {
        val current = _draft.value ?: return
        val bytes = current.photoBytes ?: return
        val s = settings.value
        _draft.update { it?.copy(analyzing = true, error = null, notFood = false) }
        if (s.engine == AiEngine.CLAUDE && s.apiKey.isNotBlank()) runClaude(bytes, current.hint, s)
        else runOnDevice(bytes)
    }

    private suspend fun runOnDevice(bytes: ByteArray) {
        try {
            val preds = withContext(Dispatchers.Default) {
                FoodRecognizer.get(getApplication()).classify(bytes, topK = 6)
            }
            val top = preds.firstOrNull()
            if (top == null || top.label.startsWith("__")) {
                _draft.update {
                    it?.copy(
                        analyzing = false, notFood = true, usedOnDevice = true,
                        predictions = preds.filterNot { p -> p.label.startsWith("__") },
                    )
                }
                return
            }
            val foods = preds.filterNot { it.label.startsWith("__") }
            val info = NutritionDb.lookup(top.label)
            _draft.update { d ->
                d?.copy(
                    analyzing = false,
                    usedOnDevice = true,
                    predictions = foods,
                    title = info.name,
                    items = listOf(info.toEditable()),
                    confidence = when {
                        top.score >= 0.6f -> "high"
                        top.score >= 0.3f -> "medium"
                        else -> "low"
                    },
                    notes = if (info.estimated) {
                        "Recognized on your phone. Calories are a rough guess for this kind of dish, so please check them."
                    } else {
                        "Recognized on your phone. Numbers are for a typical serving (${info.serving}), so adjust if yours differs."
                    },
                )
            }
        } catch (e: Exception) {
            _draft.update {
                it?.copy(analyzing = false, error = "On-device recognition failed (${e.message}). You can enter this meal by hand.")
            }
        }
    }

    /** User tapped a different on-device match: swap the first item for that dish. */
    fun choosePrediction(label: String) {
        val info = NutritionDb.lookup(label)
        updateDraft { d ->
            val rest = d.items.drop(1)
            d.copy(title = info.name, items = listOf(info.toEditable()) + rest)
        }
    }

    /** Add a food picked from the offline food list. */
    fun addFromDb(info: NutritionInfo) = updateDraft { d ->
        val items = d.items.filterNot { it.name.isBlank() && it.calories.isBlank() } + info.toEditable()
        d.copy(items = items, title = d.title.ifBlank { info.name })
    }

    private suspend fun runClaude(bytes: ByteArray, hint: String, s: AppSettings) {
        try {
            val result = withContext(Dispatchers.IO) {
                FoodAnalyzer(s.apiKey, s.model.id).analyze(bytes, hint)
            }
            _draft.update { d ->
                d?.copy(
                    analyzing = false,
                    usedOnDevice = false,
                    predictions = emptyList(),
                    notFood = !result.isFood,
                    title = result.mealTitle,
                    items = result.items.map {
                        EditableItem(
                            name = it.name,
                            portion = it.portion,
                            calories = it.calories.toString(),
                            protein = it.proteinG.fmt(),
                            carbs = it.carbsG.fmt(),
                            fat = it.fatG.fmt(),
                        )
                    },
                    notes = result.notes,
                    confidence = result.confidence,
                )
            }
        } catch (e: FoodAnalysisException) {
            _draft.update { it?.copy(analyzing = false, error = e.message) }
        } catch (e: Exception) {
            _draft.update { it?.copy(analyzing = false, error = "Something went wrong: ${e.message}") }
        }
    }

    /** Start a blank entry with no photo. */
    fun startManual() {
        analysisJob?.cancel()
        _draft.value = MealDraft(items = listOf(EditableItem()))
    }

    /** Open a saved entry for editing. */
    fun startEdit(entry: MealEntry) {
        analysisJob?.cancel()
        _draft.value = MealDraft(
            id = entry.id,
            existingTimestamp = entry.timestamp,
            date = entry.date,
            title = entry.title,
            mealType = entry.mealType,
            items = entry.items.map { EditableItem.from(it) },
            photoPath = entry.photoPath,
            notes = entry.aiNotes,
        )
    }

    fun updateDraft(transform: (MealDraft) -> MealDraft) = _draft.update { it?.let(transform) }

    fun updateItem(key: String, transform: (EditableItem) -> EditableItem) = updateDraft { d ->
        d.copy(items = d.items.map { if (it.key == key) transform(it) else it })
    }

    fun addItem() = updateDraft { it.copy(items = it.items + EditableItem()) }

    fun removeItem(key: String) = updateDraft { d -> d.copy(items = d.items.filter { it.key != key }) }

    fun saveDraft(onDone: () -> Unit) {
        val d = _draft.value ?: return
        val items = d.items.filter { it.name.isNotBlank() || it.calories.isNotBlank() }.map { it.toFoodItem() }
        val entry = MealEntry(
            id = d.id,
            date = d.date,
            timestamp = d.existingTimestamp ?: System.currentTimeMillis(),
            title = d.title.trim().ifEmpty { items.firstOrNull()?.name ?: d.mealType.label },
            mealType = d.mealType,
            items = items,
            photoPath = d.photoPath,
            aiNotes = d.notes,
        )
        viewModelScope.launch {
            repo.upsert(entry)
            _draft.value = null
            onDone()
        }
    }

    fun discardDraft() {
        analysisJob?.cancel()
        val d = _draft.value
        // Delete a photo that was taken for a brand-new entry that is now discarded.
        if (d != null && d.existingTimestamp == null) {
            d.photoPath?.let { p -> viewModelScope.launch(Dispatchers.IO) { runCatching { java.io.File(p).delete() } } }
        }
        _draft.value = null
    }

    fun deleteMeal(id: String) = viewModelScope.launch { repo.delete(id) }
}

fun NutritionInfo.toEditable() = EditableItem(
    name = name,
    portion = serving,
    calories = calories.toString(),
    protein = proteinG.fmt(),
    carbs = carbsG.fmt(),
    fat = fatG.fmt(),
)

fun defaultMealType(time: LocalTime = LocalTime.now()): MealType = when (time.hour) {
    in 4..10 -> MealType.BREAKFAST
    in 11..15 -> MealType.LUNCH
    in 17..21 -> MealType.DINNER
    else -> MealType.SNACK
}

fun Double.fmt(): String =
    if (this % 1.0 == 0.0) this.toInt().toString() else String.format(java.util.Locale.US, "%.1f", this)
