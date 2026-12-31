package io.github.arukoufx.vidalipe.core

/** Función del alimento dentro del menú. */
enum class FoodRole { GRAIN, STARCH, PROTEIN, DAIRY, VEGETABLE, FRUIT, FAT, SNACK }

/** Contenido relevante para restricciones. Ante la duda, el alimento lleva la etiqueta. */
enum class FoodTag { GLUTEN, DAIRY, EGG, FISH, MEAT, PORK, NUTS, SOY }

enum class Restriction(val excludedTags: Set<FoodTag>) {
    VEGETARIAN(setOf(FoodTag.MEAT, FoodTag.FISH)),
    VEGAN(setOf(FoodTag.MEAT, FoodTag.FISH, FoodTag.EGG, FoodTag.DAIRY)),
    NO_PORK(setOf(FoodTag.PORK)),
    NO_GLUTEN(setOf(FoodTag.GLUTEN)),
    NO_DAIRY(setOf(FoodTag.DAIRY)),
    NO_EGG(setOf(FoodTag.EGG)),
    NO_FISH(setOf(FoodTag.FISH)),
    NO_NUTS(setOf(FoodTag.NUTS)),
    NO_SOY(setOf(FoodTag.SOY)),
}

data class FoodPreferences(
    val accepted: Set<Food> = emptySet(),
    val rejected: Set<Food> = emptySet(),
    val restrictions: Set<Restriction> = emptySet(),
) {
    /** Lo rechazado y lo restringido nunca se usa, aunque también figure como aceptado. */
    fun allows(food: Food): Boolean =
        food !in rejected && restrictions.none { restriction -> food.tags.any { it in restriction.excludedTags } }
}
