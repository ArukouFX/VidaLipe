package io.github.arukoufx.vidalipe.ui

import android.Manifest
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.net.toUri
import io.github.arukoufx.vidalipe.AppState
import io.github.arukoufx.vidalipe.AppViewModel
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.core.MinuteOfDay
import io.github.arukoufx.vidalipe.core.Origin
import io.github.arukoufx.vidalipe.core.SleepNight
import io.github.arukoufx.vidalipe.core.SleepRules
import io.github.arukoufx.vidalipe.core.Source
import io.github.arukoufx.vidalipe.core.WaterProblem
import io.github.arukoufx.vidalipe.core.WaterRules
import io.github.arukoufx.vidalipe.data.ReminderEntity
import io.github.arukoufx.vidalipe.data.SleepEntity
import io.github.arukoufx.vidalipe.reminders.Reminders
import kotlin.math.roundToInt

/** Elige una hora con el reloj del sistema, que ya conoce la persona. */
@Composable
fun TimeRow(label: String, minute: MinuteOfDay?, onChange: (MinuteOfDay) -> Unit) {
    val context = LocalContext.current
    NavRow(label, minute?.let { timeText(it) } ?: stringResource(R.string.time_choose), R.drawable.ic_clock) {
        val start = minute ?: (8 * 60)
        TimePickerDialog(
            context, { _, hour, min -> onChange(hour * 60 + min) },
            start / 60, start % 60, DateFormat.is24HourFormat(context),
        ).show()
    }
}

/** Pide el permiso de notificaciones (Android 13 o posterior) y después ejecuta la acción. */
@Composable
private fun rememberNotificationRequest(onDenied: () -> Unit, onGranted: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onGranted() else onDenied()
    }
    return {
        val needed = Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS,
        ) != PackageManager.PERMISSION_GRANTED
        if (needed) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else onGranted()
    }
}

@Composable
fun WaterScreen(state: AppState, viewModel: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val saved = state.stored.reminders ?: ReminderEntity()
    val reference = state.person?.let(WaterRules::referenceMl)
    var amount by rememberSaveable { mutableStateOf(saved.waterDailyMl?.let { (it / 1000.0).text() }.orEmpty()) }
    var start by rememberSaveable { mutableIntStateOf(saved.waterStart) }
    var end by rememberSaveable { mutableIntStateOf(saved.waterEnd) }
    var interval by rememberSaveable { mutableIntStateOf(saved.waterInterval) }
    var asleep by rememberSaveable { mutableIntStateOf(saved.asleepFrom) }
    var awake by rememberSaveable { mutableIntStateOf(saved.asleepUntil) }
    val usual = SleepRules.usualHours(state.stored.sleep.map { SleepNight(it.wakeDay, it.asleep, it.awake) }, state.today)
    var vibrates by rememberSaveable { mutableStateOf(saved.waterVibrates) }
    var sound by rememberSaveable { mutableStateOf(saved.waterSound) }
    var denied by rememberSaveable { mutableStateOf(false) }

    val amountError = fieldError(Field.WATER_LITERS, amount, false)
    val draft = saved.copy(
        waterEnabled = true, waterStart = start, waterEnd = end, waterInterval = interval,
        waterDailyMl = valueOf(Field.WATER_LITERS, amount)?.let { (it * 1000).roundToInt() },
        waterVibrates = vibrates, waterSound = sound, asleepFrom = asleep, asleepUntil = awake,
    )
    val problem = WaterRules.problem(draft.waterPlan())
    val activate = rememberNotificationRequest({ denied = true }) {
        denied = false
        viewModel.saveReminders(draft, R.string.water_notice_on)
    }

    Page(stringResource(R.string.water_title), onBack, R.drawable.ic_water) {
        Panel {
            CardTitle(
                R.drawable.ic_alarm, stringResource(if (saved.waterEnabled) R.string.water_on else R.string.water_off),
            )
            if (saved.waterEnabled) {
                OtherButton(stringResource(R.string.water_turn_off)) {
                    viewModel.saveReminders(saved.copy(waterEnabled = false))
                }
            }
        }

        SectionTitle(stringResource(R.string.water_amount_title), R.drawable.ic_water)
        if (reference != null) {
            Panel {
                Text(stringResource(R.string.water_reference, (reference / 1000.0).text()), style = MaterialTheme.typography.titleLarge)
                OriginTag(Origin.ESTIMATED)
                OtherButton(stringResource(R.string.water_use_reference)) { amount = (reference / 1000.0).text() }
                Details {
                    Body(stringResource(R.string.water_reference_text))
                    Note(stringResource(R.string.source, Source.EFSA_WATER.citation))
                }
            }
            Note(stringResource(R.string.water_care))
        } else {
            Callout(stringResource(R.string.blocked_title)) { Body(stringResource(R.string.water_blocked)) }
        }
        NumberField(
            stringResource(R.string.field_water_liters), amount, amountError, stringResource(R.string.water_amount_help),
        ) { amount = it }

        Column(Modifier.selectableGroup()) {
            SectionTitle(stringResource(R.string.water_interval_title), R.drawable.ic_clock)
            WaterRules.INTERVALS.forEach {
                ChoiceRow(durationText(it), selected = interval == it) { interval = it }
            }
        }
        TimeRow(stringResource(R.string.water_start), start) { start = it }
        TimeRow(stringResource(R.string.water_end), end) { end = it }

        SectionTitle(stringResource(R.string.water_sleep_title), R.drawable.ic_sleep)
        Body(stringResource(R.string.water_sleep_text))
        TimeRow(stringResource(R.string.water_sleep_from), asleep) { asleep = it }
        TimeRow(stringResource(R.string.water_sleep_until), awake) { awake = it }
        if (usual != null && (usual.asleep != asleep || usual.awake != awake)) {
            OtherButton(stringResource(R.string.water_sleep_usual, timeText(usual.asleep), timeText(usual.awake))) {
                asleep = usual.asleep
                awake = usual.awake
            }
        }

        when (problem) {
            WaterProblem.SCHEDULE -> ErrorText(stringResource(R.string.water_problem_schedule))
            WaterProblem.ALL_ASLEEP -> ErrorText(stringResource(R.string.water_problem_asleep))
            WaterProblem.DOSE_TOO_LARGE -> ErrorText(stringResource(R.string.water_problem_dose, WaterRules.MAX_DOSE_ML))
            null -> Panel {
                Body(stringResource(R.string.water_summary, WaterRules.times(draft.waterPlan()).size))
                WaterRules.doseMl(draft.waterPlan())?.let { Body(stringResource(R.string.water_dose, it)) }
            }
        }

        SectionTitle(stringResource(R.string.water_sound_title), R.drawable.ic_music)
        SoundPicker(sound) { sound = it }
        CheckRow(stringResource(R.string.water_vibrate), checked = vibrates) { vibrates = it }
        Details { Note(stringResource(R.string.water_sound_note)) }

        if (denied) ErrorText(stringResource(R.string.notifications_denied))
        AlarmPermissions(context)
        MainButton(
            stringResource(if (saved.waterEnabled) R.string.water_save else R.string.water_turn_on),
            enabled = problem == null && amountError == null,
            onClick = activate,
        )
        Note(stringResource(R.string.water_battery))
    }
}

