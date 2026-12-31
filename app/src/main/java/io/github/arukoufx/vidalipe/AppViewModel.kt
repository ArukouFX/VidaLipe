package io.github.arukoufx.vidalipe

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.arukoufx.vidalipe.core.BackupRules
import io.github.arukoufx.vidalipe.core.Candidate
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.core.Food
import io.github.arukoufx.vidalipe.core.Intensity
import io.github.arukoufx.vidalipe.core.MealSlot
import io.github.arukoufx.vidalipe.core.MealType
import io.github.arukoufx.vidalipe.core.Session
import io.github.arukoufx.vidalipe.core.SessionType
import io.github.arukoufx.vidalipe.data.ExercisePlanEntity
import io.github.arukoufx.vidalipe.data.InvalidBackupException
import io.github.arukoufx.vidalipe.data.MeasurementEntity
import io.github.arukoufx.vidalipe.data.PhotoEntity
import io.github.arukoufx.vidalipe.data.ProfileEntity
import io.github.arukoufx.vidalipe.data.ReminderEntity
import io.github.arukoufx.vidalipe.data.Repository
import io.github.arukoufx.vidalipe.data.ShoppingCustomEntity
import io.github.arukoufx.vidalipe.data.SleepEntity
import io.github.arukoufx.vidalipe.data.WorkoutEntity
import io.github.arukoufx.vidalipe.report.SummaryPdf
import io.github.arukoufx.vidalipe.widget.TodayWidget
import java.io.File
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface OcrState {
    data object Idle : OcrState
    data object Reading : OcrState
    data object Failed : OcrState
    data class Done(val found: Map<Field, Candidate>) : OcrState
}

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as VidaApp
    private val repository: Repository = app.repository
    private val dao = repository.dao
    private val settings = app.settings

    private val today = MutableStateFlow(LocalDate.now().toEpochDay())

    /** `null` mientras se abren los datos. */
    val state: StateFlow<AppState?> = combine(repository.stored(), today, AppState::from)
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Aviso que queda en pantalla hasta que la persona lo cierra. */
    val notice = MutableStateFlow<Int?>(null)
    val ocr = MutableStateFlow<OcrState>(OcrState.Idle)
    val softColors = MutableStateFlow(settings.softColors)
    val lockEnabled = MutableStateFlow(settings.lockEnabled)

    /** Al abrir la app empieza bloqueada, si la persona lo eligió. */
    val locked = MutableStateFlow(settings.lockEnabled)
    val lastBackup = MutableStateFlow(settings.lastBackup)
    private val backupSnoozed = MutableStateFlow(settings.backupSnoozed)

    val backupDue: StateFlow<Boolean> = combine(state, lastBackup, backupSnoozed) { state, last, snoozed ->
        val since = last ?: state?.stored?.measurements?.firstOrNull()?.epochDay
        since != null && BackupRules.isDue(since, snoozed, checkNotNull(state).today)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        viewModelScope.launch(Dispatchers.IO) { loadInitial() }
        // El widget cambia solo cuando cambia algún dato.
        viewModelScope.launch(Dispatchers.Default) {
            // El resumen compartido queda un día, por si la otra app tarda en leerlo.
            File(app.cacheDir, "shared").listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > DAY_MS }?.forEach { it.delete() }
            state.filterNotNull().collectLatest { TodayWidget.update(app, it) }
        }
    }

    /** Solo un APK personal trae estos archivos. Espera a que el perfil esté completo. */
    private suspend fun loadInitial() {
        if (settings.initialLoaded) return
        fun text(name: String) = try {
            app.assets.open(name).bufferedReader().use { it.readText() }
        } catch (_: IOException) {
            null
        }
        val plan = text("plan.txt")
        val shopping = text("compras.txt")
        if (plan == null && shopping == null) return
        state.filterNotNull().first { it.stored.profile?.conditions != null }
        repository.loadInitial(plan, shopping)
        settings.initialLoaded = true
    }

    val photos get() = repository.photos

    fun refreshDate() {
        today.value = LocalDate.now().toEpochDay()
    }

    fun setSoftColors(value: Boolean) {
        settings.softColors = value
        softColors.value = value
        state.value?.let { TodayWidget.update(app, it) }
    }

    fun setLockEnabled(value: Boolean) {
        settings.lockEnabled = value
        lockEnabled.value = value
        locked.value = false
    }

    fun snoozeBackup() {
        settings.backupSnoozed = today.value
        backupSnoozed.value = today.value
    }

    private fun backupDone() {
        settings.lastBackup = today.value
        lastBackup.value = today.value
    }

    fun createProfile(profile: ProfileEntity, weightKg: Double) = run {
        dao.insert(MeasurementEntity(epochDay = today.value, weightKg = weightKg))
        dao.save(profile)
    }

    fun updateProfile(change: ProfileEntity.() -> ProfileEntity) = run {
        state.value?.stored?.profile?.let { dao.save(it.change()) }
    }

    fun addMeasurement(value: MeasurementEntity) = run(R.string.notice_saved) { dao.insert(value) }
    fun deleteMeasurement(id: Long) = run { dao.deleteMeasurement(id) }
    fun setPreference(food: Food, accepted: Boolean?) = run { repository.setPreference(food, accepted) }
    fun setChecked(food: Food, checked: Boolean) = run {
        state.value?.let { repository.setChecked(it.rotation, food, checked) }
    }

    fun saveCustom(item: ShoppingCustomEntity) = run { dao.save(item) }
    fun addShopping(text: String) = run { repository.addShopping(text) }
    fun deleteCheckedCustom() = run { dao.deleteCheckedCustom() }
    fun saveOwnPlan(meals: Map<MealSlot, String>) =
        run(if (meals.isEmpty()) R.string.own_deleted else R.string.own_saved) { repository.saveOwnPlan(meals) }
    fun deleteCustom(id: Long) = run { dao.deleteCustom(id) }
    fun addWorkout(value: WorkoutEntity) = run(R.string.notice_saved) { dao.insert(value) }
    fun deleteWorkout(id: Long) = run { dao.deleteWorkout(id) }
    fun saveReminders(value: ReminderEntity, @StringRes notice: Int? = null) = run(notice) { repository.saveReminders(value) }
    fun addSleep(value: SleepEntity) = run(R.string.notice_saved) { dao.save(value) }
    fun swapMeal(day: Int, meal: MealType) = run(R.string.notice_swapped) {
        state.value?.let { repository.swapMeal(it.rotation, day, meal) }
    }

    fun saveExercisePlan(cleared: Boolean, seated: Boolean) = run {
        val current = state.value?.stored?.exercise
        dao.save(ExercisePlanEntity(cleared = cleared, seated = seated, startDay = current?.startDay ?: today.value))
    }

    fun forgetExercisePlan() = run { dao.clearExercisePlan() }

    fun addSession(session: Session) = run {
        val intensity = if (session.type == SessionType.WALK) Intensity.MODERATE else Intensity.GENTLE
        dao.insert(WorkoutEntity(epochDay = today.value, type = session.type.record, minutes = session.minutes, intensity = intensity))
    }

    fun savePdf(uri: Uri) = run(R.string.notice_saved, R.string.error_export) {
        val current = checkNotNull(state.value)
        withContext(Dispatchers.IO) {
            val output = app.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("No se pudo crear el archivo")
            output.use { SummaryPdf.write(app, current, it) }
        }
    }

    /** Crea el resumen en la carpeta temporal y entrega su dirección para compartirlo. */
    fun sharePdf(onReady: (Uri) -> Unit) = run(failure = R.string.error_export) {
        val current = checkNotNull(state.value)
        onReady(
            withContext(Dispatchers.IO) {
                val folder = File(app.cacheDir, "shared").apply { deleteRecursively(); mkdirs() }
                val file = File(folder, "VidaLipe-resumen.pdf")
                file.outputStream().use { SummaryPdf.write(app, current, it) }
                FileProvider.getUriForFile(app, "${app.packageName}.files", file)
            },
        )
    }

    fun addWater(ml: Int) = run { repository.addWater(today.value, ml) }
    fun deleteSleep(wakeDay: Long) = run { dao.deleteSleep(wakeDay) }
    fun addPhoto(uri: Uri) = run(R.string.notice_saved, R.string.error_photo) { repository.addPhoto(uri, today.value) }
    fun deletePhoto(photo: PhotoEntity) = run { repository.deletePhoto(photo) }
    fun export(uri: Uri) = run(R.string.notice_exported, R.string.error_export) {
        repository.export(uri)
        backupDone()
    }
    fun import(uri: Uri) = run(R.string.notice_imported, R.string.error_import) {
        repository.import(uri)
        backupDone()
    }
    fun deleteEverything() = run(R.string.notice_deleted) {
        repository.deleteEverything()
        settings.forgetBackups()
        lastBackup.value = null
        backupSnoozed.value = null
    }

    fun readReport(uri: Uri) {
        if (ocr.value == OcrState.Reading) return
        ocr.value = OcrState.Reading
        viewModelScope.launch {
            ocr.value = try {
                OcrState.Done(app.reportReader.read(uri))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                OcrState.Failed
            } catch (_: OutOfMemoryError) {
                OcrState.Failed
            } catch (_: LinkageError) {
                // Teléfono con un procesador para el que no hay lector incluido.
                OcrState.Failed
            }
        }
    }

    private fun run(
        @StringRes success: Int? = null,
        @StringRes failure: Int = R.string.error_generic,
        block: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            notice.value = try {
                block()
                success
            } catch (e: CancellationException) {
                throw e
            } catch (_: InvalidBackupException) {
                R.string.error_import
            } catch (_: Exception) {
                failure
            } catch (_: OutOfMemoryError) {
                failure
            }
        }
    }

    private companion object {
        const val DAY_MS = 24 * 60 * 60 * 1000L
    }
}
