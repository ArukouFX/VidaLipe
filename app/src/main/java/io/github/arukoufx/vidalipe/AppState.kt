package io.github.arukoufx.vidalipe

import io.github.arukoufx.vidalipe.core.AgeRules
import io.github.arukoufx.vidalipe.core.BodyReport
import io.github.arukoufx.vidalipe.core.Food
import io.github.arukoufx.vidalipe.core.FoodPreferences
import io.github.arukoufx.vidalipe.core.MenuPlanner
import io.github.arukoufx.vidalipe.core.MenuResult
import io.github.arukoufx.vidalipe.core.Person
import io.github.arukoufx.vidalipe.core.Results
import io.github.arukoufx.vidalipe.core.ResultsEngine
import io.github.arukoufx.vidalipe.core.Safety
import io.github.arukoufx.vidalipe.core.ShoppingItem
import io.github.arukoufx.vidalipe.core.ShoppingList
import io.github.arukoufx.vidalipe.core.WaterRules
import io.github.arukoufx.vidalipe.core.WorkoutTracking
import io.github.arukoufx.vidalipe.data.FoodPreferenceEntity
import io.github.arukoufx.vidalipe.data.MealSwapEntity
import io.github.arukoufx.vidalipe.data.MeasurementEntity
import io.github.arukoufx.vidalipe.data.PhotoEntity
import io.github.arukoufx.vidalipe.data.ProfileEntity
import io.github.arukoufx.vidalipe.data.ReminderEntity
import io.github.arukoufx.vidalipe.data.ShoppingCheckEntity
import io.github.arukoufx.vidalipe.data.ShoppingCustomEntity
import io.github.arukoufx.vidalipe.data.SleepEntity
import io.github.arukoufx.vidalipe.data.WaterEntity
import io.github.arukoufx.vidalipe.data.WorkoutEntity

data class Stored(
    val profile: ProfileEntity? = null,
    val measurements: List<MeasurementEntity> = emptyList(),
    val preferences: List<FoodPreferenceEntity> = emptyList(),
    val workouts: List<WorkoutEntity> = emptyList(),
    val photos: List<PhotoEntity> = emptyList(),
    val checks: List<ShoppingCheckEntity> = emptyList(),
    val custom: List<ShoppingCustomEntity> = emptyList(),
    val sleep: List<SleepEntity> = emptyList(),
    val reminders: ReminderEntity? = null,
    val water: List<WaterEntity> = emptyList(),
    val swaps: List<MealSwapEntity> = emptyList(),
)

/** Todo lo que muestran las pantallas. Se calcula fuera del hilo principal. */
data class AppState(
    val stored: Stored,
    val today: Long,
    val person: Person?,
    val latestWeight: MeasurementEntity?,
    val latestWaist: MeasurementEntity?,
    val latestReport: MeasurementEntity?,
    val results: Results?,
    val preferences: FoodPreferences,
    val rotation: Int,
    val menu: MenuResult?,
    val shopping: List<ShoppingItem>,
    val checked: Set<Food>,
) {
    companion object {
        fun from(stored: Stored, today: Long): AppState {
            val profile = stored.profile
            val latestWeight = stored.measurements.lastOrNull { it.weightKg != null }
            val latestWaist = stored.measurements.lastOrNull { it.waistCm != null }
            val latestReport = stored.measurements.lastOrNull { !it.report().isEmpty }
            val weight = latestWeight?.weightKg
            val person = if (profile == null || weight == null) null else Person(
                ageYears = AgeRules.currentAge(profile.recordedAge, profile.recordedAgeDay, today),
                sex = profile.sex,
                heightCm = profile.heightCm,
                weightKg = weight,
                activity = profile.activity,
                conditions = profile.conditions,
            )
            val results = person?.let {
                ResultsEngine.evaluate(it, latestWaist?.waistCm, latestReport?.report(), checkNotNull(profile).goal)
            }
            val preferences = FoodPreferences(
                accepted = stored.preferences.filter { it.accepted }.map { it.food }.toSet(),
                rejected = stored.preferences.filterNot { it.accepted }.map { it.food }.toSet(),
                restrictions = profile?.restrictions.orEmpty(),
            )
            // El menú cambia solo cada lunes. El botón "Cambiar menú" suma al desplazamiento.
            val rotation = (WorkoutTracking.weekStart(today) / 7).toInt() + (profile?.menuOffset ?: 0)
            val menu = (results as? Results.Ready)?.let { MenuPlanner.plan(it.target, preferences, rotation) }
            return AppState(
                stored = stored,
                today = today,
                person = person,
                latestWeight = latestWeight,
                latestWaist = latestWaist,
                latestReport = latestReport,
                results = results,
                preferences = preferences,
                rotation = rotation,
                menu = menu,
                shopping = (menu as? MenuResult.Ready)?.let { ShoppingList.from(it.days, preferences) }.orEmpty(),
                checked = stored.checks.filter { it.rotation == rotation }.map { it.food }.toSet(),
            )
        }
    }

    /** Agua anotada hoy, en ml. */
    val waterToday: Int get() = stored.water.firstOrNull { it.epochDay == today }?.ml ?: 0

    /** Cantidad elegida por la persona o, si no eligió, la de referencia. `null` si la app no debe sugerir una. */
    val waterGoal: Int? get() = stored.reminders?.waterDailyMl ?: person?.let(WaterRules::referenceMl)

    val mayShowBodyTrend: Boolean get() = person?.let(Safety::mayShowBodyTrend) ?: false
    val mayUseBodyPhotos: Boolean get() = person?.let(Safety::mayUseBodyPhotos) ?: false
}

fun MeasurementEntity.report() =
    BodyReport(bodyFatPercent, muscleMassKg, waterPercent, visceralFatLevel, restingKcal)
