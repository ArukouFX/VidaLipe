package io.github.arukoufx.vidalipe.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import io.github.arukoufx.vidalipe.MainActivity
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.VidaApp
import io.github.arukoufx.vidalipe.core.SleepRules
import io.github.arukoufx.vidalipe.core.WaterRules
import io.github.arukoufx.vidalipe.data.ReminderEntity
import io.github.arukoufx.vidalipe.widget.TodayWidget
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Programa la alarma de agua y el recordatorio de sueño. Cada aviso deja programado el siguiente. */
object Reminders {
    const val ACTION_WATER = "io.github.arukoufx.vidalipe.WATER"
    const val ACTION_SLEEP = "io.github.arukoufx.vidalipe.SLEEP"
    const val CHANNEL_WATER = "water"
    const val CHANNEL_SLEEP = "sleep"
    const val NOTIFICATION_WATER = 1
    const val NOTIFICATION_SLEEP = 2
    const val SNOOZE_MINUTES = 10L

    fun canUseExactAlarms(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun schedule(context: Context, settings: ReminderEntity?, now: LocalDateTime = LocalDateTime.now()) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val water = pending(context, ACTION_WATER)
        val sleep = pending(context, ACTION_SLEEP)
        manager.cancel(water)
        manager.cancel(sleep)

        val nextWater = settings?.takeIf { it.waterEnabled }?.let { WaterRules.next(it.waterPlan(), now) }
        if (nextWater != null) alarmAt(context, manager, nextWater, water)

        val sleepMinute = settings?.sleepReminderMinute
        if (sleepMinute != null) {
            // Aviso discreto: no necesita hora exacta.
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, SleepRules.nextReminder(sleepMinute, now).millis(), sleep,
            )
        }
    }

    fun snoozeWater(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java)
        // La próxima alarma normal se vuelve a programar cuando suene esta.
        alarmAt(context, manager, LocalDateTime.now().plusMinutes(SNOOZE_MINUTES), pending(context, ACTION_WATER))
    }

    /** `setAlarmClock` suena a la hora justa aunque el teléfono esté en reposo, igual que un despertador. */
    private fun alarmAt(context: Context, manager: AlarmManager, time: LocalDateTime, intent: PendingIntent) {
        if (canUseExactAlarms(context)) {
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(time.millis(), openApp(context)), intent)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time.millis(), intent)
        }
    }

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_WATER, context.getString(R.string.water_title), NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                // El sonido y la vibración los maneja WaterAlarmService.
                setSound(null, null)
                enableVibration(false)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SLEEP, context.getString(R.string.sleep_title), NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
    }

    fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun pending(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
        context, 0, Intent(context, ReminderReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun LocalDateTime.millis() = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}

/** Recibe las alarmas. También las reprograma al reiniciar, actualizar la app o cambiar la hora. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val result = goAsync()
        val app = context.applicationContext as VidaApp
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val settings = app.repository.dao.reminders().first()
                when (action) {
                    // También frena una alarma pospuesta o atrasada que cae en las horas de sueño.
                    Reminders.ACTION_WATER -> if (settings?.waterEnabled == true && !isAsleep(settings)) {
                        ContextCompat.startForegroundService(app, Intent(app, WaterAlarmService::class.java))
                    }
                    Reminders.ACTION_SLEEP -> if (settings?.sleepReminderMinute != null) notifySleep(app)
                }
                Reminders.schedule(app, settings)
                TodayWidget.refresh(app)
            } finally {
                result.finish()
            }
        }
    }

    private fun isAsleep(settings: ReminderEntity): Boolean =
        LocalTime.now().let { it.hour * 60 + it.minute } in settings.sleepHours()

    private fun notifySleep(context: Context) {
        Reminders.createChannels(context)
        val notification = NotificationCompat.Builder(context, Reminders.CHANNEL_SLEEP)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.sleep_title))
            .setContentText(context.getString(R.string.sleep_notification))
            .setContentIntent(Reminders.openApp(context))
            .setAutoCancel(true)
            .build()
        // Sin permiso de notificaciones el sistema lo descarta, sin error.
        context.getSystemService(NotificationManager::class.java).notify(Reminders.NOTIFICATION_SLEEP, notification)
    }
}
