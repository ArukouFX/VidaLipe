package io.github.arukoufx.vidalipe.core

import java.time.LocalDateTime
import java.time.LocalTime

/** Minutos desde la medianoche, de 0 a 1439. */
typealias MinuteOfDay = Int

const val MINUTES_PER_DAY = 24 * 60

data class WaterPlan(
    val startMinute: MinuteOfDay,
    val endMinute: MinuteOfDay,
    val intervalMinutes: Int,
    /** Cantidad diaria elegida por la persona. `null`: solo recordar, sin cantidades. */
    val dailyMl: Int?,
    /** Horas de sueño, en las que nunca suena. `null`: no hay. */
    val sleep: SleepHours? = null,
)

enum class WaterProblem {
    /** La hora final debe ser posterior a la inicial. */
    SCHEDULE,

    /** Todas las alarmas caen en las horas de sueño. */
    ALL_ASLEEP,

    /** Quedarían más de [WaterRules.MAX_DOSE_ML] por toma. */
    DOSE_TOO_LARGE,
}

object WaterRules {
    val INTERVALS = listOf(60, 90, 120, 180)

    /** Tope por toma. Con una toma por hora queda lejos del máximo de 1,4 litros por hora de [Source.NIOSH_WATER]. */
    const val MAX_DOSE_ML = 500

    /** Un vaso, para anotar lo que se toma. */
    const val GLASS_ML = 250

    /** Desde aquí se sugiere consultar: es el mismo tope que la meta propia. */
    const val CONSULT_ML = 4000

    /** Tope de lo anotado en un día, para que un error de dedo no deje un número absurdo. */
    const val MAX_NOTED_ML = 10_000

    /**
     * Bebidas por día, en ml: 80 % del agua total que indica [Source.EFSA_WATER]
     * (2 litros en mujeres y 2,5 en hombres). El resto llega con la comida.
     * `null` si [Safety] bloquea a la persona: con enfermedad renal, por ejemplo, puede haber un límite de líquidos.
     */
    fun referenceMl(person: Person): Int? {
        if (Safety.check(person) is SafetyDecision.Blocked) return null
        return when (person.sex) {
            Sex.FEMALE -> 1600
            Sex.MALE -> 2000
        }
    }

    fun times(plan: WaterPlan): List<MinuteOfDay> =
        if (plan.endMinute < plan.startMinute) emptyList()
        else (plan.startMinute..plan.endMinute step plan.intervalMinutes).filter { plan.sleep?.contains(it) != true }

    /** Cantidad por toma, redondeada hacia arriba a 10 ml. */
    fun doseMl(plan: WaterPlan): Int? {
        val count = times(plan).size
        val daily = plan.dailyMl ?: return null
        if (count == 0) return null
        return (daily + count * 10 - 1) / (count * 10) * 10
    }

    fun problem(plan: WaterPlan): WaterProblem? = when {
        plan.endMinute <= plan.startMinute -> WaterProblem.SCHEDULE
        times(plan).isEmpty() -> WaterProblem.ALL_ASLEEP
        (doseMl(plan) ?: 0) > MAX_DOSE_ML -> WaterProblem.DOSE_TOO_LARGE
        else -> null
    }

    /** Próxima alarma, siempre posterior a [now]. */
    fun next(plan: WaterPlan, now: LocalDateTime): LocalDateTime? {
        val times = times(plan).ifEmpty { return null }
        return (0L..1L).firstNotNullOfOrNull { offset ->
            times.map { now.toLocalDate().plusDays(offset).atTime(LocalTime.of(it / 60, it % 60)) }
                .firstOrNull { it.isAfter(now) }
        }
    }
}
