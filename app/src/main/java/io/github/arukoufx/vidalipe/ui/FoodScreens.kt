package io.github.arukoufx.vidalipe.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.arukoufx.vidalipe.AppState
import io.github.arukoufx.vidalipe.AppViewModel
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.DayMenu
import io.github.arukoufx.vidalipe.core.Food
import io.github.arukoufx.vidalipe.core.FoodRole
import io.github.arukoufx.vidalipe.core.Meal
import io.github.arukoufx.vidalipe.core.MealSlot
import io.github.arukoufx.vidalipe.core.MealType
import io.github.arukoufx.vidalipe.core.MenuResult
import io.github.arukoufx.vidalipe.core.Origin
import io.github.arukoufx.vidalipe.core.RecipeStep
import io.github.arukoufx.vidalipe.core.Recipes
import io.github.arukoufx.vidalipe.core.Results
import io.github.arukoufx.vidalipe.core.ShoppingItem
import io.github.arukoufx.vidalipe.core.ShoppingText
import io.github.arukoufx.vidalipe.core.Source
import io.github.arukoufx.vidalipe.core.WorkoutTracking

@Composable
fun MenuScreen(state: AppState, viewModel: AppViewModel, open: (Screen) -> Unit, onBack: () -> Unit) =
    Page(stringResource(R.string.menu_title), onBack, R.drawable.ic_menu) {
        if (state.ownPlan.isEmpty()) {
            NavRow(stringResource(R.string.own_load), stringResource(R.string.own_load_detail), R.drawable.ic_report) { open(Screen.OWN_PLAN) }
        } else {
            Row(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) {
                SegmentButton(stringResource(R.string.own_mine), state.usesOwnPlan, Modifier.weight(1f)) {
                    viewModel.updateProfile { copy(usesOwnPlan = true) }
                }
                SegmentButton(stringResource(R.string.own_suggested), !state.usesOwnPlan, Modifier.weight(1f)) {
                    viewModel.updateProfile { copy(usesOwnPlan = false) }
                }
            }
        }
        if (state.usesOwnPlan) {
            OwnDays(state)
            MainButton(stringResource(R.string.own_edit), icon = R.drawable.ic_report) { open(Screen.OWN_PLAN) }
            return@Page
        }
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
                MainButton(stringResource(R.string.menu_foods), icon = R.drawable.ic_like) { open(Screen.FOODS) }
            }
            is MenuResult.Ready -> {
                DayPager(state, viewModel, menu.days)
                MainButton(stringResource(R.string.menu_foods), icon = R.drawable.ic_like) { open(Screen.FOODS) }
                OtherButton(stringResource(R.string.menu_change), icon = R.drawable.ic_change) {
                    viewModel.updateProfile { copy(menuOffset = menuOffset + 1) }
                }
                Note(stringResource(R.string.menu_change_detail))
            }
        }
    }

/** El plan propio se muestra como se escribió, sin cantidades ni energía calculadas. */
@Composable
private fun OwnDays(state: AppState) {
    var index by rememberSaveable { mutableIntStateOf(state.weekday) }
    DayTitle(state, index)
    DayButtons(index, 7) { index = it }
    MealType.entries.forEach { meal ->
        val text = state.ownPlan[MealSlot(index, meal)]
        Panel {
            CardTitle(meal.icon(), stringResource(meal.label()), if (text == null) null else Origin.NOTED)
            Body(text ?: stringResource(R.string.own_empty_meal))
        }
    }
}

@Composable
fun DayTitle(state: AppState, index: Int) {
    val name = weekdayText(WorkoutTracking.weekStart(state.today) + index)
    SectionTitle(if (index == state.weekday) stringResource(R.string.menu_today, name) else name, R.drawable.ic_calendar)
}

@Composable
fun DayButtons(index: Int, count: Int, onChange: (Int) -> Unit) {
    @Composable
    fun Previous(modifier: Modifier) =
        OtherButton(stringResource(R.string.menu_previous), index > 0, R.drawable.ic_previous, modifier) { onChange(index - 1) }

    @Composable
    fun Next(modifier: Modifier) =
        OtherButton(stringResource(R.string.menu_next), index < count - 1, R.drawable.ic_next, modifier) { onChange(index + 1) }
    // Con letra muy grande, uno debajo del otro para no cortar palabras.
    if (LocalDensity.current.fontScale > 1.15f) {
        Previous(Modifier)
        Next(Modifier)
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Previous(Modifier.weight(1f))
            Next(Modifier.weight(1f))
        }
    }
}

