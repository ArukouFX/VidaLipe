package io.github.arukoufx.vidalipe.reminders

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.VidaApp
import io.github.arukoufx.vidalipe.core.WaterRules
import io.github.arukoufx.vidalipe.data.ReminderEntity
import io.github.arukoufx.vidalipe.ui.MainButton
import io.github.arukoufx.vidalipe.ui.OtherButton
import io.github.arukoufx.vidalipe.ui.Page
import io.github.arukoufx.vidalipe.ui.Body
import io.github.arukoufx.vidalipe.ui.VidaTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Suena y vibra hasta que la persona responde, con un máximo de un minuto. */
class WaterAlarmService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var player: MediaPlayer? = null
    private val vibrator by lazy { getSystemService(Vibrator::class.java) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopSelf()
            ACTION_SNOOZE -> {
                Reminders.snoozeWater(this)
                stopSelf()
            }
            else -> if (!ringing.value) ring()
        }
        return START_NOT_STICKY
    }

    private fun ring() {
        Reminders.createChannels(this)
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        ServiceCompat.startForeground(this, Reminders.NOTIFICATION_WATER, notification(null, ringing = true), type)
        ringing.value = true
        scope.launch {
            val settings = (application as VidaApp).repository.dao.reminders().first()
            val dose = settings?.let { WaterRules.doseMl(it.waterPlan())?.coerceAtMost(WaterRules.MAX_DOSE_ML) }
            getSystemService(NotificationManager::class.java)
                .notify(Reminders.NOTIFICATION_WATER, notification(dose, ringing = true))
            if (settings?.waterVibrates != false) vibrate()
            val inCall = getSystemService(AudioManager::class.java).mode != AudioManager.MODE_NORMAL
            if (!inCall) play(settings)
            delay(MAX_RING_MS)
            // Si nadie respondió, deja un aviso silencioso.
            ServiceCompat.stopForeground(this@WaterAlarmService, ServiceCompat.STOP_FOREGROUND_REMOVE)
            getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_MISSED, notification(dose, ringing = false))
            stopSelf()
        }
    }

    private suspend fun play(settings: ReminderEntity?) {
        val chosen = settings?.waterSound?.let(Uri::parse)
        val fallback = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        // Si la música elegida ya no existe, usa el tono de alarma del teléfono.
        val current = listOfNotNull(chosen, fallback).firstNotNullOfOrNull(::prepare) ?: return
        player = current
        current.start()
        // Empieza bajo y sube en diez segundos, para no sobresaltar.
        for (step in 2..10) {
            delay(1000)
            current.setVolume(step / 10f, step / 10f)
        }
    }

    private fun prepare(uri: Uri): MediaPlayer? {
        val candidate = MediaPlayer()
        return try {
            candidate.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
            )
            candidate.setDataSource(this, uri)
            candidate.isLooping = true
            candidate.setVolume(0.1f, 0.1f)
            candidate.prepare()
            candidate
        } catch (_: Exception) {
            candidate.release()
            null
        }
    }

    private fun vibrate() {
        if (!vibrator.hasVibrator()) return
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 500, 1500), 0)
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        @Suppress("DEPRECATION")
        vibrator.vibrate(effect, attributes)
    }

    private fun notification(dose: Int?, ringing: Boolean): Notification {
        val builder = NotificationCompat.Builder(this, Reminders.CHANNEL_WATER)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.water_alarm_title))
            .setContentText(dose?.let { getString(R.string.water_dose, it) })
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        if (!ringing) return builder.setContentIntent(Reminders.openApp(this)).setAutoCancel(true).build()
        val screen = PendingIntent.getActivity(
            this, 1,
            Intent(this, WaterAlarmActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_DOSE, dose ?: 0),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return builder.setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setContentIntent(screen)
            .setFullScreenIntent(screen, true)
            .addAction(0, getString(R.string.water_stop), command(ACTION_STOP, 2))
            .addAction(0, getString(R.string.water_snooze), command(ACTION_SNOOZE, 3))
            .build()
    }

    private fun command(action: String, code: Int): PendingIntent = PendingIntent.getService(
        this, code, Intent(this, WaterAlarmService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    override fun onDestroy() {
        ringing.value = false
        scope.cancel()
        vibrator.cancel()
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "stop"
        const val ACTION_SNOOZE = "snooze"
        const val EXTRA_DOSE = "dose"
        private const val MAX_RING_MS = 60_000L
        private const val NOTIFICATION_MISSED = 3

        /** La pantalla de alarma se cierra sola cuando deja de sonar. */
        val ringing = MutableStateFlow(false)

        fun send(context: Context, action: String) {
            context.startService(Intent(context, WaterAlarmService::class.java).setAction(action))
        }
    }
}

/** Pantalla que aparece sobre el bloqueo. No muestra datos de salud. */
class WaterAlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        val dose = intent.getIntExtra(WaterAlarmService.EXTRA_DOSE, 0)
        setContent {
            val ringing by WaterAlarmService.ringing.collectAsStateWithLifecycle()
            LaunchedEffect(ringing) { if (!ringing) finish() }
            VidaTheme(softColors = false) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.safeDrawingPadding()) {
                    Page(stringResource(R.string.water_alarm_title), null, R.drawable.ic_water) {
                        if (dose > 0) Body(stringResource(R.string.water_dose, dose))
                        MainButton(stringResource(R.string.water_stop)) {
                            WaterAlarmService.send(this@WaterAlarmActivity, WaterAlarmService.ACTION_STOP)
                        }
                        OtherButton(stringResource(R.string.water_snooze)) {
                            WaterAlarmService.send(this@WaterAlarmActivity, WaterAlarmService.ACTION_SNOOZE)
                        }
                    }
                    }
                }
            }
        }
    }
}
