package io.github.arukoufx.vidalipe.core

import kotlin.math.abs
import kotlin.math.roundToInt

enum class MealType { BREAKFAST, LUNCH, SNACK, DINNER }

data class Portion(val food: Food, val grams: Int) {
    val kcal: Double get() = food.kcalPer100 * grams / 100.0
    val proteinGrams: Double get() = food.proteinPer100 * grams / 100.0

    /** Cantidad de unidades, si el alimento se cuenta. */
    val units: Int? get() = food.unitGrams?.let { (grams.toDouble() / it).roundToInt() }
}

/** Una comida de un día de la semana: 0 es lunes. */
data class MealSlot(val day: Int, val meal: MealType)

data class Meal(val type: MealType, val portions: List<Portion>)

data class DayMenu(
    val dayIndex: Int,
    val meals: List<Meal>,
) {
    val portions: List<Portion> get() = meals.flatMap { it.portions }
    val kcal: Int get() = portions.sumOf { it.kcal }.roundToInt()
    val proteinGrams: Int get() = portions.sumOf { it.proteinGrams }.roundToInt()
}

sealed interface MenuResult {
    data class Ready(val days: List<DayMenu>) : MenuResult

    /** Quedan pocos alimentos permitidos: la app no arma un menú pobre, pide aceptar más opciones. */
    data class NotEnoughFoods(val missing: Set<FoodRole>) : MenuResult
}

/**
 * Arma menús por reparto fijo de grupos y rotación. No aprende ni predice.
 * Cada día tiene siempre cuatro comidas y nunca queda por debajo del piso de [EnergyTarget].
 */
object MenuPlanner {
    const val DAYS = 7

    private val pattern: Map<MealType, List<FoodRole>> = linkedMapOf(
        MealType.BREAKFAST to listOf(FoodRole.GRAIN, FoodRole.DAIRY, FoodRole.FRUIT),
        MealType.LUNCH to listOf(FoodRole.PROTEIN, FoodRole.STARCH, FoodRole.VEGETABLE, FoodRole.VEGETABLE, FoodRole.FAT),
        MealType.SNACK to listOf(FoodRole.FRUIT, FoodRole.SNACK),
        MealType.DINNER to listOf(FoodRole.PROTEIN, FoodRole.STARCH, FoodRole.VEGETABLE, FoodRole.VEGETABLE, FoodRole.FAT),
    )

    /** Reemplazos cuando un grupo queda sin alimentos permitidos. */
    private val fallback: Map<FoodRole, List<FoodRole>> = mapOf(
        FoodRole.GRAIN to listOf(FoodRole.STARCH),
        FoodRole.STARCH to listOf(FoodRole.GRAIN),
        FoodRole.DAIRY to listOf(FoodRole.SNACK, FoodRole.PROTEIN),
        FoodRole.SNACK to listOf(FoodRole.DAIRY, FoodRole.GRAIN),
        FoodRole.FAT to listOf(FoodRole.SNACK),
    )

    /** Cuánto puede crecer cada grupo para llegar a la energía orientativa. */
    private val maxScale: Map<FoodRole, Double> = mapOf(
        FoodRole.GRAIN to 2.5,
        FoodRole.STARCH to 2.5,
        FoodRole.PROTEIN to 1.5,
        FoodRole.DAIRY to 1.0,
        FoodRole.VEGETABLE to 1.0,
        FoodRole.FRUIT to 1.0,
        FoodRole.FAT to 2.0,
        FoodRole.SNACK to 2.0,
    )

    private const val MIN_SCALE = 0.7

    /** Alimentos distintos por semana en cada grupo. Mantiene la lista de compras corta y variada a la vez. */
    private val weeklyVariety: Map<FoodRole, Int> = mapOf(
        FoodRole.GRAIN to 2,
        FoodRole.STARCH to 3,
        FoodRole.PROTEIN to 6,
        FoodRole.DAIRY to 2,
        FoodRole.VEGETABLE to 7,
        FoodRole.FRUIT to 4,
        FoodRole.FAT to 1,
        FoodRole.SNACK to 1,
    )

    /**
     * [rotation] cambia el menú: el mismo número da siempre el mismo resultado.
     * [swaps] indica cuántas veces se pidió otra opción para una comida.
     */
    fun plan(target: EnergyTarget, preferences: FoodPreferences, rotation: Int, swaps: Map<MealSlot, Int> = emptyMap()): MenuResult {
        val missing = pattern.values.flatten().toSet().filter { role -> resolve(role, preferences) == null }.toSet()
        if (missing.isNotEmpty()) return MenuResult.NotEnoughFoods(missing)

        val picker = Picker(preferences, rotation)
        // Primero se arma la semana completa: cambiar una comida no mueve las de otros días.
        val week = (0 until DAYS).map {
            picker.startDay()
            pattern.map { (type, roles) ->
                type to roles.map { role -> picker.pick(checkNotNull(resolve(role, preferences))) }.distinct()
            }
        }
        val days = week.mapIndexed { day, base ->
            val chosen = base.toMutableList()
            chosen.indices.forEach { index ->
                val (type, foods) = chosen[index]
                val times = swaps[MealSlot(day, type)] ?: 0
                val others = chosen.filterIndexed { i, _ -> i != index }.flatMap { it.second }.toSet()
                if (times > 0) chosen[index] = type to foods.swapped(times, others, picker, preferences)
            }
            scale(day, chosen, target)
        }
        // Con muy pocos alimentos puede no alcanzarse el piso ni con las porciones máximas.
        if (days.any { it.kcal < target.floorKcal }) {
            return MenuResult.NotEnoughFoods(setOf(FoodRole.STARCH, FoodRole.PROTEIN))
        }
        return MenuResult.Ready(days)
    }

