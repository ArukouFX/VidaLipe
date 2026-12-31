package io.github.arukoufx.vidalipe.core

import java.time.LocalDateTime
import java.time.LocalTime

/** Qué comida mostrar según la hora. Es solo una guía visual: no indica a qué hora comer. */
object MealClock {
    private val starts = listOf(
        MealType.LUNCH to 10 * 60 + 30,
        MealType.SNACK to 15 * 60,
        MealType.DINNER to 18 * 60 + 30,
    )

    fun mealAt(minute: MinuteOfDay): MealType =
        starts.lastOrNull { (_, start) -> minute >= start }?.first ?: MealType.BREAKFAST

    /** Próximo momento en que cambia la comida o el día. */
    fun nextChange(now: LocalDateTime): LocalDateTime {
        val minute = now.hour * 60 + now.minute
        val next = starts.firstOrNull { (_, start) -> start > minute }?.second
        return if (next == null) now.toLocalDate().plusDays(1).atStartOfDay()
        else now.toLocalDate().atTime(LocalTime.of(next / 60, next % 60))
    }
}

/** Cuándo recordar la copia manual: es la única que existe. */
object BackupRules {
    const val EVERY_DAYS = 30L
    const val SNOOZE_DAYS = 7L

    /** [since]: día de la última copia o, si nunca hubo una, del primer uso. */
    fun isDue(since: Long, snoozedOn: Long?, today: Long): Boolean =
        today - since >= EVERY_DAYS && (snoozedOn == null || today - snoozedOn >= SNOOZE_DAYS)
}

/** Cuándo volver a pedir la huella o la clave. */
object LockRules {
    /** Margen para usar la cámara o elegir un archivo sin tener que desbloquear otra vez. */
    const val GRACE_MS = 60_000L

    fun mustLock(leftAtMs: Long, nowMs: Long): Boolean = nowMs - leftAtMs !in 0..GRACE_MS
}
