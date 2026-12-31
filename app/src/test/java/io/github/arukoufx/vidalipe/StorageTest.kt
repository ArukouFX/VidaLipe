package io.github.arukoufx.vidalipe

import android.app.AlarmManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.arukoufx.vidalipe.core.ActivityLevel
import io.github.arukoufx.vidalipe.core.BlockReason
import io.github.arukoufx.vidalipe.core.Condition
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.core.Food
import io.github.arukoufx.vidalipe.core.Intensity
import io.github.arukoufx.vidalipe.core.MealSlot
import io.github.arukoufx.vidalipe.core.MealType
import io.github.arukoufx.vidalipe.core.MenuResult
import io.github.arukoufx.vidalipe.core.Restriction
import io.github.arukoufx.vidalipe.core.Results
import io.github.arukoufx.vidalipe.core.Sex
import io.github.arukoufx.vidalipe.core.WaterRules
import io.github.arukoufx.vidalipe.core.WorkoutType
import io.github.arukoufx.vidalipe.data.ExercisePlanEntity
import io.github.arukoufx.vidalipe.data.InvalidBackupException
import io.github.arukoufx.vidalipe.data.MeasurementEntity
import io.github.arukoufx.vidalipe.data.ProfileEntity
import io.github.arukoufx.vidalipe.data.ReminderEntity
import io.github.arukoufx.vidalipe.data.Repository
import io.github.arukoufx.vidalipe.data.ShoppingCustomEntity
import io.github.arukoufx.vidalipe.data.SleepEntity
import io.github.arukoufx.vidalipe.data.VidaDatabase
import io.github.arukoufx.vidalipe.data.WorkoutEntity
import io.github.arukoufx.vidalipe.reminders.Reminders
import java.io.File
import java.time.LocalDateTime
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