/** Accesos a los permisos especiales que el teléfono puede tener apagados. */
@Composable
private fun AlarmPermissions(context: Context) {
    val app = "package:${context.packageName}".toUri()
    if (Build.VERSION.SDK_INT >= 31 && !Reminders.canUseExactAlarms(context)) {
        Body(stringResource(R.string.permission_exact))
        OtherButton(stringResource(R.string.permission_open)) {
            runCatching { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, app)) }
        }
    }
    if (Build.VERSION.SDK_INT >= 34 &&
        !context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
    ) {
        Body(stringResource(R.string.permission_full_screen))
        OtherButton(stringResource(R.string.permission_open)) {
            runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, app)) }
        }
    }
}

@Composable
private fun SoundPicker(sound: String?, onChange: (String?) -> Unit) {
    val context = LocalContext.current
    val ringtone = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == android.app.Activity.RESULT_OK && data != null) {
            val uri = IntentCompat.getParcelableExtra(data, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            onChange(uri?.toString())
        }
    }
    val music = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            // Permiso de lectura solo para este archivo, que se conserva al reiniciar.
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }.onSuccess { onChange(uri.toString()) }
        }
    }
    Body(stringResource(if (sound == null) R.string.water_sound_default else R.string.water_sound_chosen))
    val title = stringResource(R.string.water_pick_tone)
    OtherButton(title, icon = R.drawable.ic_alarm) {
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, title)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, sound?.toUri())
        runCatching { ringtone.launch(intent) }
    }
    OtherButton(stringResource(R.string.water_pick_music), icon = R.drawable.ic_music) { runCatching { music.launch(arrayOf("audio/*")) } }
}

@Composable
fun durationText(minutes: Int): String = when {
    minutes < 60 -> stringResource(R.string.duration_minutes, minutes)
    minutes % 60 == 0 -> stringResource(R.string.duration_hours, minutes / 60)
    else -> stringResource(R.string.duration_both, minutes / 60, minutes % 60)
}