    /**
     * Otra opción para la misma comida, dentro de los mismos grupos. Prefiere lo que ya está en la lista
     * de compras de la semana; si no alcanza, usa otro alimento permitido.
     */
    private fun List<Food>.swapped(
        times: Int, others: Set<Food>, picker: Picker, preferences: FoodPreferences,
    ): List<Food> {
        val used = toMutableSet()
        var changed = false
        val result = map { food ->
            fun options(from: List<Food>) = from.filter { it != food && it !in used && it !in others }
            val options = options(picker.pool(food.role)).ifEmpty {
                // Aceite y semillas pueden quedar igual: cambian el plato menos que lo demás.
                if (food.role == FoodRole.FAT || food.role == FoodRole.SNACK) emptyList()
                else options(Food.entries.filter { it.role == food.role && preferences.allows(it) })
            }
            // Cada pedido avanza una opción y, al terminar, vuelve a la original.
            val next = (listOf(food) + options)[times % (options.size + 1)]
            changed = changed || next != food
            used += next
            next
        }
        return if (changed) result else this
    }

    private fun resolve(role: FoodRole, preferences: FoodPreferences): FoodRole? =
        (listOf(role) + fallback[role].orEmpty()).firstOrNull { candidate ->
            Food.entries.any { it.role == candidate && preferences.allows(it) }
        }

    private fun scale(day: Int, chosen: List<Pair<MealType, List<Food>>>, target: EnergyTarget): DayMenu {
        val options = generateSequence(MIN_SCALE) { it + 0.05 }.takeWhile { it <= 2.5 + 1e-9 }.map { factor ->
            DayMenu(
                dayIndex = day,
                meals = chosen.map { (type, foods) -> Meal(type, foods.map { portion(it, factor) }) },
            )
        }.toList()
        val safe = options.filter { it.kcal >= target.floorKcal }.ifEmpty { listOf(options.last()) }
        return safe.minBy { abs(it.kcal - target.kcal) }
    }

    private fun portion(food: Food, factor: Double): Portion {
        val limit = maxScale.getValue(food.role)
        val scaled = food.basePortionGrams * if (limit == 1.0) 1.0 else factor.coerceAtMost(limit)
        val step = food.unitGrams ?: 5
        return Portion(food, ((scaled / step).roundToInt() * step).coerceAtLeast(step))
    }

    /** Elige el alimento menos usado y evita repetir en el mismo día y en días seguidos. */
    private class Picker(private val preferences: FoodPreferences, private val rotation: Int) {
        private val uses = mutableMapOf<Food, Int>()
        private val pools = mutableMapOf<FoodRole, List<Food>>()
        private var today = mutableSetOf<Food>()
        private var yesterday = setOf<Food>()

        fun startDay() {
            yesterday = today
            today = mutableSetOf()
        }

        fun pool(role: FoodRole): List<Food> = pools.getOrPut(role) { weeklyPool(role) }

        fun pick(role: FoodRole): Food {
            val options = pool(role)
            val food = options.minWith(
                compareBy<Food> { it in today }
                    // Un alimento aceptado puede aparecer el triple que uno sin marcar.
                    .thenBy { uses.getOrDefault(it, 0) / (if (it in preferences.accepted) 3 else 1) }
                    .thenBy { it in yesterday }
                    .thenBy { it !in preferences.accepted }
                    .thenBy { options.indexOf(it) },
            )
            today += food
            uses.merge(food, 1, Int::plus)
            return food
        }

        /** Alimentos de esta semana: primero los aceptados. Cada semana empieza donde terminó la anterior. */
        private fun weeklyPool(role: FoodRole): List<Food> {
            val size = weeklyVariety.getValue(role)
            val (accepted, others) = Food.entries
                .filter { it.role == role && preferences.allows(it) }
                .partition { it in preferences.accepted }
            return (accepted.rotated(size) + others.rotated(size)).take(size)
        }

        private fun List<Food>.rotated(size: Int): List<Food> {
            if (isEmpty()) return this
            val start = (rotation.toLong() * size).mod(this.size)
            return drop(start) + take(start)
        }
    }
}
