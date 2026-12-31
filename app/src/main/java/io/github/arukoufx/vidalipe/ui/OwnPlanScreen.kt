package io.github.arukoufx.vidalipe.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.arukoufx.vidalipe.AppState
import io.github.arukoufx.vidalipe.AppViewModel
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.MealSlot
import io.github.arukoufx.vidalipe.core.MealType
import io.github.arukoufx.vidalipe.core.PlanText

private const val DAYS = 7
private const val MAX_PASTE = 20_000

/** Clave de texto para que el borrador sobreviva a un giro de pantalla. */
private fun key(day: Int, meal: MealType) = "$day-${meal.name}"

@Composable
fun OwnPlanScreen(state: AppState, viewModel: AppViewModel, onBack: () -> Unit) {
    var draft by rememberSaveable { mutableStateOf(state.ownPlan.map { (slot, text) -> key(slot.day, slot.meal) to text }.toMap()) }
    var day by rememberSaveable { mutableIntStateOf(state.weekday) }
    var pasted by rememberSaveable { mutableStateOf("") }
    var placed by rememberSaveable { mutableIntStateOf(-1) }
    var unplaced by rememberSaveable { mutableStateOf(listOf<String>()) }
    var deleting by rememberSaveable { mutableStateOf(false) }

    Page(stringResource(R.string.own_title), onBack, R.drawable.ic_menu) {
        Body(stringResource(R.string.own_intro))
        Note(stringResource(R.string.own_care))

        SectionTitle(stringResource(R.string.own_paste_title), R.drawable.ic_report)
        LongTextField(stringResource(R.string.own_paste_label), pasted, stringResource(R.string.own_paste_help), 4) { pasted = it.take(MAX_PASTE) }
        OtherButton(stringResource(R.string.own_paste_button), enabled = pasted.isNotBlank()) {
            val plan = PlanText.parse(pasted)
            draft = draft + plan.meals.map { (slot, text) -> key(slot.day, slot.meal) to text }
            placed = plan.meals.size
            unplaced = plan.unplaced
            if (plan.meals.isNotEmpty()) pasted = ""
        }
        if (placed == 0) ErrorText(stringResource(R.string.own_paste_none))
        if (placed > 0) {
            Callout(stringResource(R.string.own_paste_done_title)) {
                Body(stringResource(R.string.own_paste_done, placed))
                if (unplaced.isNotEmpty()) Body(stringResource(R.string.own_unplaced, unplaced.joinToString("; ")))
            }
        }

        DayTitle(state, day)
        DayButtons(day, DAYS) { day = it }
        MealType.entries.forEach { meal ->
            LongTextField(stringResource(meal.label()), draft[key(day, meal)].orEmpty(), null, 2) {
                draft = draft + (key(day, meal) to it.take(PlanText.MAX_MEAL_LENGTH))
            }
        }
        val today = MealType.entries.associateWith { draft[key(day, it)].orEmpty() }
        OtherButton(stringResource(R.string.own_copy), enabled = today.values.any { it.isNotBlank() }) {
            draft = (0 until DAYS).flatMap { other -> today.map { (meal, text) -> key(other, meal) to text } }.toMap()
        }

        val written = draft.filterValues { it.isNotBlank() }
        MainButton(stringResource(R.string.own_save), enabled = written.isNotEmpty(), icon = R.drawable.ic_save) {
            viewModel.saveOwnPlan(
                written.map { (key, text) -> MealSlot(key.substringBefore('-').toInt(), MealType.valueOf(key.substringAfter('-'))) to text }.toMap(),
            )
            onBack()
        }
        if (state.ownPlan.isNotEmpty()) OtherButton(stringResource(R.string.own_delete)) { deleting = true }
    }
    if (deleting) {
        ConfirmDialog(
            stringResource(R.string.own_delete), stringResource(R.string.own_delete_text), stringResource(R.string.own_delete_confirm),
            { deleting = false },
        ) {
            viewModel.saveOwnPlan(emptyMap())
            onBack()
        }
    }
}

/** Texto de varios renglones. */
@Composable
fun LongTextField(label: String, value: String, help: String?, minLines: Int, onChange: (String) -> Unit) = OutlinedTextField(
    value = value,
    onValueChange = onChange,
    modifier = Modifier.fillMaxWidth(),
    label = { Text(label) },
    supportingText = help?.let { { Text(it, style = MaterialTheme.typography.bodyMedium) } },
    textStyle = MaterialTheme.typography.bodyLarge,
    shape = MaterialTheme.shapes.medium,
    minLines = minLines,
    maxLines = 10,
)