@Composable
fun SleepScreen(state: AppState, viewModel: AppViewModel, onBack: () -> Unit) {
    var day by rememberSaveable { mutableLongStateOf(state.today) }
    var asleep by rememberSaveable { mutableStateOf<Int?>(null) }
    var awake by rememberSaveable { mutableStateOf<Int?>(null) }
    var tried by rememberSaveable { mutableStateOf(false) }
    var denied by rememberSaveable { mutableStateOf(false) }
    var toDelete by rememberSaveable { mutableLongStateOf(-1L) }
    var pendingReminder by rememberSaveable { mutableIntStateOf(0) }
    val nights = state.stored.sleep
    val reminders = state.stored.reminders ?: ReminderEntity()
    val saveReminder = rememberNotificationRequest({ denied = true }) {
        denied = false
        viewModel.saveReminders(reminders.copy(sleepReminderMinute = pendingReminder), R.string.sleep_notice_on)
    }

    ListPage(stringResource(R.string.sleep_title), onBack, R.drawable.ic_sleep) {
        item { SleepAverages(state) }
        item {
            Column(Modifier.selectableGroup()) {
                SectionTitle(stringResource(R.string.sleep_add), R.drawable.ic_add)
                ChoiceRow(stringResource(R.string.sleep_today), selected = day == state.today) { day = state.today }
                ChoiceRow(stringResource(R.string.sleep_yesterday), selected = day == state.today - 1) { day = state.today - 1 }
            }
        }
        item { TimeRow(stringResource(R.string.sleep_asleep), asleep) { asleep = it } }
        item { TimeRow(stringResource(R.string.sleep_awake), awake) { awake = it } }
        item {
            val from = asleep
            val to = awake
            val minutes = if (from != null && to != null) SleepRules.duration(from, to) else null
            Column {
                if (minutes != null) Body(stringResource(R.string.sleep_duration, durationText(minutes)))
                if (from != null && to != null && minutes == null) ErrorText(stringResource(R.string.sleep_invalid))
                if (tried && (from == null || to == null)) ErrorText(stringResource(R.string.sleep_missing))
                if (nights.any { it.wakeDay == day }) Note(stringResource(R.string.sleep_replaces))
                MainButton(stringResource(R.string.save)) {
                    tried = true
                    if (from != null && to != null && minutes != null) {
                        viewModel.addSleep(SleepEntity(day, from, to))
                        asleep = null
                        awake = null
                        tried = false
                    }
                }
            }
        }
        item {
            SectionTitle(stringResource(R.string.sleep_reminder_title), R.drawable.ic_alarm)
            Body(stringResource(R.string.sleep_reminder_text))
        }
        item {
            TimeRow(stringResource(R.string.sleep_reminder_time), reminders.sleepReminderMinute) {
                pendingReminder = it
                saveReminder()
            }
        }
        if (denied) item { ErrorText(stringResource(R.string.notifications_denied)) }
        if (reminders.sleepReminderMinute != null) {
            item {
                OtherButton(stringResource(R.string.sleep_reminder_off)) {
                    viewModel.saveReminders(reminders.copy(sleepReminderMinute = null))
                }
            }
        }
        if (nights.isNotEmpty()) item { SectionTitle(stringResource(R.string.tracking_records)) }
        items(nights.asReversed(), key = { it.wakeDay }) { night ->
            val minutes = SleepRules.duration(night.asleep, night.awake) ?: 0
            RecordRow(
                durationText(minutes),
                stringResource(R.string.sleep_record, dateText(night.wakeDay), timeText(night.asleep), timeText(night.awake)),
            ) { toDelete = night.wakeDay }
        }
    }
    if (toDelete >= 0) {
        ConfirmDialog(
            stringResource(R.string.delete_record_title), stringResource(R.string.delete_record_text),
            stringResource(R.string.delete), { toDelete = -1L },
        ) { viewModel.deleteSleep(toDelete) }
    }
}

@Composable
private fun SleepAverages(state: AppState) = Panel {
    val nights = state.stored.sleep.map { SleepNight(it.wakeDay, it.asleep, it.awake) }
    val week = SleepRules.average(nights, state.today, 7)
    val month = SleepRules.average(nights, state.today, 30)
    CardTitle(R.drawable.ic_sleep, stringResource(R.string.sleep_average_title), if (month == null) null else Origin.NOTED)
    if (month == null) {
        Body(stringResource(R.string.sleep_none))
    } else {
        if (week != null) {
            Text(durationText(week.minutes), style = MaterialTheme.typography.displaySmall)
            Note(stringResource(R.string.sleep_average_week, week.nights))
        }
        Body(stringResource(R.string.sleep_average_month, durationText(month.minutes), month.nights))
        Note(stringResource(R.string.sleep_not_zero))
    }
    val reference = state.person?.let { SleepRules.reference(it.ageYears) }
    if (reference != null) {
        val max = reference.maxHours
        Body(
            if (max == null) stringResource(R.string.sleep_reference_min, reference.minHours)
            else stringResource(R.string.sleep_reference_range, reference.minHours, max),
        )
        Note(stringResource(R.string.source, Source.CDC_SLEEP.citation))
    }
}
