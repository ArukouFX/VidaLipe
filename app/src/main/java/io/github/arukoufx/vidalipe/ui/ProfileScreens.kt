package io.github.arukoufx.vidalipe.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.arukoufx.vidalipe.AppState
import io.github.arukoufx.vidalipe.AppViewModel
import io.github.arukoufx.vidalipe.BuildConfig
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.ActivityLevel
import io.github.arukoufx.vidalipe.core.AgeRules
import io.github.arukoufx.vidalipe.core.Condition
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.core.Restriction
import io.github.arukoufx.vidalipe.core.Sex
import io.github.arukoufx.vidalipe.core.Source
import io.github.arukoufx.vidalipe.data.ProfileEntity
import io.github.arukoufx.vidalipe.widget.TodayWidget
import java.time.LocalDate

@Composable
fun WelcomeScreen(onStart: () -> Unit) = Page(stringResource(R.string.welcome_title), null, brand = true) {
    Text(stringResource(R.string.welcome_slogan), style = MaterialTheme.typography.titleMedium)
    Body(stringResource(R.string.welcome_what))
    Panel {
        CardTitle(R.drawable.ic_lock, stringResource(R.string.welcome_privacy_title))
        Body(stringResource(R.string.welcome_privacy))
    }
    Panel {
        CardTitle(R.drawable.ic_health, stringResource(R.string.welcome_health_title))
        Body(stringResource(R.string.welcome_health))
    }
    MainButton(stringResource(R.string.welcome_start), onClick = onStart)
}

/** Alta y edición. El peso solo se pide en el alta: después se actualiza con mediciones. */
@Composable
fun BasicsScreen(current: ProfileEntity?, today: Long, onBack: () -> Unit, onSave: (ProfileEntity, Double?) -> Unit) {
    val currentAge = current?.let { AgeRules.currentAge(it.recordedAge, it.recordedAgeDay, today) }
    var age by rememberSaveable { mutableStateOf(currentAge?.toString().orEmpty()) }
    var height by rememberSaveable { mutableStateOf(current?.heightCm?.text().orEmpty()) }
    var weight by rememberSaveable { mutableStateOf("") }
    var sex by rememberSaveable { mutableStateOf(current?.sex) }
    var tried by rememberSaveable { mutableStateOf(false) }

    Page(stringResource(R.string.basics_title), onBack, R.drawable.ic_person) {
        Body(stringResource(R.string.basics_why))
        NumberField(stringResource(R.string.field_age), age, if (tried) fieldError(Field.AGE, age, true) else null) { age = it }
        NumberField(
            stringResource(R.string.field_height), height,
            if (tried) fieldError(Field.HEIGHT_CM, height, true) else null,
            stringResource(R.string.height_help),
        ) { height = it }
        if (current == null) {
            NumberField(
                stringResource(R.string.field_weight), weight,
                if (tried) fieldError(Field.WEIGHT_KG, weight, true) else null,
            ) { weight = it }
        } else {
            Note(stringResource(R.string.basics_edit_note))
        }
        SectionTitle(stringResource(R.string.basics_sex))
        Note(stringResource(R.string.basics_sex_help))
        Column(Modifier.selectableGroup()) {
            ChoiceRow(stringResource(R.string.sex_female), selected = sex == Sex.FEMALE) { sex = Sex.FEMALE }
            ChoiceRow(stringResource(R.string.sex_male), selected = sex == Sex.MALE) { sex = Sex.MALE }
        }
        if (tried && sex == null) ErrorText(stringResource(R.string.error_required))
        MainButton(stringResource(if (current == null) R.string.next else R.string.save)) {
            tried = true
            val ageValue = valueOf(Field.AGE, age)?.toInt()
            val heightValue = valueOf(Field.HEIGHT_CM, height)
            val weightValue = valueOf(Field.WEIGHT_KG, weight)
            val chosenSex = sex
            if (ageValue != null && heightValue != null && chosenSex != null && (current != null || weightValue != null)) {
                val keepsAge = current != null && ageValue == currentAge
                val base = current ?: ProfileEntity(
                    recordedAge = ageValue, recordedAgeDay = today, sex = chosenSex, heightCm = heightValue,
                )
                onSave(
                    base.copy(
                        // Si la edad no cambió, se conserva la fecha original para que siga avanzando bien.
                        recordedAge = if (keepsAge) base.recordedAge else ageValue,
                        recordedAgeDay = if (keepsAge) base.recordedAgeDay else today,
                        sex = chosenSex,
                        heightCm = heightValue,
                    ),
                    weightValue,
                )
            }
        }
    }
}

