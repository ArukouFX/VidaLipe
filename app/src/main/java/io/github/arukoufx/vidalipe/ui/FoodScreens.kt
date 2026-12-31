package io.github.arukoufx.vidalipe.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.unit.dp
import io.github.arukoufx.vidalipe.AppState
import io.github.arukoufx.vidalipe.AppViewModel
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.DayMenu
import io.github.arukoufx.vidalipe.core.Food
import io.github.arukoufx.vidalipe.core.FoodRole
import io.github.arukoufx.vidalipe.core.MenuResult
import io.github.arukoufx.vidalipe.core.Origin
import io.github.arukoufx.vidalipe.core.Results
import io.github.arukoufx.vidalipe.core.ShoppingItem
import io.github.arukoufx.vidalipe.core.Source
import io.github.arukoufx.vidalipe.core.WorkoutTracking
import io.github.arukoufx.vidalipe.data.ShoppingCustomEntity

@Composable
fun MenuScreen(state: AppState, viewModel: AppViewModel, open: (Screen) -> Unit, onBack: () -> Unit) =
    Page(stringResource(R.string.menu_title), onBack) {
        (state.results as? Results.Blocked)?.let {
            BlockedPanel(it.reasons)
            return@Page
        }
        when (val menu = state.menu) {
            null -> Unit
            is MenuResult.NotEnoughFoods -> {
                val groups = menu.missing.sorted().map { stringResource(it.label()) }.joinToString(", ")
                Callout(stringResource(R.string.menu_not_enough_title)) {
                    Body(stringResource(R.string.menu_not_enough, groups))
                }
                MainButton(stringResource(R.string.menu_foods)) { open(Screen.FOODS) }
            }
            is MenuResult.Ready -> {
                DayPager(state, menu.days)
                MainButton(stringResource(R.string.menu_foods)) { open(Screen.FOODS) }
                OtherButton(stringResource(R.string.menu_change)) {
                    viewModel.updateProfile { copy(menuOffset = menuOffset + 1) }
                }
                Note(stringResource(R.string.menu_change_detail))
            }
        }
    }

@Composable
private fun DayPager(state: AppState, days: List<DayMenu>) {
    val monday = WorkoutTracking.weekStart(state.today)
    val todayIndex = (state.today - monday).toInt()
    var index by rememberSaveable { mutableIntStateOf(todayIndex) }
    val day = days[index]
    val name = weekdayText(monday + index)
    SectionTitle(if (index == todayIndex) stringResource(R.string.menu_today, name) else name)
    day.meals.forEach { meal ->
        Panel {
            Text(stringResource(meal.type.label()), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
            meal.portions.forEach { portion ->
                FoodLine(stringResource(portion.food.label()), amountText(portion.food, portion.grams, portion.units))
            }
        }
    }
    Panel {
        Body(stringResource(R.string.menu_energy, day.kcal.roundedKcal(), day.proteinGrams))
        OriginTag(Origin.ESTIMATED)
        Note(stringResource(R.string.menu_raw))
        Note(stringResource(R.string.source, Source.USDA_SR28.citation))
    }
    OtherButton(stringResource(R.string.menu_previous), enabled = index > 0) { index-- }
    OtherButton(stringResource(R.string.menu_next), enabled = index < days.lastIndex) { index++ }
}

/** Nombre y cantidad en dos renglones: no se cortan con letra grande. */
@Composable
private fun FoodLine(name: String, amount: String) = Column {
    Body(name)
    Note(amount)
}

@Composable
fun FoodsScreen(state: AppState, viewModel: AppViewModel, onBack: () -> Unit) {
    val byRole = Food.entries.groupBy { it.role }
    ListPage(stringResource(R.string.foods_title), onBack) {
        item { Body(stringResource(R.string.foods_intro)) }
        for (role in FoodRole.entries) {
            item(key = role.name) { SectionTitle(stringResource(role.label())) }
            items(byRole.getValue(role), key = { it.name }, contentType = { "food" }) { food ->
                val restricted = state.preferences.restrictions.any { r -> food.tags.any { it in r.excludedTags } }
                Panel {
                    Text(stringResource(food.label()), style = MaterialTheme.typography.titleMedium)
                    if (restricted) {
                        Note(stringResource(R.string.food_restricted))
                    } else {
                        val accepted = food in state.preferences.accepted
                        val rejected = food in state.preferences.rejected
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PreferenceChip(stringResource(R.string.food_like), accepted) {
                                viewModel.setPreference(food, if (accepted) null else true)
                            }
                            PreferenceChip(stringResource(R.string.food_reject), rejected) {
                                viewModel.setPreference(food, if (rejected) null else false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreferenceChip(text: String, selected: Boolean, onClick: () -> Unit) = FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(text, style = MaterialTheme.typography.bodyLarge) },
    modifier = Modifier.heightIn(min = 52.dp),
    colors = FilterChipDefaults.filterChipColors(
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    ),
)

@Composable
fun ShoppingScreen(state: AppState, viewModel: AppViewModel, onBack: () -> Unit) {
    var newItem by rememberSaveable { mutableStateOf("") }
    val custom = state.stored.custom
    ListPage(stringResource(R.string.shopping_title), onBack) {
        if (state.shopping.isEmpty()) {
            item { Body(stringResource(R.string.shopping_no_menu)) }
        } else {
            item {
                Body(stringResource(R.string.shopping_intro))
                val done = state.shopping.count { it.food in state.checked } + custom.count { it.checked }
                Note(stringResource(R.string.shopping_done, done, state.shopping.size + custom.size))
            }
        }
        items(state.shopping, key = { it.food.name }, contentType = { "item" }) { item ->
            val title = stringResource(
                R.string.shopping_item, stringResource(item.food.label()),
                amountText(item.food, item.totalGrams, item.units),
            )
            Panel {
                CheckRow(title, reasonText(state, item), item.food in state.checked) { viewModel.setChecked(item.food, it) }
            }
        }
        if (custom.isNotEmpty()) item { SectionTitle(stringResource(R.string.shopping_custom)) }
        items(custom, key = { it.id }, contentType = { "custom" }) { item ->
            Panel {
                CheckRow(item.name, checked = item.checked) { viewModel.saveCustom(item.copy(checked = it)) }
                OtherButton(stringResource(R.string.shopping_remove, item.name)) { viewModel.deleteCustom(item.id) }
            }
        }
        item {
            SectionTitle(stringResource(R.string.shopping_add))
            OutlinedTextField(
                value = newItem,
                onValueChange = { newItem = it.take(60) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.shopping_add_label)) },
                textStyle = MaterialTheme.typography.bodyLarge,
                singleLine = true,
            )
        }
        item {
            OtherButton(stringResource(R.string.shopping_add_button), enabled = newItem.isNotBlank()) {
                viewModel.saveCustom(ShoppingCustomEntity(name = newItem.trim()))
                newItem = ""
            }
        }
    }
}

@Composable
private fun reasonText(state: AppState, item: ShoppingItem): String {
    val monday = WorkoutTracking.weekStart(state.today)
    val uses = if (item.uses.size > 3) stringResource(R.string.shopping_times, item.uses.size) else item.uses.map {
        stringResource(
            R.string.shopping_day_meal, weekdayText(monday + it.dayIndex).lowercase(), stringResource(it.meal.label()).lowercase(),
        )
    }.joinToString(", ")
    val why = stringResource(R.string.shopping_why, stringResource(item.food.role.reason()), uses)
    return if (item.isAccepted) why + " " + stringResource(R.string.shopping_liked) else why
}