/** Todos los datos son inventados. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StorageTest {
    private val app = ApplicationProvider.getApplicationContext<VidaApp>()
    private val database = Room.inMemoryDatabaseBuilder(app, VidaDatabase::class.java).build()
    private val repository = Repository(app, database)
    private val dao = repository.dao
    private val profile = ProfileEntity(
        recordedAge = 40, recordedAgeDay = 20_000, sex = Sex.FEMALE, heightCm = 160.0,
        activity = ActivityLevel.ACTIVE, conditions = emptySet(), restrictions = setOf(Restriction.NO_NUTS),
    )

    @After fun close() = database.close()

    private fun fill() = runBlocking {
        dao.save(profile)
        dao.insert(MeasurementEntity(epochDay = 20_000, weightKg = 70.5, waistCm = 80.0, bodyFatPercent = 30.0,
            extras = mapOf(Field.PROTEIN_KG to 9.6, Field.LEAN_TRUNK_KG to 21.3)))
        repository.setPreference(Food.LENTILS, true)
        repository.setPreference(Food.PORK, false)
        dao.insert(WorkoutEntity(epochDay = 20_001, type = WorkoutType.WALK, minutes = 30, intensity = Intensity.MODERATE))
        dao.save(ShoppingCustomEntity(name = "Jabón"))
        repository.saveOwnPlan(mapOf(MealSlot(0, MealType.LUNCH) to "Guiso de lentejas\nFruta"))
        dao.save(SleepEntity(20_001, 23 * 60, 7 * 60))
        repository.saveReminders(ReminderEntity(waterEnabled = true, waterDailyMl = 1600, sleepReminderMinute = 540, asleepFrom = 30, asleepUntil = 510))
        dao.save(ExercisePlanEntity(cleared = true, seated = true, startDay = 20_000))
        repository.addWater(20_001, 250)
        repository.addWater(20_001, 250)
        val image = File(app.cacheDir, "prueba.jpg")
        image.outputStream().use { Bitmap.createBitmap(40, 60, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it) }
        repository.addPhoto(Uri.fromFile(image), 20_002)
    }

    private suspend fun everything() = listOf(
        dao.profile().first(),
        dao.measurements().first().map { it.copy(id = 0) },
        dao.foodPreferences().first().toSet(),
        dao.workouts().first().map { it.copy(id = 0) },
        dao.shoppingCustom().first().map { it.copy(id = 0) },
        dao.sleep().first(),
        dao.ownMeals().first(),
        dao.water().first(),
        dao.exercisePlan().first(),
        dao.reminders().first(),
        dao.photos().first().map { it.epochDay },
    )

    @Test fun `la copia conserva todos los datos y las fotos`() = runBlocking {
        fill()
        val before = everything()
        val file = File(app.cacheDir, "copia.zip")
        repository.export(Uri.fromFile(file))
        repository.deleteEverything()
        assertNull(dao.profile().first())
        assertTrue(repository.photos.names().isEmpty())

        repository.import(Uri.fromFile(file))
        assertEquals(before, everything())
        assertNotNull(repository.photos.load(dao.photos().first().single().fileName, 100))
    }

    @Test fun `una copia danada no cambia nada`() = runBlocking {
        fill()
        val before = everything()
        val photos = repository.photos.names()
        val broken = listOf(
            "no es un zip".toByteArray(),
            zip("datos.json" to "{}"),
            zip("datos.json" to "{\"version\":99}"),
            zip("datos.json" to VALID.replace("\"alturaCm\":160", "\"alturaCm\":16000")),
            zip("datos.json" to VALID.replace("FEMALE", "OTRO")),
            zip("datos.json" to VALID.replace("\"pesoKg\":70", "\"cinturaCm\":80")),
        )
        broken.forEach { bytes ->
            val file = File(app.cacheDir, "rota.zip").apply { writeBytes(bytes) }
            val error = runCatching { repository.import(Uri.fromFile(file)) }.exceptionOrNull()
            assertTrue("$error", error is InvalidBackupException)
        }
        assertEquals(before, everything())
        assertEquals(photos, repository.photos.names())

        val good = File(app.cacheDir, "buena.zip").apply { writeBytes(zip("datos.json" to VALID)) }
        repository.import(Uri.fromFile(good))
        assertEquals(40, dao.profile().first()?.recordedAge)
    }

    private fun zip(vararg entries: Pair<String, String>): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            entries.forEach { (name, text) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray())
            }
        }
        return out.toByteArray()
    }

    @Test fun `el estado une perfil, resultados, menu y compras`() {
        val stored = Stored(profile, listOf(MeasurementEntity(epochDay = 20_000, weightKg = 70.0)))
        val state = AppState.from(stored, 20_001)
        assertTrue(state.results is Results.Ready)
        assertEquals(7, (state.menu as MenuResult.Ready).days.size)
        assertTrue(state.shopping.isNotEmpty())
        assertTrue(state.shopping.none { it.food == Food.PEANUTS })
    }

    @Test fun `el agua anotada no baja de cero ni crece sin limite`() = runBlocking {
        repository.addWater(1, -250)
        assertEquals(0, dao.waterOn(1))
        repository.addWater(1, 99_999)
        assertEquals(WaterRules.MAX_NOTED_ML, dao.waterOn(1))
    }

    @Test fun `cambiar una comida conserva las compras ya marcadas`() = runBlocking {
        dao.save(profile)
        dao.insert(MeasurementEntity(epochDay = 20_000, weightKg = 70.0))
        val before = AppState.from(repository.stored().first(), 20_001)
        val food = before.shopping.first().food
        repository.setChecked(before.rotation, food, true)
        repository.swapMeal(before.rotation, 2, MealType.LUNCH)
        val after = AppState.from(repository.stored().first(), 20_001)
        assertEquals(setOf(food), after.checked)
        val lunch = { s: AppState -> (s.menu as MenuResult.Ready).days[2].meals.first { it.type == MealType.LUNCH } }
        assertTrue(lunch(before).portions.map { it.food } != lunch(after).portions.map { it.food })
        repository.swapMeal(before.rotation + 1, 0, MealType.LUNCH)
        assertEquals("un menú nuevo olvida los cambios anteriores", 1, dao.swaps().first().size)
    }

    @Test fun `el plan propio reemplaza al sugerido sin perderlo`() = runBlocking {
        dao.save(profile)
        dao.insert(MeasurementEntity(epochDay = 20_000, weightKg = 70.0))
        repository.addShopping("Pan\nLeche, pan")
        repository.saveOwnPlan(mapOf(MealSlot(0, MealType.LUNCH) to " Guiso ", MealSlot(1, MealType.LUNCH) to " "))
        val own = AppState.from(repository.stored().first(), 20_001)
        assertTrue(own.usesOwnPlan)
        assertEquals(mapOf(MealSlot(0, MealType.LUNCH) to "Guiso"), own.ownPlan)
        assertTrue(own.shopping.isEmpty())
        assertEquals(listOf("Pan", "Leche"), own.stored.custom.map { it.name })
        dao.save(profile)
        val suggested = AppState.from(repository.stored().first(), 20_001)
        assertTrue(!suggested.usesOwnPlan && suggested.shopping.isNotEmpty() && suggested.ownPlan.isNotEmpty())
        repository.saveOwnPlan(emptyMap())
        assertTrue(AppState.from(repository.stored().first(), 20_001).ownPlan.isEmpty())
    }

    @Test fun `la carga inicial no reemplaza un plan ya guardado`() = runBlocking {
        dao.save(profile)
        repository.loadInitial("Lunes\nCena: sopa", "Pan\nLeche")
        repository.loadInitial("Lunes\nCena: tortilla", "Pan\nHuevos")
        val state = AppState.from(repository.stored().first(), 20_001)
        assertTrue(state.usesOwnPlan)
        assertEquals(mapOf(MealSlot(0, MealType.DINNER) to "sopa"), state.ownPlan)
        assertEquals(listOf("Pan", "Leche", "Huevos"), state.stored.custom.map { it.name })
    }

    @Test fun `una condicion de seguridad deja sin menu ni compras`() {
        val stored = Stored(
            profile.copy(conditions = setOf(Condition.KIDNEY_DISEASE)),
            listOf(MeasurementEntity(epochDay = 20_000, weightKg = 70.0)),
        )
        val state = AppState.from(stored, 20_001)
        assertEquals(Results.Blocked(listOf(BlockReason.KIDNEY_DISEASE)), state.results)
        assertNull(state.menu)
        assertTrue(state.shopping.isEmpty())
    }

    @Test fun `el menu cambia solo cada lunes`() {
        val stored = Stored(profile, listOf(MeasurementEntity(epochDay = 20_000, weightKg = 70.0)))
        val monday = java.time.LocalDate.of(2026, 1, 5).toEpochDay()
        assertEquals(AppState.from(stored, monday).menu, AppState.from(stored, monday + 6).menu)
        assertTrue(AppState.from(stored, monday).menu != AppState.from(stored, monday + 7).menu)
    }

    @Test fun `programa y cancela las alarmas`() {
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val now = LocalDateTime.of(2026, 5, 4, 9, 0)
        Reminders.schedule(app, ReminderEntity(waterEnabled = true, sleepReminderMinute = 600), now)
        assertEquals(2, alarms.scheduledAlarms.size)
        assertEquals("la alarma de agua es de tipo despertador", 1, alarms.scheduledAlarms.count { it.alarmClockInfo != null })
        Reminders.schedule(app, ReminderEntity(), now)
        assertEquals(0, alarms.scheduledAlarms.size)
    }

    private companion object {
        const val VALID = """{"version":1,"perfil":{"edad":40,"fechaEdad":20000,"sexo":"FEMALE","alturaCm":160,
            "condiciones":[],"restricciones":[],"objetivo":"MAINTAIN","menu":0},"mediciones":[{"dia":20000,"pesoKg":70}],"alimentos":[],
            "entrenamientos":[],"fotos":[],"comprasPropias":[],"sueno":[]}"""
    }
}
