package com.calory.app.data

import kotlinx.serialization.Serializable

/** One food item inside a logged meal. Values are per the portion described. */
@Serializable
data class FoodItem(
    val name: String,
    val portion: String = "",
    val calories: Int = 0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
)

/** A logged meal: one photo (optional) with one or more food items. */
@Serializable
data class MealEntry(
    val id: String,
    /** Local date as ISO yyyy-MM-dd, used for grouping by day. */
    val date: String,
    /** Epoch millis when the meal was logged. */
    val timestamp: Long,
    val title: String,
    val mealType: MealType = MealType.SNACK,
    val items: List<FoodItem> = emptyList(),
    /** Absolute path of the saved photo inside app storage, if any. */
    val photoPath: String? = null,
    val aiNotes: String? = null,
) {
    val calories: Int get() = items.sumOf { it.calories }
    val proteinG: Double get() = items.sumOf { it.proteinG }
    val carbsG: Double get() = items.sumOf { it.carbsG }
    val fatG: Double get() = items.sumOf { it.fatG }
}

@Serializable
enum class MealType(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack"),
}

data class DayTotals(
    val date: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val mealCount: Int,
)

fun List<MealEntry>.totals(date: String) = DayTotals(
    date = date,
    calories = sumOf { it.calories },
    proteinG = sumOf { it.proteinG },
    carbsG = sumOf { it.carbsG },
    fatG = sumOf { it.fatG },
    mealCount = size,
)