@Composable
private fun DayPager(state: AppState, viewModel: AppViewModel, days: List<DayMenu>) {
    var index by rememberSaveable { mutableIntStateOf(state.weekday) }
    val day = days[index]
    DayTitle(state, index)
    DayButtons(index, days.size) { index = it }
    day.meals.forEach { meal ->
        Panel {
            CardTitle(meal.type.icon(), stringResource(meal.type.label()))
            meal.portions.forEach { portion ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(portion.food.role.icon()), null, Modifier.size(26.dp), MaterialTheme.colorScheme.secondary)
                    FoodLine(stringResource(portion.food.label()), amountText(portion.food, portion.grams, portion.units))
                }
            }
            Details(stringResource(R.string.recipe_how)) { Recipe(meal) }
            OtherButton(stringResource(R.string.menu_swap), icon = R.drawable.ic_change) { viewModel.swapMeal(index, meal.type) }
        }
    }
    Panel {
        CardTitle(R.drawable.ic_energy, stringResource(R.string.menu_total), Origin.ESTIMATED)
        Body(stringResource(R.string.menu_energy, day.kcal.roundedKcal(), day.proteinGrams))
        Note(stringResource(R.string.menu_raw))
        Details { Note(stringResource(R.string.source, Source.USDA_SR28.citation)) }
    }
}

@StringRes
private fun RecipeStep.text() = when (this) {
    RecipeStep.DRY_BEANS -> R.string.recipe_dry_beans
    RecipeStep.LENTILS -> R.string.recipe_lentils
    RecipeStep.CASSAVA -> R.string.recipe_cassava
    RecipeStep.BOIL_GRAIN -> R.string.recipe_boil_grain
    RecipeStep.POLENTA -> R.string.recipe_polenta
    RecipeStep.BOIL_ROOTS -> R.string.recipe_boil_roots
    RecipeStep.OATS -> R.string.recipe_oats
    RecipeStep.CORN_DOUGH -> R.string.recipe_corn_dough
    RecipeStep.WARM_BREAD -> R.string.recipe_warm_bread
    RecipeStep.POULTRY -> R.string.recipe_poultry
    RecipeStep.RED_MEAT -> R.string.recipe_red_meat
    RecipeStep.FISH -> R.string.recipe_fish
    RecipeStep.EGGS -> R.string.recipe_eggs
    RecipeStep.CANNED_FISH -> R.string.recipe_canned_fish
    RecipeStep.TOFU -> R.string.recipe_tofu
    RecipeStep.RAW_VEGETABLES -> R.string.recipe_raw_vegetables
    RecipeStep.COOKED_VEGETABLES -> R.string.recipe_cooked_vegetables
    RecipeStep.FRUIT -> R.string.recipe_fruit
    RecipeStep.SERVE -> R.string.recipe_serve
    RecipeStep.OIL -> R.string.recipe_oil
}

