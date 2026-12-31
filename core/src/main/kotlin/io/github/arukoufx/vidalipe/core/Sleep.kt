package io.github.arukoufx.vidalipe.core

import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.roundToInt

/** Una noche. [wakeDay] es el día en que la persona despertó. */
data class SleepNight(val wakeDay: Long, val asleep: MinuteOfDay, val awake: MinuteOfDay)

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
