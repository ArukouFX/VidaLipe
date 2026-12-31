package io.github.arukoufx.vidalipe.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import io.github.arukoufx.vidalipe.core.ActivityLevel
import io.github.arukoufx.vidalipe.core.Condition
import io.github.arukoufx.vidalipe.core.Food
import io.github.arukoufx.vidalipe.core.Goal
import io.github.arukoufx.vidalipe.core.Intensity
import io.github.arukoufx.vidalipe.core.Restriction
import io.github.arukoufx.vidalipe.core.Sex
import io.github.arukoufx.vidalipe.core.WaterPlan
import io.github.arukoufx.vidalipe.core.WorkoutType
import kotlinx.coroutines.flow.Flow

/** Hay un solo perfil por teléfono. */
@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val recordedAge: Int,
    val recordedAgeDay: Long,
    val sex: Sex,
    val heightCm: Double,
    val activity: ActivityLevel? = null,
    /** `null` hasta que se respondan las preguntas de seguridad. */
    val conditions: Set<Condition>? = null,
    val restrictions: Set<Restriction> = emptySet(),
    val goal: Goal = Goal.MAINTAIN,
    val menuOffset: Int = 0,
)

@Entity(tableName = "measurement")
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val bodyFatPercent: Double? = null,
    val muscleMassKg: Double? = null,
    val waterPercent: Double? = null,
    val visceralFatLevel: Double? = null,
    val restingKcal: Double? = null,
)

@Entity(tableName = "food_preference")
data class FoodPreferenceEntity(@PrimaryKey val food: Food, val accepted: Boolean)

@Entity(tableName = "workout")
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val type: WorkoutType,
    val minutes: Int,
    val intensity: Intensity,
)

@Entity(tableName = "photo")
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val fileName: String,
)

/** Producto del menú ya comprado. [rotation] identifica el menú: al cambiarlo, la lista empieza sin marcas. */
@Entity(tableName = "shopping_check", primaryKeys = ["rotation", "food"])
data class ShoppingCheckEntity(val rotation: Int, val food: Food)

/** Producto agregado a mano. */
@Entity(tableName = "shopping_custom")
data class ShoppingCustomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val checked: Boolean = false,
)

/** Ajustes de avisos. Una sola fila; si no existe, no hay avisos. */
@Entity(tableName = "reminder")
data class ReminderEntity(
    @PrimaryKey val id: Int = 1,
    val waterEnabled: Boolean = false,
    val waterStart: Int = 8 * 60,
    val waterEnd: Int = 20 * 60,
    val waterInterval: Int = 120,
    val waterDailyMl: Int? = null,
    /** Dirección del tono o la música. `null`: tono de alarma del teléfono. */
    val waterSound: String? = null,
    val waterVibrates: Boolean = true,
    val sleepReminderMinute: Int? = null,
) {
    fun waterPlan() = WaterPlan(waterStart, waterEnd, waterInterval, waterDailyMl)
}

/** Una noche por día. [wakeDay] es el día en que despertó. */
@Entity(tableName = "sleep")
data class SleepEntity(@PrimaryKey val wakeDay: Long, val asleep: Int, val awake: Int)

class Converters {
    @TypeConverter fun conditionsToText(value: Set<Condition>?): String? = value?.toText()
    @TypeConverter fun textToConditions(value: String?): Set<Condition>? = value?.toSet(Condition::valueOf)
    @TypeConverter fun restrictionsToText(value: Set<Restriction>): String = value.toText()
    @TypeConverter fun textToRestrictions(value: String): Set<Restriction> = value.toSet(Restriction::valueOf)

    private fun Set<Enum<*>>.toText() = sortedBy { it.ordinal }.joinToString(",") { it.name }
    private fun <T> String.toSet(parse: (String) -> T): Set<T> =
        split(',').filter { it.isNotEmpty() }.map(parse).toSet()
}

