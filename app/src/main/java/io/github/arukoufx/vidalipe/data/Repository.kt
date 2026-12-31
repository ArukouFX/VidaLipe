package io.github.arukoufx.vidalipe.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import io.github.arukoufx.vidalipe.Stored
import io.github.arukoufx.vidalipe.core.Food
import io.github.arukoufx.vidalipe.core.MealType
import io.github.arukoufx.vidalipe.core.WaterRules
import io.github.arukoufx.vidalipe.reminders.Reminders
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class Repository(private val context: Context, private val database: VidaDatabase) {
    val dao = database.dao()
    val photos = PhotoStore(context)

    /** Todos los datos guardados. Vuelve a emitir con cada cambio. */
    fun stored(): Flow<Stored> = combine(
        combine(dao.profile(), dao.measurements(), dao.foodPreferences()) { p, m, f -> Stored(p, m, f) },
        combine(dao.workouts(), dao.photos()) { w, p -> w to p },
        combine(dao.shoppingChecks(), dao.shoppingCustom()) { c, s -> c to s },
        combine(dao.sleep(), dao.reminders()) { s, r -> s to r },
        combine(dao.water(), dao.swaps(), dao.exercisePlan()) { w, m, e -> Triple(w, m, e) },
    ) { base, (workouts, photos), (checks, custom), (sleep, reminders), (water, swaps, exercise) ->
        base.copy(
            workouts = workouts, photos = photos, checks = checks, custom = custom,
            sleep = sleep, reminders = reminders, water = water, swaps = swaps, exercise = exercise,
        )
    }

    suspend fun setPreference(food: Food, accepted: Boolean?) {
        if (accepted == null) dao.deletePreference(food) else dao.save(FoodPreferenceEntity(food, accepted))
    }

    suspend fun setChecked(rotation: Int, food: Food, checked: Boolean) = database.withTransaction {
        dao.deleteOldChecks(rotation)
        if (checked) dao.insert(ShoppingCheckEntity(rotation, food)) else dao.deleteCheck(rotation, food)
    }

    /** Pide otra opción para una comida. Las marcas de la lista de compras se conservan. */
    suspend fun swapMeal(rotation: Int, day: Int, meal: MealType) = database.withTransaction {
        dao.deleteOldSwaps(rotation)
        dao.save(MealSwapEntity(rotation, day, meal, (dao.swapTimes(rotation, day, meal) ?: 0) + 1))
    }

    /** Suma o resta agua anotada en el día. */
    suspend fun addWater(epochDay: Long, ml: Int) = database.withTransaction {
        dao.save(WaterEntity(epochDay, ((dao.waterOn(epochDay) ?: 0) + ml).coerceIn(0, WaterRules.MAX_NOTED_ML)))
    }

    suspend fun addPhoto(uri: Uri, epochDay: Long) = withContext(Dispatchers.IO) {
        val name = photos.import(uri)
        photos.clearCaptures()
        dao.insert(PhotoEntity(epochDay = epochDay, fileName = name))
    }

    suspend fun deletePhoto(photo: PhotoEntity) = withContext(Dispatchers.IO) {
        dao.deletePhoto(photo.id)
        photos.delete(photo.fileName)
    }

    suspend fun export(uri: Uri) = withContext(Dispatchers.IO) {
        val output = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("No se pudo crear el archivo")
        Backup.write(snapshot(), output) { name -> photos.file(name).takeIf { it.exists() }?.readBytes() }
    }

    /** Reemplaza todos los datos. Si la copia no es válida, no cambia nada. */
    suspend fun import(uri: Uri) = withContext(Dispatchers.IO) {
        val before = photos.names()
        try {
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException("No se pudo abrir el archivo")
            val snapshot = Backup.read(input, photos::restore)
            database.withTransaction {
                clearTables()
                snapshot.profile?.let { dao.save(it) }
                snapshot.measurements.forEach { dao.insert(it) }
                snapshot.preferences.forEach { dao.save(it) }
                snapshot.workouts.forEach { dao.insert(it) }
                snapshot.photos.forEach { dao.insert(it) }
                snapshot.custom.forEach { dao.save(it) }
                snapshot.sleep.forEach { dao.save(it) }
                snapshot.exercise?.let { dao.save(it) }
                snapshot.water.forEach { dao.save(it) }
                snapshot.reminders?.let { dao.save(it) }
            }
        } catch (e: Exception) {
            (photos.names() - before).forEach(photos::delete)
            throw e
        }
        before.forEach(photos::delete)
        Reminders.schedule(context, dao.reminders().first())
    }

    suspend fun deleteEverything() = withContext(Dispatchers.IO) {
        database.withTransaction { clearTables() }
        photos.names().forEach(photos::delete)
        photos.clearCaptures()
        File(context.cacheDir, "shared").deleteRecursively()
        Reminders.schedule(context, null)
    }

    suspend fun saveReminders(value: ReminderEntity) {
        dao.save(value)
        Reminders.schedule(context, value)
    }

    private suspend fun clearTables() {
        dao.clearProfile()
        dao.clearMeasurements()
        dao.clearPreferences()
        dao.clearWorkouts()
        dao.clearPhotos()
        dao.clearChecks()
        dao.clearCustom()
        dao.clearSleep()
        dao.clearReminders()
        dao.clearWater()
        dao.clearSwaps()
        dao.clearExercisePlan()
    }

    private suspend fun snapshot() = Snapshot(
        profile = dao.profile().first(),
        measurements = dao.measurements().first(),
        preferences = dao.foodPreferences().first(),
        workouts = dao.workouts().first(),
        photos = dao.photos().first(),
        custom = dao.shoppingCustom().first(),
        sleep = dao.sleep().first(),
        reminders = dao.reminders().first(),
        water = dao.water().first(),
        exercise = dao.exercisePlan().first(),
    )
}
