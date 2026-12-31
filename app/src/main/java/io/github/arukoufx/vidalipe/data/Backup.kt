package io.github.arukoufx.vidalipe.data

import io.github.arukoufx.vidalipe.core.ActivityLevel
import io.github.arukoufx.vidalipe.core.Condition
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.core.Food
import io.github.arukoufx.vidalipe.core.Goal
import io.github.arukoufx.vidalipe.core.Intensity
import io.github.arukoufx.vidalipe.core.MINUTES_PER_DAY
import io.github.arukoufx.vidalipe.core.MealType
import io.github.arukoufx.vidalipe.core.PlanText
import io.github.arukoufx.vidalipe.core.Restriction
import io.github.arukoufx.vidalipe.core.Sex
import io.github.arukoufx.vidalipe.core.SleepRules
import io.github.arukoufx.vidalipe.core.WaterRules
import io.github.arukoufx.vidalipe.core.WorkoutType
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class Snapshot(
    val profile: ProfileEntity?,
    val measurements: List<MeasurementEntity>,
    val preferences: List<FoodPreferenceEntity>,
    val workouts: List<WorkoutEntity>,
    val photos: List<PhotoEntity>,
    val custom: List<ShoppingCustomEntity>,
    val sleep: List<SleepEntity> = emptyList(),
    val reminders: ReminderEntity? = null,
    val water: List<WaterEntity> = emptyList(),
    val exercise: ExercisePlanEntity? = null,
    val ownMeals: List<OwnMealEntity> = emptyList(),
)

class InvalidBackupException(cause: Throwable? = null) : IOException("Copia no válida", cause)

/** Copia manual: un ZIP con `datos.json` y las fotos. No está cifrada. */
object Backup {
    private const val VERSION = 1
    private const val DATA = "datos.json"
    private const val PHOTOS = "fotos/"
    private const val MAX_ENTRY = 10 * 1024 * 1024
    private const val MAX_TOTAL = 200L * 1024 * 1024

