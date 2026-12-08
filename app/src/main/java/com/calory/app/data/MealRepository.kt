package com.calory.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Stores all meals as a single JSON file in app-private storage.
 * A food log stays small (a few thousand entries at most), so this is simple and robust.
 */
class MealRepository(context: Context) {
    private val file = File(context.filesDir, "meals.json")
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }
    private val mutex = Mutex()

    private val _meals = MutableStateFlow<List<MealEntry>>(emptyList())
    val meals: StateFlow<List<MealEntry>> = _meals.asStateFlow()

    suspend fun load() = withContext(Dispatchers.IO) {
        mutex.withLock {
            _meals.value = if (file.exists()) {
                runCatching { json.decodeFromString<List<MealEntry>>(file.readText()) }
                    .getOrDefault(emptyList())
            } else emptyList()
        }
    }

    suspend fun upsert(entry: MealEntry) = update { list ->
        val idx = list.indexOfFirst { it.id == entry.id }
        if (idx >= 0) list.toMutableList().also { it[idx] = entry } else list + entry
    }

    suspend fun delete(id: String) = update { list ->
        list.filter { it.id != id }.also { _ ->
            list.firstOrNull { it.id == id }?.photoPath?.let { runCatching { File(it).delete() } }
        }
    }

    private suspend fun update(transform: (List<MealEntry>) -> List<MealEntry>) =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val updated = transform(_meals.value).sortedByDescending { it.timestamp }
                val tmp = File(file.parentFile, "meals.json.tmp")
                tmp.writeText(json.encodeToString(updated))
                tmp.renameTo(file)
                _meals.value = updated
            }
        }
}