@Composable
fun HealthScreen(current: Set<Condition>?, onBack: (() -> Unit)?, onSave: (Set<Condition>) -> Unit) {
    var chosen by rememberSaveable { mutableStateOf(current.orEmpty().map { it.name }) }
    var none by rememberSaveable { mutableStateOf(current?.isEmpty() ?: false) }
    var tried by rememberSaveable { mutableStateOf(false) }

    Page(stringResource(R.string.health_title), onBack, R.drawable.ic_health) {
        Body(stringResource(R.string.health_why))
        Column {
            Condition.entries.forEach { condition ->
                CheckRow(stringResource(condition.label()), checked = condition.name in chosen) { checked ->
                    chosen = if (checked) chosen + condition.name else chosen - condition.name
                    if (checked) none = false
                }
            }
            CheckRow(stringResource(R.string.health_none), checked = none) {
                none = it
                if (it) chosen = emptyList()
            }
        }
        if (tried && !none && chosen.isEmpty()) ErrorText(stringResource(R.string.health_missing))
        MainButton(stringResource(R.string.save)) {
            tried = true
            if (none || chosen.isNotEmpty()) onSave(chosen.map(Condition::valueOf).toSet())
        }
    }
}

@Composable
fun ActivityScreen(profile: ProfileEntity, viewModel: AppViewModel, onBack: () -> Unit) =
    Page(stringResource(R.string.activity_title), onBack, R.drawable.ic_walk) {
        Body(stringResource(R.string.activity_why))
        Column(Modifier.selectableGroup()) {
            ActivityLevel.entries.forEach { level ->
                ChoiceRow(stringResource(level.label()), stringResource(level.detail()), profile.activity == level) {
                    viewModel.updateProfile { copy(activity = level) }
                }
            }
            ChoiceRow(stringResource(R.string.activity_unknown), selected = profile.activity == null) {
                viewModel.updateProfile { copy(activity = null) }
            }
        }
    }

@Composable
fun RestrictionsScreen(profile: ProfileEntity, viewModel: AppViewModel, onBack: () -> Unit) =
    Page(stringResource(R.string.restrictions_title), onBack, R.drawable.ic_block) {
        Body(stringResource(R.string.restrictions_why))
        Column {
            Restriction.entries.forEach { restriction ->
                CheckRow(stringResource(restriction.label()), checked = restriction in profile.restrictions) { checked ->
                    viewModel.updateProfile {
                        copy(restrictions = if (checked) restrictions + restriction else restrictions - restriction)
                    }
                }
            }
        }
        Callout(stringResource(R.string.restrictions_allergy_title)) { Body(stringResource(R.string.restrictions_warning)) }
    }

@Composable
fun ProfileScreen(state: AppState, viewModel: AppViewModel, open: (Screen) -> Unit, onBack: () -> Unit) {
    val profile = state.stored.profile ?: return
    val soft by viewModel.softColors.collectAsStateWithLifecycle()
    val none = stringResource(R.string.not_set)
    Page(stringResource(R.string.profile_title), onBack, R.drawable.ic_person) {
        val age = AgeRules.currentAge(profile.recordedAge, profile.recordedAgeDay, state.today)
        NavRow(
            stringResource(R.string.profile_basics),
            stringResource(R.string.profile_basics_detail, age, profile.heightCm.text()),
            R.drawable.ic_person,
        ) { open(Screen.BASICS) }
        NavRow(stringResource(R.string.health_title), null, R.drawable.ic_health) { open(Screen.HEALTH) }
        SectionTitle(stringResource(R.string.profile_section_optional))
        NavRow(
            stringResource(R.string.activity_title),
            profile.activity?.let { stringResource(it.label()) } ?: none,
            R.drawable.ic_walk,
        ) { open(Screen.ACTIVITY) }
        val restrictions = profile.restrictions.sorted().map { stringResource(it.label()) }
        NavRow(
            stringResource(R.string.restrictions_title),
            restrictions.joinToString(", ").ifEmpty { none },
            R.drawable.ic_block,
        ) { open(Screen.RESTRICTIONS) }
        NavRow(stringResource(R.string.profile_report), stringResource(R.string.profile_report_detail), R.drawable.ic_report) { open(Screen.MEASURE) }
        NavRow(stringResource(R.string.profile_photo), stringResource(R.string.profile_photo_detail), R.drawable.ic_camera) { open(Screen.PHOTOS) }
        SectionTitle(stringResource(R.string.profile_section_app))
        NavRow(
            stringResource(R.string.colors_title),
            stringResource(if (soft) R.string.colors_soft else R.string.colors_neon),
            R.drawable.ic_palette,
        ) { open(Screen.COLORS) }
        NavRow(stringResource(R.string.pdf_menu), stringResource(R.string.pdf_detail), R.drawable.ic_pdf) { open(Screen.SUMMARY) }
        val lock by viewModel.lockEnabled.collectAsStateWithLifecycle()
        NavRow(
            stringResource(R.string.lock_title), stringResource(if (lock) R.string.lock_on else R.string.lock_off),
            R.drawable.ic_lock,
        ) { open(Screen.LOCK) }
        val context = LocalContext.current
        if (TodayWidget.canPin(context)) {
            NavRow(stringResource(R.string.widget_add), stringResource(R.string.widget_detail), R.drawable.ic_widget) {
                TodayWidget.pin(context)
            }
        }
        val last by viewModel.lastBackup.collectAsStateWithLifecycle()
        NavRow(
            stringResource(R.string.data_title),
            last?.let { stringResource(R.string.backup_last, dateText(it)) } ?: stringResource(R.string.backup_never),
            R.drawable.ic_save,
        ) { open(Screen.DATA) }
        NavRow(stringResource(R.string.sources_title), null, R.drawable.ic_book) { open(Screen.SOURCES) }
    }
}