@Dao
interface VidaDao {
    @Query("SELECT * FROM profile WHERE id = 1") fun profile(): Flow<ProfileEntity?>
    @Query("SELECT * FROM measurement ORDER BY epochDay, id") fun measurements(): Flow<List<MeasurementEntity>>
    @Query("SELECT * FROM food_preference") fun foodPreferences(): Flow<List<FoodPreferenceEntity>>
    @Query("SELECT * FROM workout ORDER BY epochDay, id") fun workouts(): Flow<List<WorkoutEntity>>
    @Query("SELECT * FROM photo ORDER BY epochDay, id") fun photos(): Flow<List<PhotoEntity>>
    @Query("SELECT * FROM shopping_check") fun shoppingChecks(): Flow<List<ShoppingCheckEntity>>
    @Query("SELECT * FROM shopping_custom ORDER BY id") fun shoppingCustom(): Flow<List<ShoppingCustomEntity>>

    @Query("SELECT * FROM reminder WHERE id = 1") fun reminders(): Flow<ReminderEntity?>
    @Query("SELECT * FROM sleep ORDER BY wakeDay") fun sleep(): Flow<List<SleepEntity>>

    @Upsert suspend fun save(reminders: ReminderEntity)
    @Upsert suspend fun save(night: SleepEntity)
    @Query("DELETE FROM sleep WHERE wakeDay = :wakeDay") suspend fun deleteSleep(wakeDay: Long)
    @Query("DELETE FROM reminder") suspend fun clearReminders()
    @Query("DELETE FROM sleep") suspend fun clearSleep()
    @Upsert suspend fun save(profile: ProfileEntity)
    @Insert suspend fun insert(measurement: MeasurementEntity)
    @Insert suspend fun insert(workout: WorkoutEntity)
    @Insert suspend fun insert(photo: PhotoEntity)
    @Upsert suspend fun save(preference: FoodPreferenceEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(check: ShoppingCheckEntity)
    @Upsert suspend fun save(item: ShoppingCustomEntity)

    @Query("DELETE FROM measurement WHERE id = :id") suspend fun deleteMeasurement(id: Long)
    @Query("DELETE FROM workout WHERE id = :id") suspend fun deleteWorkout(id: Long)
    @Query("DELETE FROM photo WHERE id = :id") suspend fun deletePhoto(id: Long)
    @Query("DELETE FROM food_preference WHERE food = :food") suspend fun deletePreference(food: Food)
    @Query("DELETE FROM shopping_custom WHERE id = :id") suspend fun deleteCustom(id: Long)
    @Query("DELETE FROM shopping_check WHERE rotation = :rotation AND food = :food")
    suspend fun deleteCheck(rotation: Int, food: Food)
    @Query("DELETE FROM shopping_check WHERE rotation <> :rotation") suspend fun deleteOldChecks(rotation: Int)

    @Query("DELETE FROM profile") suspend fun clearProfile()
    @Query("DELETE FROM measurement") suspend fun clearMeasurements()
    @Query("DELETE FROM food_preference") suspend fun clearPreferences()
    @Query("DELETE FROM workout") suspend fun clearWorkouts()
    @Query("DELETE FROM photo") suspend fun clearPhotos()
    @Query("DELETE FROM shopping_check") suspend fun clearChecks()
    @Query("DELETE FROM shopping_custom") suspend fun clearCustom()
}

@Database(
    entities = [
        ProfileEntity::class, MeasurementEntity::class, FoodPreferenceEntity::class, WorkoutEntity::class,
        PhotoEntity::class, ShoppingCheckEntity::class, ShoppingCustomEntity::class,
        ReminderEntity::class, SleepEntity::class,
    ],
    version = 1,
)
@TypeConverters(Converters::class)
abstract class VidaDatabase : RoomDatabase() {
    abstract fun dao(): VidaDao

    companion object {
        fun open(context: Context): VidaDatabase =
            Room.databaseBuilder(context, VidaDatabase::class.java, "vidalipe.db").build()
    }
}
