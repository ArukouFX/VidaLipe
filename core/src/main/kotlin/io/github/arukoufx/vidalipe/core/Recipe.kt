package io.github.arukoufx.vidalipe.core

/** Un paso de preparación. Cada uno tiene un texto fijo en la app, sin ingredientes nuevos. */
enum class RecipeStep {
    /** Remojo de 5 horas y hervor fuerte de 10 minutos. Fuente: [Source.HEALTH_CANADA_LEGUMES]. */
    DRY_BEANS,
    LENTILS,

    /** Pelar, trozar, remojar y hervir. Fuente: [Source.CFS_CASSAVA]. */
    CASSAVA,
    BOIL_GRAIN, POLENTA, BOIL_ROOTS, OATS, CORN_DOUGH, WARM_BREAD,

    /** Centro a 74 °C. Fuente: [Source.FOOD_SAFETY]. */
    POULTRY,

    /** Centro a 63 °C y 3 minutos de reposo. Fuente: [Source.FOOD_SAFETY]. */
    RED_MEAT,
    FISH, EGGS, CANNED_FISH, TOFU,
    RAW_VEGETABLES, COOKED_VEGETABLES, FRUIT, SERVE, OIL,
}

data class PreparationStep(val step: RecipeStep, val foods: List<Food>)

/** Pasos cortos para una comida del menú. Primero lo que más tarda. */
object Recipes {
    private val rawMeats = setOf(RecipeStep.POULTRY, RecipeStep.RED_MEAT, RecipeStep.FISH, RecipeStep.EGGS)

    fun steps(meal: Meal): List<PreparationStep> =
        meal.portions.map { it.food }.distinct().groupBy(::stepFor).toSortedMap().map { (step, foods) -> PreparationStep(step, foods) }

    /** Con alimentos crudos de origen animal se muestra el aviso de higiene. */
    fun needsHygieneNotice(steps: List<PreparationStep>): Boolean = steps.any { it.step in rawMeats }

    fun sources(steps: List<PreparationStep>): List<Source> = steps.mapNotNull {
        when (it.step) {
            RecipeStep.DRY_BEANS -> Source.HEALTH_CANADA_LEGUMES
            RecipeStep.CASSAVA -> Source.CFS_CASSAVA
            in rawMeats -> Source.FOOD_SAFETY
            else -> null
        }
    }.distinct()

    fun stepFor(food: Food): RecipeStep = when (food) {
        Food.CHICKPEAS, Food.BLACK_BEANS, Food.RED_BEANS, Food.WHITE_BEANS -> RecipeStep.DRY_BEANS
        Food.LENTILS -> RecipeStep.LENTILS
        Food.CASSAVA -> RecipeStep.CASSAVA
        Food.WHITE_RICE, Food.BROWN_RICE, Food.PASTA, Food.WHOLE_PASTA, Food.QUINOA -> RecipeStep.BOIL_GRAIN
        Food.POLENTA -> RecipeStep.POLENTA
        Food.POTATO, Food.SWEET_POTATO -> RecipeStep.BOIL_ROOTS
        Food.OATS -> RecipeStep.OATS
        Food.CORN_FLOUR -> RecipeStep.CORN_DOUGH
        Food.WHOLE_BREAD, Food.WHITE_BREAD, Food.CORN_TORTILLA -> RecipeStep.WARM_BREAD
        Food.CHICKEN -> RecipeStep.POULTRY
        Food.BEEF, Food.PORK -> RecipeStep.RED_MEAT
        Food.WHITE_FISH -> RecipeStep.FISH
        Food.EGGS -> RecipeStep.EGGS
        Food.CANNED_TUNA, Food.CANNED_SARDINES -> RecipeStep.CANNED_FISH
        Food.TOFU -> RecipeStep.TOFU
        Food.TOMATO, Food.LETTUCE, Food.CARROT, Food.CABBAGE, Food.CUCUMBER, Food.BELL_PEPPER -> RecipeStep.RAW_VEGETABLES
        Food.ZUCCHINI, Food.PUMPKIN, Food.BROCCOLI, Food.SPINACH, Food.GREEN_BEANS, Food.EGGPLANT -> RecipeStep.COOKED_VEGETABLES
        Food.APPLE, Food.BANANA, Food.ORANGE, Food.PEAR, Food.MANDARIN, Food.PAPAYA, Food.MANGO, Food.STRAWBERRIES,
        Food.PINEAPPLE, Food.PEACH, Food.KIWI,
        -> RecipeStep.FRUIT
        Food.MILK, Food.YOGURT, Food.FRESH_CHEESE, Food.SOY_DRINK, Food.AVOCADO,
        Food.ALMONDS, Food.WALNUTS, Food.PEANUTS, Food.SUNFLOWER_SEEDS, Food.PUMPKIN_SEEDS,
        -> RecipeStep.SERVE
        Food.OLIVE_OIL, Food.SUNFLOWER_OIL -> RecipeStep.OIL
    }
}
