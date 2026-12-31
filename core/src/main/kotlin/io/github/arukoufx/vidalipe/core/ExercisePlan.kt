package io.github.arukoufx.vidalipe.core

/** Preguntas previas al plan, basadas en [Source.PAR_Q]. Con una sola respuesta afirmativa no hay plan. */
enum class ExerciseRisk {
    HEART_OR_PRESSURE, CHEST_PAIN, DIZZINESS_OR_FALLS, CHRONIC_ILLNESS_OR_MEDICATION, BONE_OR_JOINT, SUPERVISION_ONLY,
}

/** Movimientos con sus repeticiones, tal como los indica la fuente. */
enum class Exercise(val source: Source) {
    SIT_TO_STAND(Source.NHS_STRENGTH),
    MINI_SQUAT(Source.NHS_STRENGTH),
    CALF_RAISE(Source.NHS_STRENGTH),
    WALL_PRESS(Source.NHS_STRENGTH),
    SIDEWAYS_WALK(Source.NHS_BALANCE),
    HEEL_TO_TOE(Source.NHS_BALANCE),
    ONE_LEG_STAND(Source.NHS_BALANCE),
    CHEST_STRETCH(Source.NHS_SITTING),
    UPPER_BODY_TWIST(Source.NHS_SITTING),
    HIP_MARCH(Source.NHS_SITTING),
    ANKLE_STRETCH(Source.NHS_SITTING),
    ARM_CURL(Source.NHS_STRENGTH),
}

enum class SessionType(val exercises: List<Exercise>, val record: WorkoutType) {
    WALK(emptyList(), WorkoutType.WALK),
    STRENGTH(
        listOf(Exercise.SIT_TO_STAND, Exercise.MINI_SQUAT, Exercise.CALF_RAISE, Exercise.WALL_PRESS), WorkoutType.STRENGTH,
    ),
    BALANCE(listOf(Exercise.SIDEWAYS_WALK, Exercise.HEEL_TO_TOE, Exercise.ONE_LEG_STAND), WorkoutType.BALANCE),
    SEATED_MOVES(
        listOf(Exercise.CHEST_STRETCH, Exercise.UPPER_BODY_TWIST, Exercise.HIP_MARCH, Exercise.ANKLE_STRETCH),
        WorkoutType.OTHER,
    ),
    SEATED_STRENGTH(listOf(Exercise.ARM_CURL, Exercise.HIP_MARCH), WorkoutType.STRENGTH),
}

data class Session(val type: SessionType, val minutes: Int)

/** Siete días, de lunes a domingo. Un día vacío es de descanso. */
data class ExercisePlan(val days: List<List<Session>>) {
    val walkingMinutes: Int get() = days.flatten().filter { it.type == SessionType.WALK }.sumOf { it.minutes }
    fun daysWith(type: SessionType): Int = days.count { day -> day.any { it.type == type } }
}

/**
 * Semana sugerida con reglas fijas. Los totales siguen a [Source.WHO_ACTIVITY]; empezar con poco, a
 * [Source.CDC_ACTIVITY]. Los minutos de inicio y cada aumento son [Source.PROJECT_RULE].
 */
object ExercisePlanner {
    const val MAX_WALK_MINUTES = 30
    private const val STEP_MINUTES = 5
    private const val WEEKS_PER_STEP = 2
    private const val ACTIVE_DAYS = 3
    private const val PAUSE_DAYS = 14
    private const val SHORT_SESSION = 10

    private val walkDays = setOf(0, 1, 2, 4, 5)
    private val strengthDays = setOf(1, 4)

    fun isCleared(answers: Set<ExerciseRisk>): Boolean = answers.isEmpty()

    /** `null` si la app no debe proponer ejercicio: hay un bloqueo de [Safety] o falta la autorización. */
    fun plan(person: Person, cleared: Boolean, seated: Boolean, walkMinutes: Int): ExercisePlan? {
        if (!cleared || Safety.check(person) is SafetyDecision.Blocked) return null
        // Tres días de equilibrio desde los 65 años, como indica la OMS. Antes, uno.
        val balanceDays = if (person.ageYears >= 65) setOf(0, 2, 5) else setOf(5)
        return ExercisePlan(
            (0..6).map { day ->
                buildList {
                    if (day in walkDays) {
                        add(if (seated) Session(SessionType.SEATED_MOVES, SHORT_SESSION) else Session(SessionType.WALK, walkMinutes))
                    }
                    if (day in strengthDays) {
                        add(Session(if (seated) SessionType.SEATED_STRENGTH else SessionType.STRENGTH, SHORT_SESSION))
                    }
                    // Los ejercicios de equilibrio son de pie: no van en la opción sentado.
                    if (day in balanceDays && !seated) add(Session(SessionType.BALANCE, SHORT_SESSION))
                }
            },
        )
    }

    /**
     * Minutos por caminata. Sube 5 minutos cada dos semanas con al menos tres días anotados, hasta 30.
     * Después de dos semanas sin registros vuelve al comienzo.
     */
    fun walkMinutes(activity: ActivityLevel?, workouts: List<Workout>, startDay: Long, today: Long): Int {
        val first = when (activity) {
            null, ActivityLevel.LIGHT -> 10
            ActivityLevel.ACTIVE -> 20
            ActivityLevel.VIGOROUS -> 30
        }
        val since = workouts.filter { it.epochDay in startDay..today }
        val last = since.maxOfOrNull { it.epochDay } ?: return first
        if (today - last > PAUSE_DAYS) return first
        // Solo cuentan las semanas desde la última pausa larga.
        val sorted = since.map { it.epochDay }.distinct().sorted()
        val restart = sorted.zipWithNext().lastOrNull { (a, b) -> b - a > PAUSE_DAYS }?.second ?: sorted.first()
        val thisWeek = WorkoutTracking.weekStart(today)
        val activeWeeks = sorted.filter { it >= restart }.groupBy(WorkoutTracking::weekStart)
            .count { (week, days) -> week < thisWeek && days.size >= ACTIVE_DAYS }
        return (first + activeWeeks / WEEKS_PER_STEP * STEP_MINUTES).coerceAtMost(MAX_WALK_MINUTES)
    }
}
