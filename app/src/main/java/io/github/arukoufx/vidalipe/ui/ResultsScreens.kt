package io.github.arukoufx.vidalipe.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.arukoufx.vidalipe.AppState
import io.github.arukoufx.vidalipe.AppViewModel
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.BlockReason
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.core.Goal
import io.github.arukoufx.vidalipe.core.MealClock
import io.github.arukoufx.vidalipe.core.MealSlot
import io.github.arukoufx.vidalipe.core.MenuResult
import io.github.arukoufx.vidalipe.core.Origin
import io.github.arukoufx.vidalipe.core.Results
import io.github.arukoufx.vidalipe.core.SleepRules
import io.github.arukoufx.vidalipe.core.Source
import io.github.arukoufx.vidalipe.core.WaterRules
import java.time.LocalDateTime
import kotlin.math.roundToInt

/** «Hoy»: qué toca en el día. Cada fila muestra un solo dato y abre su sección. */
@Composable
fun HomeScreen(
    state: AppState, viewModel: AppViewModel, open: (Screen) -> Unit,
) = Page(stringResource(R.string.tab_home), null, R.drawable.ic_home, brand = true) {
    Text(
        stringResource(R.string.today_date, weekdayText(state.today), dateText(state.today)),
        style = MaterialTheme.typography.titleMedium,
    )
    val backupDue by viewModel.backupDue.collectAsStateWithLifecycle()
    if (backupDue) {
        Panel {
            CardTitle(R.drawable.ic_save, stringResource(R.string.backup_title))
            Body(stringResource(R.string.backup_text))
            MainButton(stringResource(R.string.backup_go)) { open(Screen.DATA) }
            OtherButton(stringResource(R.string.backup_later)) { viewModel.snoozeBackup() }
        }
    }
    val now = currentTime()
    NextMeal(state, now, open)
    WaterCard(state, viewModel, now, open)

    val night = state.stored.sleep.firstOrNull { it.wakeDay == state.today }
    val slept = night?.let { SleepRules.duration(it.asleep, it.awake) }
    Panel({ open(Screen.SLEEP) }) {
        CardTitle(R.drawable.ic_sleep, stringResource(R.string.today_sleep), if (slept == null) null else Origin.NOTED, true)
        if (slept == null) Body(stringResource(R.string.today_sleep_none))
        else {
            Text(durationText(slept), style = MaterialTheme.typography.displaySmall)
            Note(stringResource(R.string.today_sleep_times, timeText(night.asleep), timeText(night.awake)))
        }
    }

    val minutes = state.stored.workouts.filter { it.epochDay == state.today }.sumOf { it.minutes }
    val next = state.todaySessions.firstOrNull { !state.isDone(it) }
    Panel({ open(if (state.exercisePlan == null) Screen.WORKOUT else Screen.PLAN) }) {
        CardTitle(R.drawable.ic_walk, stringResource(R.string.workout_title), if (minutes == 0) null else Origin.NOTED, true)
        if (next != null) {
            Text(stringResource(next.type.label()), style = MaterialTheme.typography.displaySmall)
            Body(stringResource(R.string.today_workout_next, next.minutes))
            if (minutes > 0) Note(stringResource(R.string.today_workout_noted, minutes))
        } else if (minutes == 0) Body(stringResource(R.string.today_workout_empty))
        else Text(stringResource(R.string.duration_minutes, minutes), style = MaterialTheme.typography.displaySmall)
    }
    MainButton(stringResource(R.string.measure_title), icon = R.drawable.ic_add) { open(Screen.MEASURE) }
    Note(stringResource(R.string.home_disclaimer))
}

/** La hora, al día mientras la pantalla está a la vista. */
@Composable
private fun currentTime(): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    val context = LocalContext.current
    LifecycleResumeEffect(context) {
        now = LocalDateTime.now()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                now = LocalDateTime.now()
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_TIME_TICK))
        onPauseOrDispose { context.unregisterReceiver(receiver) }
    }
    return now
}

@Composable
private fun NextMeal(state: AppState, now: LocalDateTime, open: (Screen) -> Unit) = Panel({ open(Screen.MENU) }) {
    val type = MealClock.mealAt(now.hour * 60 + now.minute)
    if (state.usesOwnPlan) {
        CardTitle(type.icon(), stringResource(R.string.today_meal), tappable = true)
        Text(stringResource(type.label()), style = MaterialTheme.typography.displaySmall)
        Body(state.ownPlan[MealSlot(state.weekday, type)]?.lines()?.joinToString(", ") ?: stringResource(R.string.own_empty_meal))
        return@Panel
    }
    val menu = state.menu
    if (menu !is MenuResult.Ready) {
        CardTitle(R.drawable.ic_menu, stringResource(R.string.today_meal), tappable = true)
        val text = if (state.results is Results.Blocked) R.string.today_menu_blocked else R.string.menu_not_enough_title
        Body(stringResource(text))
        return@Panel
    }
    val day = menu.days[state.weekday]
    val meal = day.meals.first { it.type == type }
    CardTitle(meal.type.icon(), stringResource(R.string.today_meal), tappable = true)
    Text(stringResource(meal.type.label()), style = MaterialTheme.typography.displaySmall)
    Body(meal.portions.map { stringResource(it.food.label()) }.joinToString(", "))
}

