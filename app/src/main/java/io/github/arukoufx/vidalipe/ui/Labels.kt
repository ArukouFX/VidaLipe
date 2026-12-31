package io.github.arukoufx.vidalipe.ui

import android.content.Context
import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.ActivityLevel
import io.github.arukoufx.vidalipe.core.BlockReason
import io.github.arukoufx.vidalipe.core.BmiBand
import io.github.arukoufx.vidalipe.core.Condition
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.core.Food
import io.github.arukoufx.vidalipe.core.FoodRole
import io.github.arukoufx.vidalipe.core.InputRules
import io.github.arukoufx.vidalipe.core.Intensity
import io.github.arukoufx.vidalipe.core.LossUnavailable
import io.github.arukoufx.vidalipe.core.MealType
import io.github.arukoufx.vidalipe.core.MinuteOfDay
import io.github.arukoufx.vidalipe.core.Origin
import io.github.arukoufx.vidalipe.core.ParsedNumber
import io.github.arukoufx.vidalipe.core.Referral
import io.github.arukoufx.vidalipe.core.Restriction
import io.github.arukoufx.vidalipe.core.WaistBand
import io.github.arukoufx.vidalipe.core.WeightNotice
import io.github.arukoufx.vidalipe.core.WorkoutType
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// Los `when` sin `else` obligan a escribir el texto de cada valor nuevo.

@StringRes
fun Origin.label() = when (this) {
    Origin.MEASURED -> R.string.origin_measured
    Origin.NOTED -> R.string.origin_noted
    Origin.REPORTED -> R.string.origin_reported
    Origin.CALCULATED -> R.string.origin_calculated
    Origin.ESTIMATED -> R.string.origin_estimated
}

@StringRes
fun ActivityLevel.label() = when (this) {
    ActivityLevel.LIGHT -> R.string.activity_light
    ActivityLevel.ACTIVE -> R.string.activity_active
    ActivityLevel.VIGOROUS -> R.string.activity_vigorous
}

@StringRes
fun ActivityLevel.detail() = when (this) {
    ActivityLevel.LIGHT -> R.string.activity_light_detail
    ActivityLevel.ACTIVE -> R.string.activity_active_detail
    ActivityLevel.VIGOROUS -> R.string.activity_vigorous_detail
}

@StringRes
fun Condition.label() = when (this) {
    Condition.PREGNANCY_OR_BREASTFEEDING -> R.string.condition_pregnancy
    Condition.KIDNEY_DISEASE -> R.string.condition_kidney
    Condition.EATING_DISORDER_HISTORY -> R.string.condition_eating
    Condition.MEDICAL_DIET -> R.string.condition_medical_diet
}

@StringRes
fun BlockReason.label() = when (this) {
    BlockReason.SCREENING_NOT_ANSWERED -> R.string.block_not_answered
    BlockReason.UNDER_18 -> R.string.block_under_18
    BlockReason.PREGNANCY_OR_BREASTFEEDING -> R.string.block_pregnancy
    BlockReason.KIDNEY_DISEASE -> R.string.block_kidney
    BlockReason.EATING_DISORDER_HISTORY -> R.string.block_eating
    BlockReason.MEDICAL_DIET -> R.string.block_medical_diet
}

@StringRes
fun BmiBand.explanation() = when (this) {
    BmiBand.UNDERWEIGHT -> R.string.bmi_underweight
    BmiBand.REFERENCE -> R.string.bmi_reference
    BmiBand.OVERWEIGHT -> R.string.bmi_overweight
    BmiBand.OBESITY -> R.string.bmi_obesity
}

@StringRes
fun BmiBand.summary() = when (this) {
    BmiBand.UNDERWEIGHT -> R.string.range_below
    BmiBand.REFERENCE -> R.string.range_inside
    BmiBand.OVERWEIGHT, BmiBand.OBESITY -> R.string.range_above
}

@StringRes
fun WaistBand.summary() = when (this) {
    WaistBand.BELOW_REFERENCE -> R.string.range_below
    WaistBand.REFERENCE -> R.string.range_inside
    WaistBand.INCREASED, WaistBand.HIGH -> R.string.range_above
}

@DrawableRes
fun MealType.icon() = when (this) {
    MealType.BREAKFAST -> R.drawable.ic_breakfast
    MealType.LUNCH -> R.drawable.ic_lunch
    MealType.SNACK -> R.drawable.ic_snack
    MealType.DINNER -> R.drawable.ic_dinner
}

@DrawableRes
fun FoodRole.icon() = when (this) {
    FoodRole.GRAIN -> R.drawable.ic_grain
    FoodRole.STARCH -> R.drawable.ic_starch
    FoodRole.PROTEIN -> R.drawable.ic_protein
    FoodRole.DAIRY -> R.drawable.ic_milk
    FoodRole.VEGETABLE -> R.drawable.ic_vegetable
    FoodRole.FRUIT -> R.drawable.ic_snack
    FoodRole.FAT -> R.drawable.ic_fat
    FoodRole.SNACK -> R.drawable.ic_seeds
}

