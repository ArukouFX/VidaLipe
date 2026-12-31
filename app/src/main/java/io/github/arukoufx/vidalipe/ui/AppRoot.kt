package io.github.arukoufx.vidalipe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.arukoufx.vidalipe.AppState
import io.github.arukoufx.vidalipe.AppViewModel
import io.github.arukoufx.vidalipe.R

enum class Screen {
    HOME, MEASURE, RESULTS, MENU, FOODS, SHOPPING, TRACKING, WEIGHT, WAIST, PHOTOS, WORKOUT, WATER, SLEEP,
    PROFILE, BASICS, HEALTH, ACTIVITY, RESTRICTIONS, COLORS, DATA, SOURCES,
}

/** Navegación simple: una pila de pantallas, sin animaciones. */
@Composable
fun AppRoot(viewModel: AppViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        state?.let { AppContent(it, viewModel) }
        notice?.let { message ->
            AlertDialog(
                onDismissRequest = { viewModel.notice.value = null },
                text = { Body(stringResource(message)) },
                confirmButton = {
                    TextButton(onClick = { viewModel.notice.value = null }, Modifier.heightIn(min = 56.dp)) {
                        Text(stringResource(R.string.close))
                    }
                },
            )
        }
    }
}

@Composable
private fun AppContent(state: AppState, viewModel: AppViewModel) {
    var welcomed by rememberSaveable { mutableStateOf(false) }
    var stack by rememberSaveable { mutableStateOf(listOf(Screen.HOME.name)) }
    val open = { screen: Screen -> stack = stack + screen.name }
    // Al volver, cada pantalla conserva su posición. Al salir de una, su contenido se descarta.
    val saved = rememberSaveableStateHolder()
    val keyOf = { index: Int -> "$index-${stack[index]}" }
    val back = {
        if (stack.size > 1) {
            saved.removeState(keyOf(stack.lastIndex))
            stack = stack.dropLast(1)
        }
    }

    val profile = state.stored.profile
    when {
        profile == null -> {
            stack = listOf(Screen.HOME.name)
            BackHandler(welcomed) { welcomed = false }
            if (!welcomed) WelcomeScreen { welcomed = true }
            else BasicsScreen(null, state.today, onBack = { welcomed = false }) { value, weight ->
                viewModel.createProfile(value, checkNotNull(weight))
            }
            return
        }
        // Las preguntas de seguridad son obligatorias: no se puede entrar sin responderlas.
        profile.conditions == null -> {
            HealthScreen(null, onBack = null) { viewModel.updateProfile { copy(conditions = it) } }
            return
        }
    }

    BackHandler(stack.size > 1) { back() }
    saved.SaveableStateProvider(keyOf(stack.lastIndex)) {
        when (Screen.valueOf(stack.last())) {
            Screen.HOME -> HomeScreen(state, open)
            Screen.MEASURE -> MeasureScreen(state, viewModel, back)
            Screen.RESULTS -> ResultsScreen(state, viewModel, open, back)
            Screen.MENU -> MenuScreen(state, viewModel, open, back)
            Screen.FOODS -> FoodsScreen(state, viewModel, back)
            Screen.SHOPPING -> ShoppingScreen(state, viewModel, back)
            Screen.TRACKING -> TrackingScreen(state, open, back)
            Screen.WEIGHT -> MetricScreen(Metric.WEIGHT, state, viewModel, open, back)
            Screen.WAIST -> MetricScreen(Metric.WAIST, state, viewModel, open, back)
            Screen.PHOTOS -> PhotosScreen(state, viewModel, back)
            Screen.WORKOUT -> WorkoutScreen(state, viewModel, back)
            Screen.WATER -> WaterScreen(state, viewModel, back)
            Screen.SLEEP -> SleepScreen(state, viewModel, back)
            Screen.PROFILE -> ProfileScreen(state, viewModel, open, back)
            Screen.BASICS -> BasicsScreen(profile, state.today, back) { value, _ ->
                viewModel.updateProfile { value }
                back()
            }
            Screen.HEALTH -> HealthScreen(profile.conditions, back) {
                viewModel.updateProfile { copy(conditions = it) }
                back()
            }
            Screen.ACTIVITY -> ActivityScreen(profile, viewModel, back)
            Screen.RESTRICTIONS -> RestrictionsScreen(profile, viewModel, back)
            Screen.COLORS -> ColorsScreen(viewModel, back)
            Screen.DATA -> DataScreen(viewModel, back)
            Screen.SOURCES -> SourcesScreen(back)
        }
    }
}
