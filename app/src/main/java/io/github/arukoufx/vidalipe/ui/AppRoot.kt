package io.github.arukoufx.vidalipe.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.arukoufx.vidalipe.AppState
import io.github.arukoufx.vidalipe.AppViewModel
import io.github.arukoufx.vidalipe.R

/** Secciones de la barra inferior. Las demás pantallas pertenecen a la sección desde la que se abren. */
private enum class Tab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int, val screen: Screen) {
    HOME(R.string.tab_home, R.drawable.ic_home, Screen.HOME),
    MENU(R.string.tab_menu, R.drawable.ic_menu, Screen.MENU),
    SHOPPING(R.string.tab_shopping, R.drawable.ic_shopping, Screen.SHOPPING),
    PROGRESS(R.string.tab_progress, R.drawable.ic_progress, Screen.TRACKING),
    PROFILE(R.string.tab_profile, R.drawable.ic_person, Screen.PROFILE),
}

/** Formularios: sin barra, para no perder por error lo que se está escribiendo. */
private val forms = setOf(Screen.MEASURE, Screen.BASICS, Screen.HEALTH, Screen.WATER, Screen.OWN_PLAN)

enum class Screen {
    HOME, MEASURE, RESULTS, MENU, OWN_PLAN, FOODS, SHOPPING, TRACKING, WEIGHT, WAIST, PHOTOS, WORKOUT, PLAN, WATER, SLEEP,
    PROFILE, BASICS, HEALTH, ACTIVITY, RESTRICTIONS, COLORS, DATA, LOCK, SUMMARY, SOURCES,
}

/** Navegación simple: una pila de pantallas, sin animaciones. */
@Composable
fun AppRoot(viewModel: AppViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        CompositionLocalProvider(LocalSpeaker provides rememberSpeaker()) {
            Box(Modifier.safeDrawingPadding().imePadding()) { state?.let { AppContent(it, viewModel) } }
        }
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
    val current = Screen.valueOf(stack.last())
    Column {
        Box(Modifier.weight(1f)) {
            saved.SaveableStateProvider(keyOf(stack.lastIndex)) {
                when (current) {
                    Screen.HOME -> HomeScreen(state, viewModel, open)
                    Screen.MEASURE -> MeasureScreen(state, viewModel, back)
                    Screen.RESULTS -> ResultsScreen(state, viewModel, open, back)
                    Screen.OWN_PLAN -> OwnPlanScreen(state, viewModel, back)
                    Screen.MENU -> MenuScreen(state, viewModel, open, back)
                    Screen.FOODS -> FoodsScreen(state, viewModel, back)
                    Screen.SHOPPING -> ShoppingScreen(state, viewModel, back)
                    Screen.TRACKING -> TrackingScreen(state, open, back)
                    Screen.WEIGHT -> MetricScreen(Metric.WEIGHT, state, viewModel, open, back)
                    Screen.WAIST -> MetricScreen(Metric.WAIST, state, viewModel, open, back)
                    Screen.PHOTOS -> PhotosScreen(state, viewModel, back)
                    Screen.WORKOUT -> WorkoutScreen(state, viewModel, open, back)
                    Screen.PLAN -> ExercisePlanScreen(state, viewModel, back)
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
                    Screen.LOCK -> LockSettingsScreen(viewModel, back)
                    Screen.SUMMARY -> SummaryScreen(viewModel, back)
                    Screen.SOURCES -> SourcesScreen(back)
                }
            }
        }
        if (current !in forms) {
            BottomBar(Tab.entries.firstOrNull { it != Tab.HOME && it.screen.name in stack } ?: Tab.HOME) { tab ->
                stack.indices.forEach { saved.removeState(keyOf(it)) }
                stack = listOf(Screen.HOME.name, tab.screen.name).distinct()
            }
        }
    }
}

/** Marca la sección actual con color, fondo y texto. */
@Composable
private fun BottomBar(selected: Tab, onSelect: (Tab) -> Unit) {
    // La letra de la barra crece muy poco: con cinco secciones, más grande se corta. El resto de la app no tiene tope.
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.05f))) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).selectableGroup().padding(horizontal = 2.dp, vertical = 6.dp),
            ) {
                Tab.entries.forEach { tab ->
                    val active = tab == selected
                    val color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .background(
                                if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                MaterialTheme.shapes.small,
                            )
                            .border(
                                2.dp, if (active) MaterialTheme.colorScheme.secondary else Color.Transparent,
                                MaterialTheme.shapes.small,
                            )
                            .selectable(active, role = Role.Tab) { onSelect(tab) },
                        Arrangement.Center,
                        Alignment.CenterHorizontally,
                    ) {
                        Icon(painterResource(tab.icon), contentDescription = null, Modifier.size(28.dp), color)
                        Text(
                            stringResource(tab.label), color = color,
                            style = MaterialTheme.typography.labelMedium, maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