@DrawableRes
fun WorkoutType.icon() = when (this) {
    WorkoutType.WALK -> R.drawable.ic_walk
    WorkoutType.CARDIO -> R.drawable.ic_cardio
    WorkoutType.STRENGTH -> R.drawable.ic_strength
    WorkoutType.BALANCE -> R.drawable.ic_balance
    WorkoutType.OTHER -> R.drawable.ic_other
}

@StringRes
fun WaistBand.explanation() = when (this) {
    WaistBand.BELOW_REFERENCE -> R.string.waist_below
    WaistBand.REFERENCE -> R.string.waist_reference
    WaistBand.INCREASED -> R.string.waist_increased
    WaistBand.HIGH -> R.string.waist_high
}

@StringRes
fun Referral.label() = when (this) {
    Referral.UNDERWEIGHT -> R.string.referral_underweight
    Referral.HIGH_BMI -> R.string.referral_high_bmi
    Referral.HIGH_WAIST -> R.string.referral_high_waist
}

@StringRes
fun LossUnavailable.label() = when (this) {
    LossUnavailable.AGE_65_OR_MORE -> R.string.loss_age
    LossUnavailable.BMI_BELOW_25 -> R.string.loss_bmi
    LossUnavailable.NO_SAFE_MARGIN -> R.string.loss_margin
}

@StringRes
fun WeightNotice.label() = when (this) {
    WeightNotice.LOSS_OF_5_PERCENT -> R.string.weight_notice_5_percent
    WeightNotice.FAST_LOSS -> R.string.weight_notice_fast
}

@StringRes
fun Restriction.label() = when (this) {
    Restriction.VEGETARIAN -> R.string.restriction_vegetarian
    Restriction.VEGAN -> R.string.restriction_vegan
    Restriction.NO_PORK -> R.string.restriction_no_pork
    Restriction.NO_GLUTEN -> R.string.restriction_no_gluten
    Restriction.NO_DAIRY -> R.string.restriction_no_dairy
    Restriction.NO_EGG -> R.string.restriction_no_egg
    Restriction.NO_FISH -> R.string.restriction_no_fish
    Restriction.NO_NUTS -> R.string.restriction_no_nuts
    Restriction.NO_SOY -> R.string.restriction_no_soy
}

@StringRes
fun MealType.label() = when (this) {
    MealType.BREAKFAST -> R.string.meal_breakfast
    MealType.LUNCH -> R.string.meal_lunch
    MealType.SNACK -> R.string.meal_snack
    MealType.DINNER -> R.string.meal_dinner
}

@StringRes
fun FoodRole.label() = when (this) {
    FoodRole.GRAIN -> R.string.role_grain
    FoodRole.STARCH -> R.string.role_starch
    FoodRole.PROTEIN -> R.string.role_protein
    FoodRole.DAIRY -> R.string.role_dairy
    FoodRole.VEGETABLE -> R.string.role_vegetable
    FoodRole.FRUIT -> R.string.role_fruit
    FoodRole.FAT -> R.string.role_fat
    FoodRole.SNACK -> R.string.role_snack
}

@StringRes
fun FoodRole.reason() = when (this) {
    FoodRole.GRAIN, FoodRole.STARCH -> R.string.reason_energy
    FoodRole.PROTEIN -> R.string.reason_protein
    FoodRole.DAIRY -> R.string.reason_dairy
    FoodRole.VEGETABLE, FoodRole.FRUIT -> R.string.reason_produce
    FoodRole.FAT -> R.string.reason_fat
    FoodRole.SNACK -> R.string.reason_snack
}

@StringRes
fun WorkoutType.label() = when (this) {
    WorkoutType.WALK -> R.string.workout_walk
    WorkoutType.CARDIO -> R.string.workout_cardio
    WorkoutType.STRENGTH -> R.string.workout_strength
    WorkoutType.BALANCE -> R.string.workout_balance
    WorkoutType.OTHER -> R.string.workout_other
}

@StringRes
fun Intensity.label() = when (this) {
    Intensity.GENTLE -> R.string.intensity_gentle
    Intensity.MODERATE -> R.string.intensity_moderate
    Intensity.VIGOROUS -> R.string.intensity_vigorous
}

@StringRes
fun Intensity.detail() = when (this) {
    Intensity.GENTLE -> R.string.intensity_gentle_detail
    Intensity.MODERATE -> R.string.intensity_moderate_detail
    Intensity.VIGOROUS -> R.string.intensity_vigorous_detail
}