@Composable
private fun WaterCard(state: AppState, viewModel: AppViewModel, now: LocalDateTime, open: (Screen) -> Unit) = Panel {
    val noted = state.waterToday
    val goal = state.waterGoal
    CardTitle(R.drawable.ic_water, stringResource(R.string.today_water), Origin.NOTED)
    val amount = (noted / 1000.0).text(2)
    Text(
        if (goal == null) stringResource(R.string.liters, amount)
        else stringResource(R.string.today_water_amount, amount, (goal / 1000.0).text(2)),
        style = MaterialTheme.typography.displaySmall,
    )
    if (goal != null) ProgressBar(noted / goal.toFloat())
    if (noted >= WaterRules.CONSULT_ML) Body(stringResource(R.string.today_water_consult))
    MainButton(stringResource(R.string.today_water_add, WaterRules.GLASS_ML), icon = R.drawable.ic_add) {
        viewModel.addWater(WaterRules.GLASS_ML)
    }
    if (noted > 0) OtherButton(stringResource(R.string.today_water_undo)) { viewModel.addWater(-WaterRules.GLASS_ML) }
    val next = state.stored.reminders?.takeIf { it.waterEnabled }?.let { WaterRules.next(it.waterPlan(), now) }
    NavRow(
        stringResource(R.string.today_water_alarm),
        next?.let { timeText(it.hour * 60 + it.minute) } ?: stringResource(R.string.lock_off),
        R.drawable.ic_alarm,
    ) { open(Screen.WATER) }
}

@Composable
fun BlockedPanel(reasons: List<BlockReason>) = Callout(stringResource(R.string.blocked_title)) {
    Body(stringResource(R.string.blocked_intro))
    reasons.forEach { Body(stringResource(it.label())) }
    Body(stringResource(R.string.blocked_outro))
}

@Composable
fun ResultsScreen(state: AppState, viewModel: AppViewModel, open: (Screen) -> Unit, onBack: () -> Unit) =
    Page(stringResource(R.string.results_title), onBack, R.drawable.ic_results) {
        when (val results = state.results) {
            null -> Body(stringResource(R.string.measure_empty))
            is Results.Blocked -> BlockedPanel(results.reasons)
            is Results.Ready -> ReadyResults(state, results, viewModel, open)
        }
    }

