package io.github.arukoufx.vidalipe.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.arukoufx.vidalipe.AppState
import io.github.arukoufx.vidalipe.AppViewModel
import io.github.arukoufx.vidalipe.OcrState
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.core.InputRules
import io.github.arukoufx.vidalipe.data.MeasurementEntity

private val reportFields = listOf(
    Field.BODY_FAT_PERCENT, Field.MUSCLE_MASS_KG, Field.WATER_PERCENT, Field.BODY_WATER_L, Field.VISCERAL_FAT_LEVEL, Field.RESTING_KCAL,
)
private val allFields = listOf(Field.WEIGHT_KG, Field.WAIST_CM) + (reportFields + Field.reportExtras).distinct()

private val reportOnly = allFields - Field.WEIGHT_KG - Field.WAIST_CM

/** Cada informe da el agua en una sola unidad. */
private val waterFields = listOf(Field.WATER_PERCENT, Field.BODY_WATER_L)

/** Botones para tomar o elegir una imagen. La cámara es la app de cámara del teléfono. */
@Composable
fun ImageButtons(camera: String, gallery: String, newCapture: () -> Uri, enabled: Boolean = true, onImage: (Uri) -> Unit) {
    var pending by rememberSaveable { mutableStateOf<Uri?>(null) }
    var noCamera by rememberSaveable { mutableStateOf(false) }
    val take = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        pending?.takeIf { ok }?.let(onImage)
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(onImage) }
    OtherButton(camera, enabled, R.drawable.ic_camera) {
        val uri = newCapture()
        pending = uri
        noCamera = runCatching { take.launch(uri) }.isFailure
    }
    if (noCamera) ErrorText(stringResource(R.string.error_camera))
    OtherButton(gallery, enabled, R.drawable.ic_image) {
        pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
}