@Composable
private fun Recipe(meal: Meal) {
    val steps = Recipes.steps(meal)
    steps.forEachIndexed { index, step ->
        Text(
            stringResource(R.string.recipe_step, index + 1, step.foods.map { stringResource(it.label()) }.joinToString(", ")),
            style = MaterialTheme.typography.titleMedium,
        )
        Body(stringResource(step.step.text()))
    }
    if (Recipes.needsHygieneNotice(steps)) Body(stringResource(R.string.recipe_hygiene))
    Recipes.sources(steps).forEach { Note(stringResource(R.string.source, it.citation)) }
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
    ListPage(stringResource(R.string.foods_title), onBack, R.drawable.ic_like) {
        item { Body(stringResource(R.string.foods_intro)) }
        for (role in FoodRole.entries) {
            item(key = role.name) { SectionTitle(stringResource(role.label()), role.icon()) }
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
                            PreferenceChip(stringResource(R.string.food_like), R.drawable.ic_like, accepted) {
                                viewModel.setPreference(food, if (accepted) null else true)
                            }
                            PreferenceChip(stringResource(R.string.food_reject), R.drawable.ic_block, rejected) {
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
private fun PreferenceChip(text: String, @DrawableRes icon: Int, selected: Boolean, onClick: () -> Unit) = FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(text, style = MaterialTheme.typography.bodyLarge) },
    leadingIcon = { Icon(painterResource(icon), contentDescription = null, Modifier.size(24.dp)) },
    modifier = Modifier.heightIn(min = 52.dp),
    colors = FilterChipDefaults.filterChipColors(
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        iconColor = MaterialTheme.colorScheme.secondary,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
    ),
)

@Composable
fun ShoppingScreen(state: AppState, viewModel: AppViewModel, onBack: () -> Unit) {
    var newItems by rememberSaveable { mutableStateOf("") }
    val custom = state.stored.custom
    val add: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle(stringResource(R.string.shopping_add), R.drawable.ic_add)
            LongTextField(stringResource(R.string.shopping_add_label), newItems, stringResource(R.string.shopping_add_help), 3) { newItems = it.take(5000) }
            if (state.usesOwnPlan) {
                OtherButton(stringResource(R.string.shopping_from_plan), icon = R.drawable.ic_menu) {
                    // Solo llena el cuadro: la persona corrige antes de agregar.
                    val plan = state.stored.ownMeals.sortedBy { it.day * 10 + it.meal.ordinal }.joinToString("\n") { it.text }
                    newItems = ShoppingText.items(newItems + "\n" + plan, custom.map { it.name }).joinToString("\n")
                }
            }
            MainButton(stringResource(R.string.shopping_add_button), enabled = newItems.isNotBlank()) {
                viewModel.addShopping(newItems)
                newItems = ""
            }
        }
    }
    ListPage(stringResource(R.string.shopping_title), onBack, R.drawable.ic_shopping) {
        item {
            val intro = when {
                state.usesOwnPlan -> R.string.shopping_own
                state.shopping.isEmpty() -> R.string.shopping_no_menu
                else -> R.string.shopping_intro
            }
            Body(stringResource(intro))
            val total = state.shopping.size + custom.size
            val done = state.shopping.count { it.food in state.checked } + custom.count { it.checked }
            if (total > 0) Note(stringResource(R.string.shopping_done, done, total))
        }
        // Sin lista sugerida, lo primero es cargar la propia.
        if (state.shopping.isEmpty()) item(key = "add") { add() }
        // Agrupada como en la tienda. El motivo de cada grupo va una sola vez, arriba.
        state.shopping.groupBy { it.food.role }.forEach { (role, products) ->
            item(key = role.name, contentType = "group") {
                Column {
                    SectionTitle(stringResource(role.label()), role.icon())
                    Note(stringResource(role.reason()))
                }
            }
            items(products, key = { it.food.name }, contentType = { "item" }) { item ->
                val title = stringResource(
                    R.string.shopping_item, stringResource(item.food.label()),
                    amountText(item.food, item.totalGrams, item.units),
                )
                Panel {
                    CheckRow(title, reasonText(state, item), item.food in state.checked, crossed = true) { viewModel.setChecked(item.food, it) }
                }
            }
        }
        if (custom.isNotEmpty()) item { SectionTitle(stringResource(R.string.shopping_custom), R.drawable.ic_shopping) }
        items(custom, key = { it.id }, contentType = { "custom" }) { item ->
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        CheckRow(item.name, checked = item.checked, crossed = true) { viewModel.saveCustom(item.copy(checked = it)) }
                    }
                    IconButton({ viewModel.deleteCustom(item.id) }, Modifier.size(56.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_delete), stringResource(R.string.shopping_remove, item.name),
                            Modifier.size(26.dp), MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        if (custom.any { it.checked }) {
            item { OtherButton(stringResource(R.string.shopping_clear), icon = R.drawable.ic_delete) { viewModel.deleteCheckedCustom() } }
        }
        if (state.shopping.isNotEmpty()) item(key = "add") { add() }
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
    val why = stringResource(R.string.shopping_why, uses)
    return if (item.isAccepted) why + " " + stringResource(R.string.shopping_liked) else why
}