@Composable
private fun ReadyResults(state: AppState, results: Results.Ready, viewModel: AppViewModel, open: (Screen) -> Unit) {
    val weight = state.latestWeight ?: return
    val person = state.person ?: return
    Body(
        stringResource(
            R.string.results_with, person.weightKg.text(), dateText(weight.epochDay), person.heightCm.text(),
        ),
    )
    if (results.referrals.isNotEmpty()) {
        Callout(stringResource(R.string.referral_title)) {
            results.referrals.forEach { Body(stringResource(it.label())) }
        }
    }
    val bmi = results.bmi.value
    val bmiText = stringResource(results.bmi.band.summary())
    ResultPanel(
        stringResource(R.string.bmi_title), bmi.text(), Origin.CALCULATED, R.drawable.ic_bmi, bmiText,
        listOf(stringResource(results.bmi.band.explanation()), stringResource(R.string.bmi_limits)),
        Source.WHO_BMI,
    ) { RangeBar(bmi, 18.5, 25.0, 15.0, 40.0, bmiText) }
    val waist = results.waist
    if (waist != null) {
        val waistText = stringResource(waist.band.summary())
        ResultPanel(
            stringResource(R.string.waist_title),
            stringResource(R.string.waist_value, (waist.ratio * 100).roundToInt()),
            Origin.CALCULATED, R.drawable.ic_waist, waistText,
            listOf(stringResource(waist.band.explanation())), Source.NICE_WAIST,
        ) { RangeBar(waist.ratio, 0.4, 0.5, 0.3, 0.8, waistText) }
    } else if (state.latestWaist == null) {
        Note(stringResource(R.string.waist_add))
    }
    val energy = results.energy
    ResultPanel(
        stringResource(R.string.energy_title),
        stringResource(R.string.energy_value, energy.dailyLowKcal, energy.dailyHighKcal),
        Origin.ESTIMATED, R.drawable.ic_energy,
        listOfNotNull(
            if (energy.assumedActivity) stringResource(R.string.energy_assumed) else null,
            if (energy.outsideStudiedAges) stringResource(R.string.energy_age) else null,
        ).joinToString(" ").ifEmpty { null },
        listOf(stringResource(R.string.energy_text, energy.restingKcal)),
        Source.MIFFLIN, Source.FAO_ENERGY,
    )
    if (energy.assumedActivity) {
        OtherButton(stringResource(R.string.activity_choose), icon = R.drawable.ic_walk) { open(Screen.ACTIVITY) }
    }
    ResultPanel(
        stringResource(R.string.protein_title),
        stringResource(R.string.protein_value, results.proteinReferenceGrams),
        Origin.ESTIMATED, R.drawable.ic_protein, stringResource(R.string.protein_summary),
        listOf(stringResource(R.string.protein_text)), Source.WHO_PROTEIN,
    )
    ReportResults(state, results)

    SectionTitle(stringResource(R.string.goal_title), R.drawable.ic_goal)
    if (results.lossUnavailable.isEmpty()) {
        Column(Modifier.selectableGroup()) {
            ChoiceRow(
                stringResource(R.string.goal_maintain), stringResource(R.string.goal_maintain_detail),
                results.target.goal == Goal.MAINTAIN,
            ) { viewModel.updateProfile { copy(goal = Goal.MAINTAIN) } }
            ChoiceRow(
                stringResource(R.string.goal_lose), stringResource(R.string.goal_lose_detail),
                results.target.goal == Goal.LOSE_GRADUALLY,
            ) { viewModel.updateProfile { copy(goal = Goal.LOSE_GRADUALLY) } }
        }
    }
    Panel {
        Body(stringResource(R.string.goal_target, results.target.kcal))
        OriginTag(Origin.ESTIMATED)
        if (results.lossUnavailable.isNotEmpty()) {
            Body(stringResource(R.string.loss_title) + ".")
            results.lossUnavailable.forEach { Note(stringResource(it.label())) }
        }
        Details {
            Body(stringResource(R.string.goal_floor, results.target.floorKcal))
            Note(stringResource(R.string.source, Source.AHA_WEIGHT.citation))
        }
    }
    MainButton(stringResource(R.string.menu_title), icon = R.drawable.ic_menu) { open(Screen.MENU) }
}

@Composable
private fun ReportResults(state: AppState, results: Results.Ready) {
    val report = state.latestReport ?: return
    val percent = stringResource(R.string.percent_value)
    SectionTitle(stringResource(R.string.report_title), R.drawable.ic_report)
    Panel {
        Note(dateText(report.epochDay))
        OriginTag(Origin.REPORTED)
        report.bodyFatPercent?.let { value ->
            val mass = results.fatMassKg?.let { " " + stringResource(R.string.report_fat_mass, it.text()) }.orEmpty()
            ReportLine(R.string.report_name_fat, percent.format(value.text()), stringResource(R.string.report_fat) + mass)
        }
        report.muscleMassKg?.let {
            ReportLine(R.string.report_name_muscle, stringResource(R.string.kilograms, it.text()), stringResource(R.string.report_muscle))
        }
        report.waterPercent?.let {
            ReportLine(R.string.report_name_water, percent.format(it.text()), stringResource(R.string.report_water))
        }
        report.extras[Field.BODY_WATER_L]?.let { liters ->
            // Un litro de agua pesa casi un kilo: el porcentaje sale del peso de la misma medición.
            val share = report.weightKg?.let { " " + stringResource(R.string.report_water_share, (liters / it * 100).roundToInt()) }.orEmpty()
            ReportLine(R.string.report_name_water, stringResource(R.string.liters, liters.text()), stringResource(R.string.report_water_liters) + share)
        }
        report.visceralFatLevel?.let {
            ReportLine(R.string.report_name_visceral, it.text(), stringResource(R.string.report_visceral))
        }
        report.restingKcal?.let {
            ReportLine(R.string.report_name_resting, stringResource(R.string.kcal_value, it.roundToInt()), stringResource(R.string.report_resting))
        }
        if ((report.extras - Field.BODY_WATER_L).isNotEmpty()) {
            Details(stringResource(R.string.report_extras)) {
                (Field.reportExtras - Field.BODY_WATER_L).forEach { field ->
                    report.extras[field]?.let { Body(stringResource(field.label()) + ": " + it.text(2)) }
                }
                if (Field.WAIST_HIP_RATIO in report.extras) Body(stringResource(R.string.report_waist_hip))
                Note(stringResource(R.string.report_extras_help))
            }
        }
        Details { Body(stringResource(R.string.report_intro)) }
    }
}

@Composable
private fun ReportLine(@StringRes name: Int, value: String, explanation: String) = Column {
    Body(stringResource(name))
    Text(value, style = MaterialTheme.typography.titleLarge)
    Details(stringResource(R.string.what_is)) { Body(explanation) }
}