@Composable
fun MeasureScreen(state: AppState, viewModel: AppViewModel, onBack: () -> Unit) {
    val ocr by viewModel.ocr.collectAsStateWithLifecycle()
    var texts by rememberSaveable { mutableStateOf(mapOf<String, String>()) }
    var fromPhoto by rememberSaveable { mutableStateOf(listOf<String>()) }
    var showExtras by rememberSaveable { mutableStateOf(false) }
    var showReport by rememberSaveable { mutableStateOf(false) }
    var compared by rememberSaveable { mutableStateOf(false) }
    var tried by rememberSaveable { mutableStateOf(false) }
    var unusual by rememberSaveable { mutableStateOf(false) }

    val done = ocr as? OcrState.Done
    LaunchedEffect(done) {
        val found = done?.found.orEmpty().filterKeys { it in allFields }
        // Solo se cargan una vez: al volver a esta pantalla no se pisan las correcciones.
        if (found.isNotEmpty() && fromPhoto.isEmpty()) {
            texts = texts + found.map { (field, candidate) -> field.name to candidate.value.text(2) }
            fromPhoto = found.keys.map { it.name }
            compared = false
        }
    }
    DisposableEffect(Unit) {
        onDispose { if (viewModel.ocr.value != OcrState.Reading) viewModel.ocr.value = OcrState.Idle }
    }

    val save = {
        fun value(field: Field) = valueOf(field, texts[field.name].orEmpty())
        viewModel.addMeasurement(
            MeasurementEntity(
                epochDay = state.today,
                weightKg = value(Field.WEIGHT_KG),
                waistCm = value(Field.WAIST_CM),
                bodyFatPercent = value(Field.BODY_FAT_PERCENT),
                muscleMassKg = value(Field.MUSCLE_MASS_KG),
                waterPercent = value(Field.WATER_PERCENT),
                visceralFatLevel = value(Field.VISCERAL_FAT_LEVEL),
                restingKcal = value(Field.RESTING_KCAL),
                extras = Field.reportExtras.mapNotNull { field -> value(field)?.let { field to it } }.toMap(),
            ),
        )
        onBack()
    }

    @Composable
    fun Input(field: Field, help: String? = null) {
        val candidate = done?.found?.get(field)
        val ocrHelp = when {
            field.name !in fromPhoto ->
                if (field in reportOnly && fromPhoto.isNotEmpty() && texts[field.name].isNullOrBlank()) stringResource(R.string.ocr_missing) else null
            candidate?.doubtful == true -> stringResource(R.string.ocr_doubtful)
            candidate?.isUncertain == true ->
                stringResource(R.string.ocr_uncertain, candidate.alternatives.joinToString("; ") { it.text(2) })
            else -> stringResource(R.string.ocr_check)
        }
        val text = texts[field.name].orEmpty()
        NumberField(
            stringResource(field.label()), text,
            if (tried) fieldError(field, text, false) else null,
            ocrHelp ?: help,
        ) { texts = texts + (field.name to it) }
    }

    Page(stringResource(R.string.measure_title), onBack, R.drawable.ic_measure) {
        Body(stringResource(R.string.measure_intro))
        Input(Field.WEIGHT_KG)
        Input(Field.WAIST_CM, stringResource(R.string.measure_waist_help))
        if (Field.WAIST_HIP_RATIO.name in fromPhoto && texts[Field.WAIST_CM.name].isNullOrBlank()) {
            Callout(stringResource(R.string.waist_missing_title)) { Body(stringResource(R.string.waist_missing)) }
        }

        SectionTitle(stringResource(R.string.measure_report), R.drawable.ic_report)
        Body(stringResource(R.string.measure_report_help))
        ImageButtons(
            stringResource(R.string.measure_camera), stringResource(R.string.measure_gallery),
            viewModel.photos::newCaptureUri, enabled = ocr != OcrState.Reading,
        ) {
            // Una foto nueva reemplaza lo leído de la anterior.
            texts = texts - fromPhoto.toSet()
            fromPhoto = emptyList()
            viewModel.readReport(it)
        }
        when (ocr) {
            OcrState.Idle -> Unit
            OcrState.Reading -> Body(stringResource(R.string.ocr_reading))
            OcrState.Failed -> ErrorText(stringResource(R.string.ocr_failed))
            is OcrState.Done ->
                if (done?.found.isNullOrEmpty()) ErrorText(stringResource(R.string.ocr_nothing))
                else Callout(stringResource(R.string.ocr_done_title)) { Body(stringResource(R.string.ocr_done)) }
        }
        // Los campos del informe aparecen al pedirlos o cuando la foto encontró números.
        if (showReport || fromPhoto.isNotEmpty()) {
            // Si la hoja trae datos por partes, se muestran todos: lo que no se pudo leer no queda oculto.
            val detailed = fromPhoto.count { name -> Field.reportExtras.any { it.name == name } } >= 2
            val water = waterFields.filter { texts[it.name].orEmpty().isNotBlank() }.ifEmpty { waterFields }
            reportFields.filter { it !in waterFields || it in water }.forEach {
                Input(it, if (it in water && water.size == 2) stringResource(R.string.measure_water_help) else null)
            }
            // Lo leído de la foto siempre se ve, para poder compararlo antes de guardar.
            (Field.reportExtras - Field.BODY_WATER_L).filter { showExtras || detailed || it.name in fromPhoto || texts[it.name].orEmpty().isNotBlank() }.forEach { Input(it) }
            if (!showExtras && !detailed) OtherButton(stringResource(R.string.measure_extras), icon = R.drawable.ic_add) { showExtras = true }
        } else {
            OtherButton(stringResource(R.string.measure_type), icon = R.drawable.ic_report) { showReport = true }
        }

        if (fromPhoto.isNotEmpty()) {
            CheckRow(stringResource(R.string.ocr_confirm), checked = compared) { compared = it }
        }
        val filled = allFields.filter { texts[it.name].orEmpty().isNotBlank() }
        if (tried) {
            if (filled.isEmpty()) ErrorText(stringResource(R.string.measure_empty))
            else if (fromPhoto.isNotEmpty() && !compared) ErrorText(stringResource(R.string.ocr_confirm_missing))
        }
        MainButton(stringResource(R.string.save), enabled = ocr != OcrState.Reading) {
            tried = true
            val valid = filled.isNotEmpty() && filled.all { valueOf(it, texts.getValue(it.name)) != null }
            if (valid && (fromPhoto.isEmpty() || compared)) {
                val weight = valueOf(Field.WEIGHT_KG, texts[Field.WEIGHT_KG.name].orEmpty())
                val last = state.latestWeight
                if (weight != null && last != null &&
                    InputRules.weightNeedsConfirmation(last.weightKg, state.today - last.epochDay, weight)
                ) unusual = true else save()
            }
        }
    }
    if (unusual) {
        ConfirmDialog(
            stringResource(R.string.measure_unusual_title),
            stringResource(
                R.string.measure_unusual,
                state.latestWeight?.weightKg?.text().orEmpty(),
                texts[Field.WEIGHT_KG.name].orEmpty(),
            ),
            stringResource(R.string.measure_unusual_confirm),
            { unusual = false },
            save,
        )
    }
}
