package io.github.arukoufx.vidalipe.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.arukoufx.vidalipe.AppState
import io.github.arukoufx.vidalipe.AppViewModel
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.BlockReason
import io.github.arukoufx.vidalipe.core.Goal
import io.github.arukoufx.vidalipe.core.Origin
import io.github.arukoufx.vidalipe.core.Results
import io.github.arukoufx.vidalipe.core.Source
import kotlin.math.roundToInt

@Composable
fun HomeScreen(state: AppState, open: (Screen) -> Unit) = Page(stringResource(R.string.app_name), null) {
    val last = state.latestWeight
    NavRow(
        stringResource(R.string.home_measure),
        if (last?.weightKg == null || !state.mayShowBodyTrend) stringResource(R.string.home_measure_none)
        else stringResource(R.string.home_measure_last, last.weightKg.text(), dateText(last.epochDay)),
    ) { open(Screen.MEASURE) }
    NavRow(stringResource(R.string.home_results), stringResource(R.string.home_results_detail)) { open(Screen.RESULTS) }
    NavRow(stringResource(R.string.home_menu), stringResource(R.string.home_menu_detail)) { open(Screen.MENU) }
    NavRow(stringResource(R.string.home_shopping), stringResource(R.string.home_shopping_detail)) { open(Screen.SHOPPING) }
    NavRow(stringResource(R.string.home_tracking), stringResource(R.string.home_tracking_detail)) { open(Screen.TRACKING) }
    NavRow(stringResource(R.string.water_title), stringResource(R.string.water_home_detail)) { open(Screen.WATER) }
    NavRow(stringResource(R.string.sleep_title), stringResource(R.string.sleep_home_detail)) { open(Screen.SLEEP) }
    NavRow(stringResource(R.string.home_profile), stringResource(R.string.home_profile_detail)) { open(Screen.PROFILE) }
    Note(stringResource(R.string.home_disclaimer))
}

@Composable
fun BlockedPanel(reasons: List<BlockReason>) = Callout(stringResource(R.string.blocked_title)) {
    Body(stringResource(R.string.blocked_intro))
    reasons.forEach { Body(stringResource(it.label())) }
    Body(stringResource(R.string.blocked_outro))
}

@Composable
fun ResultsScreen(state: AppState, viewModel: AppViewModel, open: (Screen) -> Unit, onBack: () -> Unit) =
    Page(stringResource(R.string.results_title), onBack) {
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
    ResultPanel(
        stringResource(R.string.bmi_title), results.bmi.value.text(), Origin.CALCULATED,
        stringResource(results.bmi.band.explanation()) + " " + stringResource(R.string.bmi_limits),
        Source.WHO_BMI,
    )
    val waist = results.waist
    if (waist != null) {
        ResultPanel(
            stringResource(R.string.waist_title),
            stringResource(R.string.waist_value, (waist.ratio * 100).roundToInt()),
            Origin.CALCULATED, stringResource(waist.band.explanation()), Source.NICE_WAIST,
        )
    } else if (state.latestWaist == null) {
        Note(stringResource(R.string.waist_add))
    }
    val energy = results.energy
    ResultPanel(
        stringResource(R.string.energy_title),
        stringResource(R.string.energy_value, energy.dailyLowKcal, energy.dailyHighKcal),
        Origin.ESTIMATED,
        listOfNotNull(
            stringResource(R.string.energy_text, energy.restingKcal),
            if (energy.assumedActivity) stringResource(R.string.energy_assumed) else null,
            if (energy.outsideStudiedAges) stringResource(R.string.energy_age) else null,
        ).joinToString(" "),
        Source.MIFFLIN, Source.FAO_ENERGY,
    )
    if (energy.assumedActivity) OtherButton(stringResource(R.string.activity_title)) { open(Screen.ACTIVITY) }
    ResultPanel(
        stringResource(R.string.protein_title),
        stringResource(R.string.protein_value, results.proteinReferenceGrams),
        Origin.ESTIMATED, stringResource(R.string.protein_text), Source.WHO_PROTEIN,
    )
    ReportResults(state, results)

    SectionTitle(stringResource(R.string.goal_title))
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
        Note(stringResource(R.string.goal_floor, results.target.floorKcal))
        if (results.lossUnavailable.isNotEmpty()) {
            Body(stringResource(R.string.loss_title) + ".")
            results.lossUnavailable.forEach { Note(stringResource(it.label())) }
        }
        Note(stringResource(R.string.source, Source.AHA_WEIGHT.citation))
    }
    MainButton(stringResource(R.string.home_menu)) { open(Screen.MENU) }
}

@Composable
private fun ReportResults(state: AppState, results: Results.Ready) {
    val report = state.latestReport ?: return
    SectionTitle(stringResource(R.string.report_title))
    Body(stringResource(R.string.report_intro, dateText(report.epochDay)))
    val percent = stringResource(R.string.percent_value)
    report.bodyFatPercent?.let {
        val mass = results.fatMassKg?.let { kg -> " " + stringResource(R.string.report_fat_mass, kg.text()) }.orEmpty()
        ResultPanel(
            stringResource(R.string.report_name_fat), percent.format(it.text()), Origin.REPORTED,
            stringResource(R.string.report_fat) + mass,
        )
    }
    report.muscleMassKg?.let {
        ResultPanel(
            stringResource(R.string.report_name_muscle), stringResource(R.string.kilograms, it.text()),
            Origin.REPORTED, stringResource(R.string.report_muscle),
        )
    }
    report.waterPercent?.let {
        ResultPanel(
            stringResource(R.string.report_name_water), percent.format(it.text()), Origin.REPORTED,
            stringResource(R.string.report_water),
        )
    }
    report.visceralFatLevel?.let {
        ResultPanel(
            stringResource(R.string.report_name_visceral), it.text(), Origin.REPORTED,
            stringResource(R.string.report_visceral),
        )
    }
    report.restingKcal?.let {
        ResultPanel(
            stringResource(R.string.report_name_resting), stringResource(R.string.kcal_value, it.roundToInt()),
            Origin.REPORTED, stringResource(R.string.report_resting),
        )
    }
}
