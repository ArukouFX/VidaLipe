package io.github.arukoufx.vidalipe.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Personas inventadas. */
class PlanAndRecipeTest {
    private fun person(age: Int = 40, conditions: Set<Condition>? = emptySet()) =
        Person(age, Sex.FEMALE, 160.0, 70.0, null, conditions)

    private fun plan(p: Person = person(), cleared: Boolean = true, seated: Boolean = false, minutes: Int = 30) =
        ExercisePlanner.plan(p, cleared, seated, minutes)

    @Test fun `cualquier condicion, menor de edad o falta de respuestas deja sin plan`() {
        Condition.entries.forEach { assertNull("$it", plan(person(conditions = setOf(it)))) }
        assertNull(plan(person(conditions = null)))
        assertNull(plan(person(age = 17)))
        assertNotNull(plan(person(age = 18)))
    }

    @Test fun `una sola respuesta de riesgo deja sin plan`() {
        ExerciseRisk.entries.forEach { assertFalse("$it", ExercisePlanner.isCleared(setOf(it))) }
        assertTrue(ExercisePlanner.isCleared(emptySet()))
        assertNull(plan(cleared = false))
    }

    @Test fun `el plan completo llega a la referencia de la OMS`() {
        val adult = checkNotNull(plan())
        assertEquals(7, adult.days.size)
        assertEquals(150, adult.walkingMinutes)
        assertEquals(2, adult.daysWith(SessionType.STRENGTH))
        assertEquals(3, checkNotNull(plan(person(age = 65))).daysWith(SessionType.BALANCE))
        assertTrue("al menos un descanso", adult.days.any { it.isEmpty() })
    }

    @Test fun `la fuerza nunca cae en dias seguidos`() {
        val days = checkNotNull(plan()).days.map { day -> day.any { it.type == SessionType.STRENGTH } }
        assertTrue(days.zipWithNext().none { (a, b) -> a && b })
    }

    @Test fun `sentado solo usa ejercicios en silla`() {
        val types = checkNotNull(plan(person(age = 70), seated = true)).days.flatten().map { it.type }.toSet()
        assertEquals(setOf(SessionType.SEATED_MOVES, SessionType.SEATED_STRENGTH), types)
    }

    private val start = WorkoutTracking.weekStart(20_000)
    private fun week(n: Int, days: Int = 3) =
        (0 until days).map { Workout(start + n * 7 + it, WorkoutType.WALK, 10, Intensity.MODERATE) }

    private fun minutes(workouts: List<Workout>, week: Int, activity: ActivityLevel? = null) =
        ExercisePlanner.walkMinutes(activity, workouts, start, start + week * 7)

    @Test fun `empieza segun la actividad`() {
        assertEquals(10, minutes(emptyList(), 0))
        assertEquals(10, minutes(emptyList(), 0, ActivityLevel.LIGHT))
        assertEquals(20, minutes(emptyList(), 0, ActivityLevel.ACTIVE))
        assertEquals(30, minutes(emptyList(), 0, ActivityLevel.VIGOROUS))
    }

    @Test fun `sube 5 minutos cada dos semanas activas y nunca pasa de 30`() {
        assertEquals(10, minutes(week(0), 1))
        assertEquals(15, minutes(week(0) + week(1), 2))
        assertEquals(10, minutes(week(0, 2) + week(1, 2), 2))
        assertEquals(30, minutes((0 until 40).flatMap { week(it) }, 40))
        assertEquals(30, minutes((0 until 40).flatMap { week(it) }, 40, ActivityLevel.VIGOROUS))
    }

    @Test fun `despues de una pausa larga vuelve al comienzo`() {
        val before = (0..5).flatMap { week(it) }
        assertEquals(25, minutes(before, 6))
        assertEquals(10, minutes(before, 9))
        assertEquals("al retomar no salta al nivel anterior", 10, minutes(before + week(10), 11))
    }

    // Cambiar una comida

    private fun menu(swaps: Map<MealSlot, Int> = emptyMap(), p: FoodPreferences = FoodPreferences(), rotation: Int = 0) =
        (MenuPlanner.plan(Fixtures.target, p, rotation, swaps) as MenuResult.Ready).days

    private fun foods(day: DayMenu, type: MealType) = day.meals.first { it.type == type }.portions.map { it.food }

    @Test fun `cambia solo la comida pedida`() {
        for (day in 0..6) for (type in MealType.entries) {
            val base = menu()
            val changed = menu(mapOf(MealSlot(day, type) to 1))
            for (d in 0..6) for (t in MealType.entries) {
                if (d == day && t == type) assertNotEquals(foods(base[d], t), foods(changed[d], t))
                else assertEquals(foods(base[d], t), foods(changed[d], t))
            }
        }
    }

    @Test fun `la opcion nueva respeta rechazos, restricciones, grupos y piso de energia`() {
        val rejected = setOf(Food.CHICKEN, Food.WHITE_RICE, Food.APPLE)
        for (restriction in Restriction.entries) for (rotation in 0..3) for (times in 1..6) {
            val p = FoodPreferences(rejected = rejected, restrictions = setOf(restriction))
            val base = menu(p = p, rotation = rotation)
            val swaps = (0..6).flatMap { d -> MealType.entries.map { MealSlot(d, it) to times } }.toMap()
            menu(swaps, p, rotation).forEachIndexed { d, day ->
                assertTrue(day.portions.all { p.allows(it.food) })
                assertTrue(day.kcal >= Fixtures.target.floorKcal)
                MealType.entries.forEach { t ->
                    assertEquals(foods(base[d], t).map { it.role }, foods(day, t).map { it.role })
                    assertEquals(foods(day, t).size, foods(day, t).toSet().size)
                }
            }
        }
    }

    @Test fun `cambiar una comida suma pocos productos a la lista`() {
        val before = ShoppingList.from(menu(), FoodPreferences()).map { it.food }.toSet()
        for (day in 0..6) for (type in MealType.entries) for (times in 1..3) {
            val after = ShoppingList.from(menu(mapOf(MealSlot(day, type) to times)), FoodPreferences()).map { it.food }.toSet()
            assertTrue("$day $type $times ${after - before}", (after - before).size <= 2)
        }
    }

    // Preparación

    @Test fun `cada comida usa solo sus ingredientes, sin olvidar ninguno`() {
        for (rotation in 0..10) menu(rotation = rotation).flatMap { it.meals }.forEach { meal ->
            val steps = Recipes.steps(meal)
            assertEquals(meal.portions.map { it.food }.toSet(), steps.flatMap { it.foods }.toSet())
            assertTrue(steps.size in 1..5)
        }
    }

    @Test fun `los alimentos con riesgo tienen su coccion segura`() {
        assertEquals(RecipeStep.POULTRY, Recipes.stepFor(Food.CHICKEN))
        assertEquals(RecipeStep.CASSAVA, Recipes.stepFor(Food.CASSAVA))
        listOf(Food.RED_BEANS, Food.BLACK_BEANS, Food.WHITE_BEANS, Food.CHICKPEAS).forEach {
            assertEquals(RecipeStep.DRY_BEANS, Recipes.stepFor(it))
        }
        listOf(Food.CHICKEN, Food.BEEF, Food.PORK, Food.WHITE_FISH, Food.EGGS).forEach {
            val steps = listOf(PreparationStep(Recipes.stepFor(it), listOf(it)))
            assertTrue(Recipes.needsHygieneNotice(steps))
            assertEquals(listOf(Source.FOOD_SAFETY), Recipes.sources(steps))
        }
    }
}
