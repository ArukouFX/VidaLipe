package io.github.arukoufx.vidalipe

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.arukoufx.vidalipe.core.Candidate
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.core.Food
import io.github.arukoufx.vidalipe.data.InvalidBackupException
import io.github.arukoufx.vidalipe.data.MeasurementEntity
import io.github.arukoufx.vidalipe.data.PhotoEntity
import io.github.arukoufx.vidalipe.data.ProfileEntity
import io.github.arukoufx.vidalipe.data.ReminderEntity
import io.github.arukoufx.vidalipe.data.Repository
import io.github.arukoufx.vidalipe.data.ShoppingCustomEntity
import io.github.arukoufx.vidalipe.data.SleepEntity
import io.github.arukoufx.vidalipe.data.WorkoutEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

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
    private val settings = application.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val today = MutableStateFlow(LocalDate.now().toEpochDay())

    /** `null` mientras se abren los datos. */
    val state: StateFlow<AppState?> = combine(
        combine(dao.profile(), dao.measurements(), dao.foodPreferences()) { p, m, f -> Stored(p, m, f) },
        combine(dao.workouts(), dao.photos()) { w, p -> w to p },
        combine(dao.shoppingChecks(), dao.shoppingCustom()) { c, s -> c to s },
        combine(dao.sleep(), dao.reminders()) { s, r -> s to r },
        today,
    ) { base, (workouts, photos), (checks, custom), (sleep, reminders), day ->
        AppState.from(
            base.copy(
                workouts = workouts, photos = photos, checks = checks, custom = custom,
                sleep = sleep, reminders = reminders,
            ),
            day,
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Aviso que queda en pantalla hasta que la persona lo cierra. */
    val notice = MutableStateFlow<Int?>(null)
    val ocr = MutableStateFlow<OcrState>(OcrState.Idle)
    val softColors = MutableStateFlow(settings.getBoolean(SOFT_COLORS, false))

    val photos get() = repository.photos

    fun refreshDate() {
        today.value = LocalDate.now().toEpochDay()
    }

    fun setSoftColors(value: Boolean) {
        settings.edit().putBoolean(SOFT_COLORS, value).apply()
        softColors.value = value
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
    fun deleteCustom(id: Long) = run { dao.deleteCustom(id) }
    fun addWorkout(value: WorkoutEntity) = run(R.string.notice_saved) { dao.insert(value) }
    fun deleteWorkout(id: Long) = run { dao.deleteWorkout(id) }
    fun saveReminders(value: ReminderEntity, @StringRes notice: Int? = null) = run(notice) { repository.saveReminders(value) }
    fun addSleep(value: SleepEntity) = run(R.string.notice_saved) { dao.save(value) }
    fun deleteSleep(wakeDay: Long) = run { dao.deleteSleep(wakeDay) }
    fun addPhoto(uri: Uri) = run(R.string.notice_saved, R.string.error_photo) { repository.addPhoto(uri, today.value) }
    fun deletePhoto(photo: PhotoEntity) = run { repository.deletePhoto(photo) }
    fun export(uri: Uri) = run(R.string.notice_exported, R.string.error_export) { repository.export(uri) }
    fun import(uri: Uri) = run(R.string.notice_imported, R.string.error_import) { repository.import(uri) }
    fun deleteEverything() = run(R.string.notice_deleted) { repository.deleteEverything() }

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
        const val SOFT_COLORS = "soft_colors"
    }
}
