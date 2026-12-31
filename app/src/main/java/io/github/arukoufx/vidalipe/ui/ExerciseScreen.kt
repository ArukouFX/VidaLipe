package io.github.arukoufx.vidalipe.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.arukoufx.vidalipe.AppState
import io.github.arukoufx.vidalipe.AppViewModel
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.Exercise
import io.github.arukoufx.vidalipe.core.ExercisePlanner
import io.github.arukoufx.vidalipe.core.ExerciseRisk
import io.github.arukoufx.vidalipe.core.Results
import io.github.arukoufx.vidalipe.core.Session
import io.github.arukoufx.vidalipe.core.SessionType
import io.github.arukoufx.vidalipe.core.Source
import io.github.arukoufx.vidalipe.core.WorkoutTracking

@StringRes
fun SessionType.label() = when (this) {
    SessionType.WALK -> R.string.session_walk
    SessionType.STRENGTH -> R.string.workout_strength
    SessionType.BALANCE -> R.string.workout_balance
    SessionType.SEATED_MOVES -> R.string.session_seated_moves
    SessionType.SEATED_STRENGTH -> R.string.session_seated_strength
}

@DrawableRes
fun SessionType.icon() = when (this) {
    SessionType.WALK -> R.drawable.ic_walk
    SessionType.STRENGTH, SessionType.SEATED_STRENGTH -> R.drawable.ic_strength
    SessionType.BALANCE -> R.drawable.ic_balance
    SessionType.SEATED_MOVES -> R.drawable.ic_chair
}

@StringRes
private fun ExerciseRisk.label() = when (this) {
    ExerciseRisk.HEART_OR_PRESSURE -> R.string.risk_heart
    ExerciseRisk.CHEST_PAIN -> R.string.risk_chest
    ExerciseRisk.DIZZINESS_OR_FALLS -> R.string.risk_dizziness
    ExerciseRisk.CHRONIC_ILLNESS_OR_MEDICATION -> R.string.risk_chronic
    ExerciseRisk.BONE_OR_JOINT -> R.string.risk_joint
    ExerciseRisk.SUPERVISION_ONLY -> R.string.risk_supervision
}

@StringRes
private fun Exercise.label() = when (this) {
    Exercise.SIT_TO_STAND -> R.string.move_sit_to_stand
    Exercise.MINI_SQUAT -> R.string.move_mini_squat
    Exercise.CALF_RAISE -> R.string.move_calf_raise
    Exercise.WALL_PRESS -> R.string.move_wall_press
    Exercise.SIDEWAYS_WALK -> R.string.move_sideways_walk
    Exercise.HEEL_TO_TOE -> R.string.move_heel_to_toe
    Exercise.ONE_LEG_STAND -> R.string.move_one_leg
    Exercise.CHEST_STRETCH -> R.string.move_chest
    Exercise.UPPER_BODY_TWIST -> R.string.move_twist
    Exercise.HIP_MARCH -> R.string.move_hip_march
    Exercise.ANKLE_STRETCH -> R.string.move_ankle
    Exercise.ARM_CURL -> R.string.move_arm_curl
}

@StringRes
private fun Exercise.steps() = when (this) {
    Exercise.SIT_TO_STAND -> R.string.steps_sit_to_stand
    Exercise.MINI_SQUAT -> R.string.steps_mini_squat
    Exercise.CALF_RAISE -> R.string.steps_calf_raise
    Exercise.WALL_PRESS -> R.string.steps_wall_press
    Exercise.SIDEWAYS_WALK -> R.string.steps_sideways_walk
    Exercise.HEEL_TO_TOE -> R.string.steps_heel_to_toe
    Exercise.ONE_LEG_STAND -> R.string.steps_one_leg
    Exercise.CHEST_STRETCH -> R.string.steps_chest
    Exercise.UPPER_BODY_TWIST -> R.string.steps_twist
    Exercise.HIP_MARCH -> R.string.steps_hip_march
    Exercise.ANKLE_STRETCH -> R.string.steps_ankle
    Exercise.ARM_CURL -> R.string.steps_arm_curl
}

@Composable
fun sessionText(session: Session): String =
    stringResource(R.string.session_text, stringResource(session.type.label()), session.minutes)

