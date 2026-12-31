package io.github.arukoufx.vidalipe.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MenuTest {
    private val target = Fixtures.target

    private fun days(preferences: FoodPreferences = FoodPreferences(), rotation: Int = 0, t: EnergyTarget = target) =
        (MenuPlanner.plan(t, preferences, rotation) as MenuResult.Ready).days

    @Test fun `siete dias con cuatro comidas, sin saltear ninguna`() {
        val days = days()
        assertEquals(7, days.size)
        days.forEach { day ->
            assertEquals(MealType.entries, day.meals.map { it.type })
            assertTrue(day.meals.all { it.portions.isNotEmpty() })
        }
    }

    @Test fun `nunca usa un alimento rechazado, aunque este aceptado`() {
        val rejected = setOf(Food.CHICKEN, Food.TOMATO, Food.OATS, Food.WHITE_RICE)
        val used = (0..20).flatMap { days(FoodPreferences(accepted = rejected, rejected = rejected), it) }
            .flatMap { it.portions }.map { it.food }.toSet()
        assertTrue(used.intersect(rejected).isEmpty())
    }

    @Test fun `respeta cada restriccion y todas las combinaciones de dos`() {
        for (a in Restriction.entries) for (b in Restriction.entries) for (rotation in 0..6) {
            val preferences = FoodPreferences(restrictions = setOf(a, b))
            val excluded = a.excludedTags + b.excludedTags
            days(preferences, rotation).flatMap { it.portions }.forEach {
                assertTrue("$a $b ${it.food}", it.food.tags.intersect(excluded).isEmpty())
            }
        }
    }

    @Test fun `una dieta vegana no contiene productos animales`() {
        val animal = setOf(
            Food.CHICKEN, Food.BEEF, Food.PORK, Food.WHITE_FISH, Food.CANNED_TUNA, Food.CANNED_SARDINES,
            Food.EGGS, Food.MILK, Food.YOGURT, Food.FRESH_CHEESE,
        )
        val foods = days(FoodPreferences(restrictions = setOf(Restriction.VEGAN))).flatMap { it.portions }.map { it.food }
        assertTrue(foods.intersect(animal).isEmpty())
    }

    @Test fun `los alimentos aceptados aparecen mas`() {
        fun count(p: FoodPreferences) = days(p).flatMap { it.portions }.count { it.food == Food.LENTILS }
        assertTrue(count(FoodPreferences(accepted = setOf(Food.LENTILS))) > count(FoodPreferences()))
    }

    @Test fun `la rotacion cambia el menu y es repetible`() {
        assertEquals(days(rotation = 3), days(rotation = 3))
        assertNotEquals(days(rotation = 3), days(rotation = 4))
    }

    @Test fun `no repite el plato principal en el dia ni en dias seguidos`() {
        val mains = days().map { day -> day.portions.map { it.food }.filter { it.role == FoodRole.PROTEIN } }
        mains.forEach { assertEquals(it.size, it.toSet().size) }
        mains.zipWithNext().forEach { (a, b) -> assertTrue(a.intersect(b.toSet()).isEmpty()) }
    }

    @Test fun `con pocos alimentos avisa y no arma un menu pobre`() {
        val noFruit = FoodPreferences(rejected = Food.entries.filter { it.role == FoodRole.FRUIT }.toSet())
        assertEquals(MenuResult.NotEnoughFoods(setOf(FoodRole.FRUIT)), MenuPlanner.plan(target, noFruit, 0))
    }

    @Test fun `ningun dia queda por debajo del piso`() {
        for (sex in Sex.entries) for (age in listOf(18, 40, 70, 95)) for (height in listOf(145, 165, 190))
            for (weight in listOf(40, 60, 90, 130, 200, 300)) for (goal in Goal.entries) for (rotation in 0..3) {
                val person = Person(age, sex, height.toDouble(), weight.toDouble(), ActivityLevel.LIGHT, emptySet())
                val t = ResultsEngine.evaluate(person, goal = goal).ready().target
                val result = MenuPlanner.plan(t, FoodPreferences(), rotation)
                if (result is MenuResult.Ready) result.days.forEach {
                    assertTrue("$person ${it.kcal} < ${t.floorKcal}", it.kcal >= t.floorKcal)
                }
            }
    }

    @Test fun `en perfiles habituales la energia queda cerca de la orientativa`() {
        for (kcal in listOf(1500, 1800, 2000, 2400, 2700)) for (rotation in 0..6) {
            days(rotation = rotation, t = EnergyTarget(Goal.MAINTAIN, kcal, 1200)).forEach {
                assertTrue("$kcal -> ${it.kcal}", abs(it.kcal - kcal) <= kcal * 0.10)
            }
        }
    }

    @Test fun `frutas y verduras suman al menos 400 gramos`() {
        for (rotation in 0..10) days(rotation = rotation).forEach { day ->
            val grams = day.portions.filter { it.food.role == FoodRole.FRUIT || it.food.role == FoodRole.VEGETABLE }.sumOf { it.grams }
            assertTrue(grams >= 400)
        }
    }

    @Test fun `la lista de compras suma lo mismo que el menu y da el motivo`() {
        val preferences = FoodPreferences(accepted = setOf(Food.LENTILS))
        val days = days(preferences)
        val list = ShoppingList.from(days, preferences)
        assertEquals(days.flatMap { it.portions }.sumOf { it.grams }, list.sumOf { it.totalGrams })
        assertEquals(list.size, list.map { it.food }.toSet().size)
        assertTrue(list.all { it.uses.isNotEmpty() })
        assertTrue(list.single { it.food == Food.LENTILS }.isAccepted)
    }

    @Test fun `la lista de compras es corta`() {
        for (rotation in 0..20) {
            val count = ShoppingList.from(days(rotation = rotation), FoodPreferences()).size
            assertTrue("$count productos", count <= 26)
        }
    }

    @Test fun `con el paso de las semanas aparecen todos los alimentos permitidos`() {
        val used = (0..60).flatMap { days(rotation = it) }.flatMap { it.portions }.map { it.food }.toSet()
        assertEquals(Food.entries.toSet(), used)
    }

    @Test fun `la harina con gluten y los frutos secos estan etiquetados`() {
        listOf(Food.OATS, Food.WHOLE_BREAD, Food.WHITE_BREAD, Food.PASTA, Food.WHOLE_PASTA).forEach { assertTrue(FoodTag.GLUTEN in it.tags) }
        listOf(Food.ALMONDS, Food.WALNUTS, Food.PEANUTS).forEach { assertTrue(FoodTag.NUTS in it.tags) }
        listOf(Food.MILK, Food.YOGURT, Food.FRESH_CHEESE).forEach { assertTrue(FoodTag.DAIRY in it.tags) }
    }
}
