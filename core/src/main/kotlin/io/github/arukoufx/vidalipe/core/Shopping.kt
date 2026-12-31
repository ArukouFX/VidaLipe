package io.github.arukoufx.vidalipe.core

/** Un producto y el motivo por el que está en la lista. */
data class ShoppingItem(
    val food: Food,
    val totalGrams: Int,
    val uses: List<Use>,
    val isAccepted: Boolean,
) {
    data class Use(val dayIndex: Int, val meal: MealType)

    val units: Int? get() = food.unitGrams?.let { (totalGrams + it - 1) / it }
}

object ShoppingList {
    /** Suma exactamente lo que piden los menús. No agrega productos por su cuenta. */
    fun from(days: List<DayMenu>, preferences: FoodPreferences): List<ShoppingItem> {
        val rows = days.flatMap { day ->
            day.meals.flatMap { meal -> meal.portions.map { Triple(it, day.dayIndex, meal.type) } }
        }
        return rows.groupBy { it.first.food }
            .map { (food, items) ->
                ShoppingItem(
                    food = food,
                    totalGrams = items.sumOf { it.first.grams },
                    uses = items.map { ShoppingItem.Use(it.second, it.third) }.distinct(),
                    isAccepted = food in preferences.accepted,
                )
            }
            .sortedBy { it.food.ordinal }
    }
}
