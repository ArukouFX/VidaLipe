package io.github.arukoufx.vidalipe.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnPlanTest {
    private fun slot(day: Int, meal: MealType) = MealSlot(day, meal)

    @Test fun `ordena un plan por dia y comida`() {
        val plan = PlanText.parse(
            """
            LUNES
            Desayuno: avena con banana
            Almuerzo:
            - 1 pechuga de pollo
            - Ensalada: tomate y lechuga
            Miércoles - Cena: sopa de verduras
            """.trimIndent(),
        )
        assertEquals(
            mapOf(
                slot(0, MealType.BREAKFAST) to "avena con banana",
                slot(0, MealType.LUNCH) to "1 pechuga de pollo\nEnsalada: tomate y lechuga",
                slot(2, MealType.DINNER) to "sopa de verduras",
            ),
            plan.meals,
        )
        assertTrue(plan.unplaced.isEmpty())
    }

    @Test fun `sin dias vale para toda la semana`() {
        val plan = PlanText.parse("Desayuno: yogur\nCena: tortilla")
        assertEquals(14, plan.meals.size)
        assertEquals("tortilla", plan.meals[slot(6, MealType.DINNER)])
    }

    @Test fun `entiende rangos y varios dias`() {
        fun days(title: String) = PlanText.parse("$title:\nCena: sopa").meals.keys.map { it.day }.toSet()
        assertEquals(setOf(0, 1, 2, 3, 4), days("Lunes a viernes"))
        assertEquals(setOf(5, 6, 0), days("Sábado a lunes"))
        assertEquals(setOf(1, 3), days("Martes y jueves"))
        assertEquals(setOf(5, 6), days("Sábados y domingos"))
        assertEquals(setOf(2), days("Día 3"))
        assertEquals(setOf(0), days("Segunda-feira"))
    }

    @Test fun `las colaciones quedan con su nombre y lo que no tiene comida se informa`() {
        val plan = PlanText.parse("Plan de Ana Ejemplo\nLunes\nDesayuno: té\nMedia mañana: una fruta\nTomar agua\nMartes\nCaminar")
        assertEquals("té\nMedia mañana: una fruta\nTomar agua", plan.meals[slot(0, MealType.BREAKFAST)])
        assertEquals(listOf("Plan de Ana Ejemplo", "Caminar"), plan.unplaced)
        assertTrue(PlanText.parse("").meals.isEmpty())
    }

    @Test fun `una frase con el nombre de una comida no es un titulo`() {
        assertEquals("Cena liviana con sopa", PlanText.parse("Cena\nCena liviana con sopa").meals[slot(0, MealType.DINNER)])
    }

    @Test fun `la cantidad queda junto a su producto`() {
        assertEquals(
            listOf("Harina, 1,5 kg", "Tomates, 8", "Jugo, 2,5 L", "Café, 3 paquetes"),
            ShoppingText.items("Harina, 1,5 kg\nTomates, 8\nJugo, 2,5 L\nCafé, 3 paquetes"),
        )
        assertEquals(listOf("Harina, 1 kg", "2 limones", "sal"), ShoppingText.items("Harina, 1 kg, 2 limones, sal"))
    }

    @Test fun `separa las compras y no repite`() {
        assertEquals(
            listOf("Leche", "1,5 kg de papas", "Pan", "Arroz"),
            ShoppingText.items("- Leche\n1. 1,5 kg de papas, Pan; pan\n\n[ ] Arroz\nhuevos", existing = listOf("Huevos")),
        )
        assertTrue(ShoppingText.items(" , \n;").isEmpty())
        assertEquals(listOf("2 huevos"), ShoppingText.items("2 huevos"))
    }
}