@Composable
fun ColorsScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val soft by viewModel.softColors.collectAsStateWithLifecycle()
    Page(stringResource(R.string.colors_title), onBack, R.drawable.ic_palette) {
        Column(Modifier.selectableGroup()) {
            ChoiceRow(stringResource(R.string.colors_neon), stringResource(R.string.colors_neon_detail), !soft) {
                viewModel.setSoftColors(false)
            }
            ChoiceRow(stringResource(R.string.colors_soft), stringResource(R.string.colors_soft_detail), soft) {
                viewModel.setSoftColors(true)
            }
        }
    }
}

@Composable
fun DataScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    var confirmImport by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) viewModel.export(uri)
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.import(uri)
    }
    Page(stringResource(R.string.data_title), onBack, R.drawable.ic_save) {
        Callout(stringResource(R.string.data_warning_title)) { Body(stringResource(R.string.data_warning)) }
        SectionTitle(stringResource(R.string.data_export_title))
        Body(stringResource(R.string.data_export_text))
        MainButton(stringResource(R.string.data_export)) { export.launch("VidaLipe-${LocalDate.now()}.zip") }
        SectionTitle(stringResource(R.string.data_import_title))
        Body(stringResource(R.string.data_import_text))
        OtherButton(stringResource(R.string.data_import)) { confirmImport = true }
        SectionTitle(stringResource(R.string.data_delete_title))
        Body(stringResource(R.string.data_delete_text))
        OtherButton(stringResource(R.string.data_delete)) { confirmDelete = true }
    }
    if (confirmImport) {
        ConfirmDialog(
            stringResource(R.string.data_import_title), stringResource(R.string.data_import_confirm),
            stringResource(R.string.data_import_yes), { confirmImport = false },
        ) { import.launch(arrayOf("application/zip", "application/octet-stream")) }
    }
    if (confirmDelete) {
        ConfirmDialog(
            stringResource(R.string.data_delete_title), stringResource(R.string.data_delete_text),
            stringResource(R.string.data_delete), { confirmDelete = false },
        ) { viewModel.deleteEverything() }
    }
}

@Composable
fun SourcesScreen(onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Page(stringResource(R.string.sources_title), onBack, R.drawable.ic_book) {
        Body(stringResource(R.string.sources_intro))
        Source.entries.filter { it != Source.PROJECT_RULE }.forEach { source ->
            NavRow(source.citation, stringResource(R.string.sources_open)) {
                // Sin navegador instalado no hay nada que abrir.
                runCatching { uriHandler.openUri(source.url) }
            }
        }
        SectionTitle(stringResource(R.string.sources_rules))
        Body(stringResource(R.string.sources_rules_text))
        Note(stringResource(R.string.sources_food))
        SectionTitle(stringResource(R.string.sources_licenses))
        Body(stringResource(R.string.sources_license))
        Note(stringResource(R.string.sources_third))
        Note(stringResource(R.string.sources_version, BuildConfig.VERSION_NAME))
    }
}