@StringRes
fun Field.label() = when (this) {
    Field.AGE -> R.string.field_age
    Field.HEIGHT_CM -> R.string.field_height
    Field.WEIGHT_KG -> R.string.field_weight
    Field.WAIST_CM -> R.string.field_waist
    Field.BODY_FAT_PERCENT -> R.string.field_body_fat
    Field.MUSCLE_MASS_KG -> R.string.field_muscle
    Field.WATER_PERCENT -> R.string.field_water
    Field.VISCERAL_FAT_LEVEL -> R.string.field_visceral
    Field.RESTING_KCAL -> R.string.field_resting
    Field.WATER_LITERS -> R.string.field_water_liters
    Field.WORKOUT_MINUTES -> R.string.field_minutes
    Field.BODY_WATER_L -> R.string.field_body_water_l
    Field.PROTEIN_KG -> R.string.field_protein
    Field.MINERALS_KG -> R.string.field_minerals
    Field.FAT_MASS_KG -> R.string.field_fat_mass
    Field.FAT_FREE_MASS_KG -> R.string.field_fat_free
    Field.MUSCLE_INDEX -> R.string.field_muscle_index
    Field.WAIST_HIP_RATIO -> R.string.field_waist_hip
    Field.LEAN_LEFT_ARM_KG -> R.string.field_lean_left_arm
    Field.LEAN_RIGHT_ARM_KG -> R.string.field_lean_right_arm
    Field.LEAN_TRUNK_KG -> R.string.field_lean_trunk
    Field.LEAN_LEFT_LEG_KG -> R.string.field_lean_left_leg
    Field.LEAN_RIGHT_LEG_KG -> R.string.field_lean_right_leg
    Field.FAT_LEFT_ARM_KG -> R.string.field_fat_left_arm
    Field.FAT_RIGHT_ARM_KG -> R.string.field_fat_right_arm
    Field.FAT_TRUNK_KG -> R.string.field_fat_trunk
    Field.FAT_LEFT_LEG_KG -> R.string.field_fat_left_leg
    Field.FAT_RIGHT_LEG_KG -> R.string.field_fat_right_leg
}

@StringRes
fun Food.label() = when (this) {
    Food.OATS -> R.string.food_oats
    Food.WHOLE_BREAD -> R.string.food_whole_bread
    Food.WHITE_BREAD -> R.string.food_white_bread
    Food.CORN_TORTILLA -> R.string.food_corn_tortilla
    Food.CORN_FLOUR -> R.string.food_corn_flour
    Food.WHITE_RICE -> R.string.food_white_rice
    Food.BROWN_RICE -> R.string.food_brown_rice
    Food.PASTA -> R.string.food_pasta
    Food.WHOLE_PASTA -> R.string.food_whole_pasta
    Food.POTATO -> R.string.food_potato
    Food.SWEET_POTATO -> R.string.food_sweet_potato
    Food.CASSAVA -> R.string.food_cassava
    Food.QUINOA -> R.string.food_quinoa
    Food.POLENTA -> R.string.food_polenta
    Food.CHICKEN -> R.string.food_chicken
    Food.BEEF -> R.string.food_beef
    Food.PORK -> R.string.food_pork
    Food.WHITE_FISH -> R.string.food_white_fish
    Food.CANNED_TUNA -> R.string.food_canned_tuna
    Food.CANNED_SARDINES -> R.string.food_canned_sardines
    Food.EGGS -> R.string.food_eggs
    Food.LENTILS -> R.string.food_lentils
    Food.CHICKPEAS -> R.string.food_chickpeas
    Food.BLACK_BEANS -> R.string.food_black_beans
    Food.RED_BEANS -> R.string.food_red_beans
    Food.WHITE_BEANS -> R.string.food_white_beans
    Food.TOFU -> R.string.food_tofu
    Food.MILK -> R.string.food_milk
    Food.YOGURT -> R.string.food_yogurt
    Food.FRESH_CHEESE -> R.string.food_fresh_cheese
    Food.SOY_DRINK -> R.string.food_soy_drink
    Food.TOMATO -> R.string.food_tomato
    Food.LETTUCE -> R.string.food_lettuce
    Food.CARROT -> R.string.food_carrot
    Food.ZUCCHINI -> R.string.food_zucchini
    Food.PUMPKIN -> R.string.food_pumpkin
    Food.BROCCOLI -> R.string.food_broccoli
    Food.SPINACH -> R.string.food_spinach
    Food.CABBAGE -> R.string.food_cabbage
    Food.CUCUMBER -> R.string.food_cucumber
    Food.GREEN_BEANS -> R.string.food_green_beans
    Food.EGGPLANT -> R.string.food_eggplant
    Food.BELL_PEPPER -> R.string.food_bell_pepper
    Food.APPLE -> R.string.food_apple
    Food.BANANA -> R.string.food_banana
    Food.ORANGE -> R.string.food_orange
    Food.PEAR -> R.string.food_pear
    Food.MANDARIN -> R.string.food_mandarin
    Food.PAPAYA -> R.string.food_papaya
    Food.MANGO -> R.string.food_mango
    Food.STRAWBERRIES -> R.string.food_strawberries
    Food.PINEAPPLE -> R.string.food_pineapple
    Food.PEACH -> R.string.food_peach
    Food.KIWI -> R.string.food_kiwi
    Food.OLIVE_OIL -> R.string.food_olive_oil
    Food.SUNFLOWER_OIL -> R.string.food_sunflower_oil
    Food.AVOCADO -> R.string.food_avocado
    Food.ALMONDS -> R.string.food_almonds
    Food.WALNUTS -> R.string.food_walnuts
    Food.PEANUTS -> R.string.food_peanuts
    Food.SUNFLOWER_SEEDS -> R.string.food_sunflower_seeds
    Food.PUMPKIN_SEEDS -> R.string.food_pumpkin_seeds
}

