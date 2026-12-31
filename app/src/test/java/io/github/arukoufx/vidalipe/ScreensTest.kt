package io.github.arukoufx.vidalipe

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import io.github.arukoufx.vidalipe.core.Candidate
import io.github.arukoufx.vidalipe.core.Exercise
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.core.Sex
import io.github.arukoufx.vidalipe.data.ExercisePlanEntity
import io.github.arukoufx.vidalipe.data.MeasurementEntity
import io.github.arukoufx.vidalipe.data.ProfileEntity
import io.github.arukoufx.vidalipe.ui.ExerciseFigure
import io.github.arukoufx.vidalipe.ui.ExercisePlanScreen
import io.github.arukoufx.vidalipe.ui.VidaTheme
import io.github.arukoufx.vidalipe.ui.readableTexts
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Recorre la app con un perfil inventado, en el tamaño del Galaxy A12 (720 x 1600).
 * Las imágenes quedan en app/build/capturas.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es-w360dp-h800dp-xhdpi")
class ScreensTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun wait(text: String) = try {
        rule.waitUntil(5_000) { rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }
    } catch (e: ComposeTimeoutException) {
        shot("error")
        throw AssertionError("No apareció: $text", e)
    }

    private fun tap(text: String) {
        wait(text)
        val node = rule.onAllNodes(hasText(text)).onFirst()
        // Los diálogos no se desplazan.
        runCatching { node.performScrollTo() }
        node.performClick()
        rule.waitForIdle()
    }

    private fun type(label: String, value: String) =
        rule.onNodeWithText(label).performScrollTo().performTextInput(value)

    private fun shot(name: String) {
        rule.waitForIdle()
        val folder = File("build/capturas").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use {
            rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun enter(age: String = "40") {
        wait("Empezar")
        shot("01-bienvenida")
        tap("Empezar")
        type("Edad (años)", age)
        type("Altura (cm)", "160")
        type("Peso (kg)", "70")
        tap("Femenino")
        shot("02-datos")
        tap("Continuar")
        wait("Preguntas de seguridad")
    }

    @Test fun `recorrido completo`() {
        enter()
        tap("Guardar")
        wait("Marca al menos una opción.")
        shot("03-seguridad")
        tap("Ninguna de estas")
        tap("Guardar")
        wait("Agregar medición")
        shot("04-inicio")

        tap("Progreso")
        tap("Mis resultados")
        wait("27,3")
        shot("05-resultados")
        rule.onAllNodesWithText("Ver más").onFirst().performScrollTo().performClick()
        wait("Fuente:")
        shot("05b-resultados-detalle")
        tap("Volver")
        tap("Comidas")
        wait("Desayuno")
        shot("06-menu")
        rule.onAllNodesWithText("Cómo prepararla")[1].performScrollTo().performClick()
        wait("1. ")
        rule.onAllNodes(hasText("2. ", substring = true)).onFirst().performScrollTo()
        shot("06b-preparacion")
        rule.onAllNodesWithText("Cambiar esta comida")[1].performScrollTo().performClick()
        wait("La comida cambió")
        tap("Cerrar")
        tap("Volver")
        tap("Compras")
        wait("comprados")
        shot("07-compras")
        tap("Volver")

        tap("Agregar medición")
        type("Peso (kg)", "69,2")
        type("Cintura (cm)", "80")
        shot("08-medicion")
        tap("Escribir los números")
        tap("Más datos del informe")
        rule.onAllNodes(hasText("Masa magra, tronco (kg)")).onFirst().performScrollTo()
        shot("08b-medicion-datos")
        tap("Guardar")
        wait("Listo. Quedó guardado")
        tap("Cerrar")

        tap("Progreso")
        shot("09-seguimiento")
        tap("69,2\u00A0kg")
        wait("Cambio desde")
        shot("10-peso")
        tap("Volver")
        tap("Ejercicio")
        shot("11-ejercicio")
        tap("Plan de ejercicio")
        tap("Continuar")
        wait("Marca al menos una opción.")
        shot("17-plan-preguntas")
        tap("Me mareo, pierdo el equilibrio o me desmayé en el último año")
        tap("Continuar")
        wait("Cuando te autorice")
        tap("Responder de nuevo")
        tap("Ninguna de estas")
        tap("Continuar")
        wait("Por qué este plan")
        shot("17b-plan")
        tap("Sentado")
        wait("en silla")
        shot("17c-plan-sentado")
        tap("De pie")
        tap("Volver")
        tap("Volver")
        tap("Fotos")
        wait("Son opcionales")
        tap("Volver")

        tap("Hoy")
        wait("0 de 1,6 litros")
        tap("Anotar un vaso (250 ml)")
        tap("Anotar un vaso (250 ml)")
        wait("0,5 de 1,6 litros")
        tap("Quitar un vaso")
        wait("0,25 de 1,6 litros")
        shot("04b-inicio-agua")
        tap("Próximo aviso")
        wait("1,6 litros")
        shot("12-agua")
        rule.onAllNodes(hasText("Me despierto a las", substring = true)).onFirst().performScrollTo()
        shot("12b-agua-sueno")
        tap("Volver")
        tap("Sueño")
        wait("Todavía no hay noches")
        shot("13-sueno")
        tap("Volver")
        tap("Perfil")
        shot("14-perfil")
        tap("Resumen en PDF")
        wait("Compartir PDF")
        shot("18-resumen")
        tap("Volver")
        tap("Colores")
        tap("Suaves")
        tap("Volver")
        tap("Volver")
        shot("15-inicio-suave")
    }

    @Test fun `con enfermedad renal no hay metas, menu ni cantidad de agua`() {
        enter()
        tap("Enfermedad renal")
        tap("Guardar")
        tap("Progreso")
        tap("Mis resultados")
        wait("Consulta con un profesional")
        rule.onNodeWithText("kcal", substring = true).assertDoesNotExist()
        shot("20-derivacion")
        tap("Volver")
        tap("Comidas")
        wait("Consulta con un profesional")
        tap("Volver")
        tap("Hoy")
        shot("21-hoy-sin-meta")
        wait("0\u00A0litros")
        tap("Próximo aviso")
        wait("la app no sugiere una cantidad")
        rule.onNodeWithText("Usar esta cantidad").assertDoesNotExist()
    }

    @Test fun `una persona menor no recibe resultados ni fotos de cuerpo`() {
        enter(age = "16")
        tap("Ninguna de estas")
        tap("Guardar")
        tap("Progreso")
        tap("Mis resultados")
        wait("Antes de los 18 años")
        tap("Progreso")
        tap("Fotos")
        wait("esta sección no está disponible")
        rule.onNodeWithText("Tomar foto").assertDoesNotExist()
    }

    @Test
    @Config(fontScale = 1.6f)
    fun `con letra muy grande`() {
        enter()
        tap("Ninguna de estas")
        tap("Guardar")
        wait("Agregar medición")
        shot("30-letra-grande-inicio")
        tap("Progreso")
        shot("33-letra-grande-progreso")
        tap("Mis resultados")
        wait("27,3")
        shot("31-letra-grande-resultados")
        tap("Comidas")
        wait("Desayuno")
        shot("32-letra-grande-menu")
        tap("Cargar mi plan de comida")
        type("Texto del plan", "Desayuno: avena")
        tap("Ordenar por día y comida")
        shot("34-letra-grande-mi-plan")
        tap("Guardar y usar mi plan")
        wait("Sugerido")
        shot("35-letra-grande-plan-guardado")
        tap("Compras")
        shot("36-letra-grande-compras")
    }

    @Test fun `lee la pagina sin los botones de navegacion`() {
        enter()
        tap("Ninguna de estas")
        tap("Guardar")
        wait("Agregar medición")
        val root = rule.onRoot(useUnmergedTree = true).fetchSemanticsNode()
        val texts = readableTexts(root)
        assertEquals("Hoy", texts.first())
        assertTrue("$texts", "Agua" in texts && "Agregar medición" in texts)
        assertTrue("$texts", texts.none { it == "Compras" || it == "Escuchar" })
    }

    /** Todos los dibujos y sus pasos en una sola imagen, para revisarlos a la vista. */
    @Test
    @Config(qualifiers = "es-w360dp-h2600dp-xhdpi")
    fun `ejercicios dibujados`() {
        rule.activity.setContent {
            VidaTheme(softColors = false) {
                Surface {
                    Column {
                        Exercise.entries.chunked(2).forEach { row -> Row { row.forEach { ExerciseFigure(it) } } }
                    }
                }
            }
        }
        shot("50-ejercicios")
    }

    @Test fun `el agua en litros no deja un porcentaje vacio y se pide la cintura`() {
        enter()
        tap("Ninguna de estas")
        tap("Guardar")
        tap("Agregar medición")
        val viewModel = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        viewModel.ocr.value = OcrState.Done(
            mapOf(Field.WEIGHT_KG to Candidate(70.4), Field.BODY_WATER_L to Candidate(35.6), Field.WAIST_HIP_RATIO to Candidate(0.88)),
        )
        wait("Falta tu cintura")
        shot("08c-informe-leido")
        rule.onNodeWithText("Agua corporal (litros)").performScrollTo()
        rule.onNodeWithText("35,6").assertExists()
        rule.onNodeWithText("Agua corporal (%)").assertDoesNotExist()
        rule.onNodeWithText("Proteínas (kg)").performScrollTo()
        assertTrue(rule.onAllNodesWithText("No se pudo leer en la foto. Si está en tu informe, escríbelo.").fetchSemanticsNodes().size > 10)
        shot("08d-informe-agua")
        tap("Comparé los números con mi informe")
        tap("Guardar")
        tap("Cerrar")
        tap("Progreso")
        tap("Mis resultados")
        wait("35,6\u00A0litros")
        rule.onNodeWithText("35,6\u00A0litros").performScrollTo()
        shot("08e-resultado-agua")
    }

    @Test fun `una persona con dieta indicada carga su plan y sus compras`() {
        enter()
        tap("Enfermedad renal")
        tap("Guardar")
        tap("Comidas")
        wait("Consulta con un profesional")
        tap("Cargar mi plan de comida")
        type("Texto del plan", "Plan de ejemplo\nDesayuno: avena y fruta\nAlmuerzo: pollo, arroz\nCena: sopa")
        tap("Ordenar por día y comida")
        wait("Plan de ejemplo")
        shot("60-plan-propio-cargar")
        tap("Guardar y usar mi plan")
        tap("Cerrar")
        wait("avena y fruta")
        shot("61-plan-propio")
        tap("Compras")
        tap("Traer lo escrito en mi plan")
        tap("Agregar a la lista")
        wait("4 comprados")
        tap("pollo")
        wait("1 de 4 comprados")
        shot("62-mis-compras")
        tap("Hoy")
        wait("Próxima comida")
        shot("63-hoy-plan-propio")
    }

    /** Un martes, con caminata y fuerza, para que la prueba no dependa del día en que se ejecuta. */
    private fun planOnTuesday(name: String, seated: Boolean) {
        val tuesday = 20_459L
        val profile = ProfileEntity(
            recordedAge = 40, recordedAgeDay = tuesday, sex = Sex.FEMALE, heightCm = 160.0, conditions = emptySet(),
        )
        val stored = Stored(
            profile,
            listOf(MeasurementEntity(epochDay = tuesday, weightKg = 70.0)),
            exercise = ExercisePlanEntity(cleared = true, seated = seated, startDay = tuesday),
        )
        val viewModel = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        rule.activity.setContent {
            VidaTheme(softColors = false) {
                Surface { ExercisePlanScreen(AppState.from(stored, tuesday), viewModel) {} }
            }
        }
        repeat(rule.onAllNodesWithText("Cómo se hace").fetchSemanticsNodes().size) { tap("Cómo se hace") }
        wait("Fuerza")
        shot(name)
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp-xhdpi")
    fun `plan del dia de pie`() = planOnTuesday("51-plan-de-pie", seated = false)

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp-xhdpi")
    fun `plan del dia sentado`() = planOnTuesday("52-plan-sentado", seated = true)
}
