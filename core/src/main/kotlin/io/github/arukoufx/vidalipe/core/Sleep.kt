package io.github.arukoufx.vidalipe.core

import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.roundToInt

/** Una noche. [wakeDay] es el día en que la persona despertó. */
data class SleepNight(val wakeDay: Long, val asleep: MinuteOfDay, val awake: MinuteOfDay)

/** Horas habituales de sueño. Pueden cruzar la medianoche. A la hora de despertar ya no cuenta como dormida. */
data class SleepHours(val asleep: MinuteOfDay, val awake: MinuteOfDay) {
    operator fun contains(minute: MinuteOfDay): Boolean =
        (minute - asleep).mod(MINUTES_PER_DAY) < (awake - asleep).mod(MINUTES_PER_DAY)
}

data class SleepAverage(val minutes: Int, val nights: Int)

data class SleepReference(val minHours: Int, val maxHours: Int?)

object SleepRules {
    /** Más de 16 horas suele ser una hora mal cargada. */
    private const val MAX_MINUTES = 16 * 60

    /** Duración en minutos. Admite noches que cruzan la medianoche. `null` si las horas no son razonables. */
    fun duration(asleep: MinuteOfDay, awake: MinuteOfDay): Int? =
        (awake - asleep).mod(MINUTES_PER_DAY).takeIf { it in 1..MAX_MINUTES }

    /**
     * Promedio de las noches anotadas en los últimos [days] días.
     * Una noche sin anotar no cuenta como cero: queda afuera.
     */
    fun average(nights: List<SleepNight>, today: Long, days: Int): SleepAverage? {
        val durations = nights.filter { it.wakeDay in (today - days + 1)..today }
            .mapNotNull { duration(it.asleep, it.awake) }
        if (durations.isEmpty()) return null
        return SleepAverage(durations.average().roundToInt(), durations.size)
    }

    /**
     * Horas habituales según las noches de los últimos 14 días, redondeadas a 5 minutos.
     * `null` con menos de tres noches: una sola puede ser una excepción.
     */
    fun usualHours(nights: List<SleepNight>, today: Long): SleepHours? {
        val recent = nights.filter { it.wakeDay in (today - 13)..today && duration(it.asleep, it.awake) != null }
        if (recent.size < 3) return null
        return SleepHours(typical(recent.map { it.asleep }), typical(recent.map { it.awake }))
    }

    /** Promedio alrededor de la primera hora, para que 23:30 y 0:30 den medianoche y no mediodía. */
    private fun typical(times: List<MinuteOfDay>): MinuteOfDay {
        val half = MINUTES_PER_DAY / 2
        val offset = times.map { (it - times.first() + half).mod(MINUTES_PER_DAY) - half }.average()
        return ((times.first() + offset) / 5).roundToInt().times(5).mod(MINUTES_PER_DAY)
    }

    /** Horas recomendadas para personas adultas. Fuente: [Source.CDC_SLEEP]. `null` en menores de 18. */
    fun reference(ageYears: Int): SleepReference? = when {
        ageYears < Safety.ADULT_AGE -> null
        ageYears <= 60 -> SleepReference(7, null)
        ageYears <= 64 -> SleepReference(7, 9)
        else -> SleepReference(7, 8)
    }

    fun nextReminder(minute: MinuteOfDay, now: LocalDateTime): LocalDateTime {
        val today = now.toLocalDate().atTime(LocalTime.of(minute / 60, minute % 60))
        return if (today.isAfter(now)) today else today.plusDays(1)
    }
}