    fun write(snapshot: Snapshot, output: OutputStream, photoBytes: (String) -> ByteArray?) {
        ZipOutputStream(output).use { zip ->
            val photos = snapshot.photos.mapNotNull { photo -> photoBytes(photo.fileName)?.let { photo to it } }
            zip.putNextEntry(ZipEntry(DATA))
            zip.write(toJson(snapshot.copy(photos = photos.map { it.first })).toString(2).toByteArray())
            zip.closeEntry()
            photos.forEach { (photo, bytes) ->
                zip.putNextEntry(ZipEntry(PHOTOS + photo.fileName))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
    }

    /**
     * Valida todo antes de devolver algo: una copia dañada no cambia los datos actuales.
     * [restorePhoto] guarda cada foto con un nombre nuevo, así que los nombres del ZIP nunca se usan como ruta.
     */
    fun read(input: InputStream, restorePhoto: (ByteArray) -> String): Snapshot {
        var json: String? = null
        val images = mutableMapOf<String, String>()
        var total = 0L
        try {
            ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) continue
                    val bytes = zip.readLimited()
                    total += bytes.size
                    if (total > MAX_TOTAL) throw InvalidBackupException()
                    when {
                        entry.name == DATA -> json = bytes.decodeToString()
                        entry.name.startsWith(PHOTOS) -> images[entry.name.removePrefix(PHOTOS)] = restorePhoto(bytes)
                    }
                }
            }
            val snapshot = fromJson(JSONObject(json ?: throw InvalidBackupException()))
            // Los cálculos necesitan al menos un peso.
            require(snapshot.profile == null || snapshot.measurements.any { it.weightKg != null })
            return snapshot.copy(
                photos = snapshot.photos.map { it.copy(fileName = images[it.fileName] ?: throw InvalidBackupException()) },
            )
        } catch (e: JSONException) {
            throw InvalidBackupException(e)
        } catch (e: IllegalArgumentException) {
            throw InvalidBackupException(e)
        }
    }

    private fun InputStream.readLimited(): ByteArray {
        val result = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val count = read(buffer)
            if (count < 0) return result.toByteArray()
            result.write(buffer, 0, count)
            if (result.size() > MAX_ENTRY) throw InvalidBackupException()
        }
    }

    private fun toJson(s: Snapshot) = JSONObject().apply {
        put("version", VERSION)
        s.profile?.let { p ->
            put("perfil", JSONObject().apply {
                put("edad", p.recordedAge)
                put("fechaEdad", p.recordedAgeDay)
                put("sexo", p.sex.name)
                put("alturaCm", p.heightCm)
                putOpt("actividad", p.activity?.name)
                p.conditions?.let { put("condiciones", JSONArray(it.map(Enum<*>::name))) }
                put("restricciones", JSONArray(p.restrictions.map(Enum<*>::name)))
                put("objetivo", p.goal.name)
                put("menu", p.menuOffset)
                put("usaPlanPropio", p.usesOwnPlan)
            })
        }
        put("mediciones", s.measurements.toArray { m ->
            put("dia", m.epochDay)
            putOpt("pesoKg", m.weightKg)
            putOpt("cinturaCm", m.waistCm)
            putOpt("grasaPorcentaje", m.bodyFatPercent)
            putOpt("musculoKg", m.muscleMassKg)
            putOpt("aguaPorcentaje", m.waterPercent)
            putOpt("grasaVisceral", m.visceralFatLevel)
            putOpt("reposoKcal", m.restingKcal)
            if (m.extras.isNotEmpty()) {
                put("otros", JSONObject().apply { m.extras.forEach { (field, value) -> put(field.name, value) } })
            }
        })
        put("alimentos", s.preferences.toArray { put("alimento", it.food.name); put("aceptado", it.accepted) })
        put("entrenamientos", s.workouts.toArray {
            put("dia", it.epochDay); put("tipo", it.type.name); put("minutos", it.minutes); put("intensidad", it.intensity.name)
        })
        put("fotos", s.photos.toArray { put("dia", it.epochDay); put("archivo", it.fileName) })
        put("planPropio", s.ownMeals.toArray { put("dia", it.day); put("comida", it.meal.name); put("texto", it.text) })
        put("comprasPropias", s.custom.toArray { put("nombre", it.name); put("comprado", it.checked) })
        put("sueno", s.sleep.toArray { put("dia", it.wakeDay); put("durmio", it.asleep); put("desperto", it.awake) })
        s.exercise?.let { e ->
            put("plan", JSONObject().apply { put("puede", e.cleared); put("sentado", e.seated); put("inicio", e.startDay) })
        }
        put("agua", s.water.toArray { put("dia", it.epochDay); put("ml", it.ml) })
        s.reminders?.let { r ->
            // La música elegida no se copia: es un permiso de este teléfono.
            put("avisos", JSONObject().apply {
                put("agua", r.waterEnabled)
                put("aguaDesde", r.waterStart)
                put("aguaHasta", r.waterEnd)
                put("aguaCada", r.waterInterval)
                putOpt("aguaMl", r.waterDailyMl)
                put("aguaVibra", r.waterVibrates)
                putOpt("suenoHora", r.sleepReminderMinute)
                put("duermeDesde", r.asleepFrom)
                put("duermeHasta", r.asleepUntil)
            })
        }
    }

    private fun fromJson(json: JSONObject): Snapshot {
        require(json.getInt("version") == VERSION)
        return Snapshot(
            profile = json.optJSONObject("perfil")?.let { p ->
                ProfileEntity(
                    recordedAge = requireNotNull(p.number("edad", Field.AGE)).toInt(),
                    recordedAgeDay = p.day("fechaEdad"),
                    sex = Sex.valueOf(p.getString("sexo")),
                    heightCm = requireNotNull(p.number("alturaCm", Field.HEIGHT_CM)),
                    activity = if (p.has("actividad")) ActivityLevel.valueOf(p.getString("actividad")) else null,
                    conditions = p.optJSONArray("condiciones")?.names()?.map(Condition::valueOf)?.toSet(),
                    restrictions = p.getJSONArray("restricciones").names().map(Restriction::valueOf).toSet(),
                    goal = Goal.valueOf(p.getString("objetivo")),
                    menuOffset = p.getInt("menu"),
                    usesOwnPlan = p.optBoolean("usaPlanPropio", false),
                )
            },
            measurements = json.getJSONArray("mediciones").objects().map {
                MeasurementEntity(
                    epochDay = it.day("dia"),
                    weightKg = it.number("pesoKg", Field.WEIGHT_KG),
                    waistCm = it.number("cinturaCm", Field.WAIST_CM),
                    bodyFatPercent = it.number("grasaPorcentaje", Field.BODY_FAT_PERCENT),
                    muscleMassKg = it.number("musculoKg", Field.MUSCLE_MASS_KG),
                    waterPercent = it.number("aguaPorcentaje", Field.WATER_PERCENT),
                    visceralFatLevel = it.number("grasaVisceral", Field.VISCERAL_FAT_LEVEL),
                    restingKcal = it.number("reposoKcal", Field.RESTING_KCAL),
                    extras = it.optJSONObject("otros")?.let { extras ->
                        Field.reportExtras.mapNotNull { field -> extras.number(field.name, field)?.let { value -> field to value } }.toMap()
                    }.orEmpty(),
                )
            },
            preferences = json.getJSONArray("alimentos").objects().map {
                FoodPreferenceEntity(Food.valueOf(it.getString("alimento")), it.getBoolean("aceptado"))
            },
            workouts = json.getJSONArray("entrenamientos").objects().map {
                WorkoutEntity(
                    epochDay = it.day("dia"),
                    type = WorkoutType.valueOf(it.getString("tipo")),
                    minutes = requireNotNull(it.number("minutos", Field.WORKOUT_MINUTES)).toInt(),
                    intensity = Intensity.valueOf(it.getString("intensidad")),
                )
            },
            photos = json.getJSONArray("fotos").objects().map {
                PhotoEntity(epochDay = it.day("dia"), fileName = it.getString("archivo"))
            },
            // Las copias anteriores a la 0.5.0 no tienen plan propio.
            ownMeals = json.optJSONArray("planPropio")?.objects().orEmpty().map {
                OwnMealEntity(
                    day = it.getInt("dia").also { day -> require(day in 0..6) },
                    meal = MealType.valueOf(it.getString("comida")),
                    text = it.getString("texto").take(PlanText.MAX_MEAL_LENGTH),
                )
            },
            custom = json.getJSONArray("comprasPropias").objects().map {
                ShoppingCustomEntity(name = it.getString("nombre").take(60), checked = it.getBoolean("comprado"))
            },
            sleep = json.getJSONArray("sueno").objects().map {
                SleepEntity(it.day("dia"), it.minute("durmio"), it.minute("desperto"))
                    .also { night -> requireNotNull(SleepRules.duration(night.asleep, night.awake)) }
            },
            exercise = json.optJSONObject("plan")?.let {
                ExercisePlanEntity(cleared = it.getBoolean("puede"), seated = it.getBoolean("sentado"), startDay = it.day("inicio"))
            },
            // Las copias de la 0.2.0 o anteriores no tienen agua.
            water = json.optJSONArray("agua")?.objects().orEmpty().map {
                WaterEntity(it.day("dia"), it.getInt("ml").also { ml -> require(ml in 0..WaterRules.MAX_NOTED_ML) })
            },
            reminders = json.optJSONObject("avisos")?.let { r ->
                ReminderEntity(
                    waterEnabled = r.getBoolean("agua"),
                    waterStart = r.minute("aguaDesde"),
                    waterEnd = r.minute("aguaHasta"),
                    waterInterval = r.getInt("aguaCada").also { require(it in WaterRules.INTERVALS) },
                    waterDailyMl = if (r.has("aguaMl")) r.getInt("aguaMl").also { require(it in 500..4000) } else null,
                    waterVibrates = r.getBoolean("aguaVibra"),
                    sleepReminderMinute = if (r.has("suenoHora")) r.minute("suenoHora") else null,
                ).let {
                    // Las copias anteriores a la 0.4.0 no tienen horas de sueño.
                    if (r.has("duermeDesde")) it.copy(asleepFrom = r.minute("duermeDesde"), asleepUntil = r.minute("duermeHasta")) else it
                }.also { value -> require(WaterRules.problem(value.waterPlan().copy(sleep = null)) == null) }
            },
        )
    }

    private fun <T> List<T>.toArray(fill: JSONObject.(T) -> Unit) =
        JSONArray(map { item -> JSONObject().apply { fill(item) } })

    private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
    private fun JSONArray.names() = (0 until length()).map { getString(it) }

    /** Fechas entre 1970 y 2100. */
    private fun JSONObject.day(key: String) = getLong(key).also { require(it in 0L..47_482L) }

    private fun JSONObject.minute(key: String) = getInt(key).also { require(it in 0 until MINUTES_PER_DAY) }

    /** Aplica a la copia los mismos límites que a la carga manual. */
    private fun JSONObject.number(key: String, field: Field): Double? {
        if (!has(key)) return null
        return getDouble(key).also { require(it in field.min..field.max) }
    }
}