@Composable
fun ExercisePlanScreen(state: AppState, viewModel: AppViewModel, onBack: () -> Unit) =
    Page(stringResource(R.string.plan_title), onBack, R.drawable.ic_calendar) {
        val options = state.stored.exercise
        when {
            state.results !is Results.Ready ->
                Callout(stringResource(R.string.blocked_title)) { Body(stringResource(R.string.workout_blocked)) }
            options == null -> Questions { viewModel.saveExercisePlan(it, seated = false) }
            !options.cleared -> {
                Callout(stringResource(R.string.blocked_title)) { Body(stringResource(R.string.plan_consult)) }
                OtherButton(stringResource(R.string.plan_answer_again)) { viewModel.forgetExercisePlan() }
            }
            else -> Plan(state, viewModel, options.seated)
        }
    }

@Composable
private fun Questions(onAnswer: (Boolean) -> Unit) {
    var risks by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var none by rememberSaveable { mutableStateOf(false) }
    var tried by rememberSaveable { mutableStateOf(false) }
    Body(stringResource(R.string.plan_questions))
    ExerciseRisk.entries.forEach { risk ->
        CheckRow(stringResource(risk.label()), checked = risk.name in risks) { checked ->
            risks = if (checked) risks + risk.name else risks - risk.name
            none = false
        }
    }
    CheckRow(stringResource(R.string.health_none), checked = none) {
        none = it
        risks = emptyList()
    }
    if (tried && !none && risks.isEmpty()) ErrorText(stringResource(R.string.health_missing))
    MainButton(stringResource(R.string.next)) {
        tried = true
        if (none || risks.isNotEmpty()) onAnswer(ExercisePlanner.isCleared(risks.map(ExerciseRisk::valueOf).toSet()))
    }
    Note(stringResource(R.string.source, Source.PAR_Q.citation))
}

@Composable
private fun Plan(state: AppState, viewModel: AppViewModel, seated: Boolean) {
    val plan = state.exercisePlan ?: return
    Row(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) {
        SegmentButton(stringResource(R.string.plan_standing), !seated, Modifier.weight(1f)) {
            viewModel.saveExercisePlan(cleared = true, seated = false)
        }
        SegmentButton(stringResource(R.string.plan_seated), seated, Modifier.weight(1f)) {
            viewModel.saveExercisePlan(cleared = true, seated = true)
        }
    }
    SectionTitle(stringResource(R.string.tab_home))
    if (state.todaySessions.isEmpty()) Body(stringResource(R.string.plan_rest))
    state.todaySessions.forEach { session ->
        Panel {
            CardTitle(session.type.icon(), stringResource(session.type.label()))
            Text(stringResource(R.string.duration_minutes, session.minutes), style = MaterialTheme.typography.displaySmall)
            if (session.type == SessionType.WALK) Body(stringResource(R.string.plan_walk_pace))
            if (session.type.exercises.isNotEmpty()) {
                Details(stringResource(R.string.plan_how)) { session.type.exercises.forEach { Movement(it) } }
            }
            if (state.isDone(session)) Note(stringResource(R.string.plan_done))
            else MainButton(stringResource(R.string.plan_note), icon = R.drawable.ic_add) { viewModel.addSession(session) }
        }
    }
    Callout(stringResource(R.string.plan_stop_title)) { Body(stringResource(R.string.workout_safety)) }
    SectionTitle(stringResource(R.string.workout_week))
    Panel {
        val monday = WorkoutTracking.weekStart(state.today)
        plan.days.forEachIndexed { index, sessions ->
            Column {
                Text(weekdayText(monday + index), style = MaterialTheme.typography.titleMedium)
                if (sessions.isEmpty()) Note(stringResource(R.string.plan_rest))
                sessions.forEach { Note(sessionText(it)) }
            }
        }
        Details(stringResource(R.string.plan_why)) {
            Body(stringResource(R.string.plan_why_text))
            if (seated) Body(stringResource(R.string.plan_why_seated))
            listOf(Source.WHO_ACTIVITY, Source.CDC_ACTIVITY, Source.PROJECT_RULE).forEach {
                Note(stringResource(R.string.source, it.citation))
            }
        }
    }
    OtherButton(stringResource(R.string.plan_answer_again)) { viewModel.forgetExercisePlan() }
}

@Composable
private fun Movement(exercise: Exercise) = Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(stringResource(exercise.label()), style = MaterialTheme.typography.titleMedium)
    ExerciseFigure(exercise)
    Body(stringResource(exercise.steps()))
    Note(stringResource(R.string.source, exercise.source.citation))
}