/** Número con el separador decimal del teléfono. */
fun Double.text(decimals: Int = 1): String = NumberFormat.getNumberInstance().apply {
    maximumFractionDigits = decimals
    isGroupingUsed = false
}.format(this)

/** Energía redondeada a decenas: más cifras sugerirían una precisión que no existe. */
fun Int.roundedKcal(): Int = (this + 5) / 10 * 10

/** Idioma de los textos de la app, para que las fechas usen el mismo. */
@Composable
private fun appLocale() = Locale.forLanguageTag(stringResource(R.string.language_tag))

@Composable
fun dateText(epochDay: Long): String = dateText(LocalContext.current, epochDay)

fun dateText(context: Context, epochDay: Long): String {
    val locale = Locale.forLanguageTag(context.getString(R.string.language_tag))
    return LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern(context.getString(R.string.date_pattern), locale))
}

@Composable
fun weekdayText(epochDay: Long): String {
    val locale = appLocale()
    return LocalDate.ofEpochDay(epochDay).dayOfWeek.getDisplayName(TextStyle.FULL, locale)
        .replaceFirstChar { it.titlecase(locale) }
}

/** Hora según el formato de 12 o 24 horas del teléfono. */
@Composable
fun timeText(minute: MinuteOfDay): String = timeText(LocalContext.current, minute)

fun timeText(context: Context, minute: MinuteOfDay): String {
    val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
    val locale = Locale.forLanguageTag(context.getString(R.string.language_tag))
    return LocalTime.of(minute / 60, minute % 60).format(DateTimeFormatter.ofPattern(pattern, locale))
}

/** Mensaje de error de un campo, o `null` si está bien. Un campo vacío solo es error si es obligatorio. */
@Composable
fun fieldError(field: Field, text: String, required: Boolean): String? =
    when (val parsed = InputRules.parse(field, text)) {
        ParsedNumber.Empty -> if (required) stringResource(R.string.error_required) else null
        ParsedNumber.NotANumber -> stringResource(
            if (field.allowsDecimals) R.string.error_number else R.string.error_whole_number,
        )
        is ParsedNumber.OutOfRange -> stringResource(R.string.error_range, parsed.min.text(), parsed.max.text())
        is ParsedNumber.Valid -> null
    }

fun valueOf(field: Field, text: String): Double? = (InputRules.parse(field, text) as? ParsedNumber.Valid)?.value

/** Por ejemplo: "2 rebanadas (60 g)", "120 g", "1,4 kg" o "10 g (2 cucharaditas)". */
@Composable
fun amountText(food: Food, grams: Int, units: Int?): String {
    // En la leche y la bebida de soja, un gramo equivale casi a un mililitro.
    if (food == Food.MILK || food == Food.SOY_DRINK) {
        return if (grams >= 1000) stringResource(R.string.liters, (grams / 1000.0).text())
        else stringResource(R.string.milliliters, grams)
    }
    val weight = if (grams >= 1000) stringResource(R.string.kilograms, (grams / 1000.0).text())
    else stringResource(R.string.grams, grams)
    return when {
        units != null -> {
            val plural = if (food == Food.WHOLE_BREAD || food == Food.WHITE_BREAD) R.plurals.slices else R.plurals.units
            stringResource(R.string.amount_with_detail, pluralStringResource(plural, units, units), weight)
        }
        (food == Food.OLIVE_OIL || food == Food.SUNFLOWER_OIL) && grams <= 30 -> {
            val spoons = grams / 5
            stringResource(R.string.amount_with_detail, weight, pluralStringResource(R.plurals.teaspoons, spoons, spoons))
        }
        else -> weight
    }
}
