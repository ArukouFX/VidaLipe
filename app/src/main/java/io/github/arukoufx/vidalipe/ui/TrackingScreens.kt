package io.github.arukoufx.vidalipe.ui

import android.graphics.Bitmap
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.arukoufx.vidalipe.AppState
import io.github.arukoufx.vidalipe.AppViewModel
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.core.Intensity
import io.github.arukoufx.vidalipe.core.Origin
import io.github.arukoufx.vidalipe.core.SleepRules
import io.github.arukoufx.vidalipe.core.Source
import io.github.arukoufx.vidalipe.core.WeightPoint
import io.github.arukoufx.vidalipe.core.WeightTracking
import io.github.arukoufx.vidalipe.core.Workout
import io.github.arukoufx.vidalipe.core.WorkoutTracking
import io.github.arukoufx.vidalipe.core.WorkoutType
import io.github.arukoufx.vidalipe.data.MeasurementEntity
import io.github.arukoufx.vidalipe.data.PhotoEntity
import io.github.arukoufx.vidalipe.data.WorkoutEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class Metric(@param:StringRes val title: Int, @param:StringRes val unit: Int, @param:DrawableRes val icon: Int, val read: (MeasurementEntity) -> Double?) {
    WEIGHT(R.string.tracking_weight, R.string.unit_kg, R.drawable.ic_measure, { it.weightKg }),
    WAIST(R.string.tracking_waist, R.string.unit_cm, R.drawable.ic_waist, { it.waistCm }),
}

private enum class Trend(@param:StringRes val title: Int, @param:DrawableRes val icon: Int, val screen: Screen) {
    WEIGHT(R.string.tracking_weight, R.drawable.ic_measure, Screen.WEIGHT),
    WAIST(R.string.tracking_waist, R.drawable.ic_waist, Screen.WAIST),
    SLEEP(R.string.sleep_title, R.drawable.ic_sleep, Screen.SLEEP),
}

@Composable
fun TrackingScreen(state: AppState, open: (Screen) -> Unit, onBack: () -> Unit) =
    Page(stringResource(R.string.tracking_title), onBack, R.drawable.ic_progress) {
        var trend by rememberSaveable { mutableStateOf(Trend.WEIGHT) }
        Column(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) {
            // Tres por fila; con letra grande, uno debajo del otro.
            Trend.entries.chunked(if (LocalDensity.current.fontScale > 1.15f) 1 else 3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { SegmentButton(stringResource(it.title), trend == it, Modifier.weight(1f)) { trend = it } }
                }
            }
        }
        TrendCard(state, trend) { open(trend.screen) }
        NavRow(stringResource(R.string.home_results), stringResource(R.string.today_results), R.drawable.ic_results) { open(Screen.RESULTS) }
        NavRow(stringResource(R.string.tracking_workout), countText(state.stored.workouts.size), R.drawable.ic_walk) { open(Screen.WORKOUT) }
        NavRow(stringResource(R.string.tracking_photos), countText(state.stored.photos.size), R.drawable.ic_camera) { open(Screen.PHOTOS) }
        MainButton(stringResource(R.string.measure_title), icon = R.drawable.ic_add) { open(Screen.MEASURE) }
    }

@Composable
private fun countText(n: Int) =
    if (n == 0) stringResource(R.string.tracking_count_none) else pluralStringResource(R.plurals.records, n, n)

@Composable
private fun TrendCard(state: AppState, trend: Trend, onOpen: () -> Unit) = Panel(onOpen) {
    val metric = when (trend) {
        Trend.WEIGHT -> Metric.WEIGHT
        Trend.WAIST -> Metric.WAIST
        Trend.SLEEP -> null
    }
    val origin = if (metric == null) Origin.NOTED else Origin.MEASURED
    if (metric != null && !state.mayShowBodyTrend) {
        CardTitle(trend.icon, stringResource(trend.title), tappable = true)
        Body(stringResource(R.string.tracking_no_trend))
        return@Panel
    }
    val points = if (metric != null) state.points(metric)
    else state.stored.sleep.map { WeightPoint(it.wakeDay, (SleepRules.duration(it.asleep, it.awake) ?: 0) / 60.0) }
    CardTitle(trend.icon, stringResource(trend.title), if (points.isEmpty()) null else origin, true)
    if (points.isEmpty()) {
        Body(stringResource(R.string.tracking_count_none))
        return@Panel
    }
    val unit = stringResource(metric?.unit ?: R.string.unit_hours)
    Text(
        stringResource(R.string.record_value, points.last().kg.text(), unit),
        style = MaterialTheme.typography.displaySmall,
    )
    if (points.size >= 2) LineChart(stringResource(trend.title), unit, points, height = 110.dp)
}

private fun AppState.points(metric: Metric) =
    stored.measurements.mapNotNull { row -> metric.read(row)?.let { WeightPoint(row.epochDay, it) } }

@Composable
fun MetricScreen(metric: Metric, state: AppState, viewModel: AppViewModel, open: (Screen) -> Unit, onBack: () -> Unit) {
    val rows = state.stored.measurements.filter { metric.read(it) != null }
    val points = state.points(metric)
    var toDelete by rememberSaveable { mutableLongStateOf(0L) }
    val unit = stringResource(metric.unit)
    ListPage(stringResource(metric.title), onBack, metric.icon) {
        item { MainButton(stringResource(R.string.measure_title), icon = R.drawable.ic_add) { open(Screen.MEASURE) } }
        if (!state.mayShowBodyTrend) {
            item { Body(stringResource(R.string.tracking_no_trend)) }
            return@ListPage
        }
        if (points.size >= 2) {
            item {
                Panel {
                    Text(stringResource(R.string.record_value, points.last().kg.text(), unit), style = MaterialTheme.typography.displaySmall)
                    LineChart(stringResource(metric.title), unit, points)
                    val change = checkNotNull(WeightTracking.totalChangeKg(points))
                    val signed = (if (change > 0) "+" else "") + change.text()
                    Body(stringResource(R.string.tracking_change, dateText(points.first().epochDay), signed, unit))
                    if (metric == Metric.WEIGHT) Note(stringResource(R.string.tracking_variation))
                }
            }
        } else {
            item { Body(stringResource(R.string.tracking_first)) }
        }
        if (metric == Metric.WEIGHT) {
            val notices = WeightTracking.notices(points)
            if (notices.isNotEmpty()) {
                item {
                    Callout(stringResource(R.string.weight_notice_title)) {
                        notices.forEach { Body(stringResource(it.label())) }
                        Note(stringResource(R.string.source, Source.AAFP_WEIGHT_LOSS.citation))
                    }
                }
            }
        }
        if (rows.isNotEmpty()) item { SectionTitle(stringResource(R.string.tracking_records)); OriginTag(Origin.MEASURED) }
        items(rows.asReversed(), key = { it.id }) { row ->
            RecordRow(
                stringResource(R.string.record_value, checkNotNull(metric.read(row)).text(), unit),
                dateText(row.epochDay),
            ) { toDelete = row.id }
        }
    }
    // Los cálculos necesitan un peso: el único registro con peso no se puede borrar.
    val isOnlyWeight = state.stored.measurements.filter { it.weightKg != null }.singleOrNull()?.id == toDelete
    if (toDelete != 0L && isOnlyWeight) {
        AlertDialog(
            onDismissRequest = { toDelete = 0L },
            text = { Body(stringResource(R.string.delete_only_weight)) },
            confirmButton = {
                TextButton({ toDelete = 0L }, Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.close)) }
            },
        )
    } else if (toDelete != 0L) {
        ConfirmDialog(
            stringResource(R.string.delete_record_title), stringResource(R.string.delete_measurement_text),
            stringResource(R.string.delete), { toDelete = 0L },
        ) { viewModel.deleteMeasurement(toDelete) }
    }
}

@Composable
fun RecordRow(title: String, date: String, onDelete: () -> Unit) = Panel {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Body(title)
            Note(date)
        }
        val description = stringResource(R.string.delete_record_label, date)
        TextButton(onDelete, Modifier.heightIn(min = 56.dp).semantics { contentDescription = description }) {
            Text(stringResource(R.string.delete))
        }
    }
}

/** Una sola serie. La lista de registros de abajo tiene todos los valores. */
@Composable
private fun LineChart(title: String, unit: String, points: List<WeightPoint>, height: Dp = 170.dp) {
    val line = MaterialTheme.colorScheme.secondary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val surface = MaterialTheme.colorScheme.surfaceVariant
    val first = points.first()
    val last = points.last()
    // La escala abarca al menos 4 unidades: así un cambio pequeño no parece enorme.
    val low = points.minOf { it.kg }
    val high = points.maxOf { it.kg }
    val padding = ((4.0 - (high - low)) / 2).coerceAtLeast((high - low) * 0.1)
    val bottom = low - padding
    val top = high + padding
    val description = stringResource(
        R.string.tracking_chart, title.lowercase(),
        stringResource(R.string.record_value, first.kg.text(), unit), stringResource(R.string.record_value, last.kg.text(), unit),
    )
    Column(Modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
        Note(stringResource(R.string.record_value, top.text(), unit))
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val radius = 5.dp.toPx()
            val days = (last.epochDay - first.epochDay).coerceAtLeast(1)
            fun position(index: Int, point: WeightPoint): Offset {
                val fraction = if (last.epochDay == first.epochDay) index / points.lastIndex.toFloat()
                else (point.epochDay - first.epochDay) / days.toFloat()
                return Offset(
                    radius * 2 + fraction * (size.width - radius * 4),
                    ((top - point.kg) / (top - bottom)).toFloat() * size.height,
                )
            }
            listOf(0f, size.height / 2, size.height).forEach { y ->
                drawLine(grid, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            val positions = points.mapIndexed(::position)
            val path = Path().apply {
                positions.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
            }
            drawPath(path, line, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            listOf(positions.first(), positions.last()).forEach {
                drawCircle(surface, radius + 2.dp.toPx(), it)
                drawCircle(line, radius, it)
            }
        }
        Note(stringResource(R.string.record_value, bottom.text(), unit))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Note(dateText(first.epochDay))
            Note(dateText(last.epochDay))
        }
    }
}

/** Impide capturas y miniaturas del sistema mientras se ven fotos del cuerpo. */
@Composable
private fun SecureScreen(viewModel: AppViewModel) {
    val window = LocalActivity.current?.window
    DisposableEffect(window) {
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        // Con el bloqueo encendido, toda la app sigue protegida.
        onDispose { if (!viewModel.lockEnabled.value) window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
}

@Composable
fun PhotosScreen(state: AppState, viewModel: AppViewModel, onBack: () -> Unit) {
    SecureScreen(viewModel)
    val photos = state.stored.photos
    var toDelete by rememberSaveable { mutableLongStateOf(0L) }
    var before by rememberSaveable { mutableIntStateOf(0) }
    var after by rememberSaveable { mutableIntStateOf(Int.MAX_VALUE) }
    ListPage(stringResource(R.string.photos_title), onBack, R.drawable.ic_camera) {
        if (!state.mayUseBodyPhotos) {
            item { Body(stringResource(R.string.photos_unavailable)) }
        } else {
            item { Body(stringResource(R.string.photos_intro)) }
            item { Note(stringResource(R.string.photos_privacy)) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ImageButtons(
                        stringResource(R.string.photos_camera), stringResource(R.string.photos_gallery),
                        viewModel.photos::newCaptureUri, onImage = viewModel::addPhoto,
                    )
                }
            }
            if (photos.size >= 2) {
                item {
                    val left = before.coerceIn(0, photos.lastIndex)
                    val right = after.coerceIn(0, photos.lastIndex)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(stringResource(R.string.photos_compare))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PhotoChoice(photos, left, viewModel, Modifier.weight(1f)) { before = it }
                            PhotoChoice(photos, right, viewModel, Modifier.weight(1f)) { after = it }
                        }
                    }
                }
            }
        }
        if (photos.isNotEmpty()) item { SectionTitle(stringResource(R.string.tracking_records)) }
        items(photos.asReversed(), key = { it.id }) { photo ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (photos.size == 1 && state.mayUseBodyPhotos) StoredPhoto(photo, viewModel, Modifier.fillMaxWidth(0.6f))
                RecordRow(stringResource(R.string.photo_record), dateText(photo.epochDay)) { toDelete = photo.id }
            }
        }
    }
    photos.firstOrNull { it.id == toDelete }?.let { photo ->
        ConfirmDialog(
            stringResource(R.string.delete_record_title), stringResource(R.string.delete_record_text),
            stringResource(R.string.delete), { toDelete = 0L },
        ) { viewModel.deletePhoto(photo) }
    }
}

@Composable
private fun PhotoChoice(
    photos: List<PhotoEntity>, index: Int, viewModel: AppViewModel, modifier: Modifier, onChange: (Int) -> Unit,
) = Column(modifier, Arrangement.spacedBy(8.dp)) {
    StoredPhoto(photos[index], viewModel, Modifier.fillMaxWidth())
    Note(dateText(photos[index].epochDay))
    OtherButton(stringResource(R.string.photos_older), enabled = index > 0) { onChange(index - 1) }
    OtherButton(stringResource(R.string.photos_newer), enabled = index < photos.lastIndex) { onChange(index + 1) }
}

@Composable
private fun StoredPhoto(photo: PhotoEntity, viewModel: AppViewModel, modifier: Modifier) {
    val bitmap by produceState<Bitmap?>(null, photo.fileName) {
        value = withContext(Dispatchers.IO) { viewModel.photos.load(photo.fileName, 500) }
    }
    val description = stringResource(R.string.photos_description, dateText(photo.epochDay))
    bitmap?.let { Image(it.asImageBitmap(), description, modifier.aspectRatio(0.6f)) }
}

@Composable
fun WorkoutScreen(state: AppState, viewModel: AppViewModel, open: (Screen) -> Unit, onBack: () -> Unit) {
    var type by rememberSaveable { mutableStateOf(WorkoutType.WALK) }
    var intensity by rememberSaveable { mutableStateOf(Intensity.MODERATE) }
    var minutes by rememberSaveable { mutableStateOf("") }
    var tried by rememberSaveable { mutableStateOf(false) }
    var toDelete by rememberSaveable { mutableLongStateOf(0L) }
    val workouts = state.stored.workouts
    ListPage(stringResource(R.string.workout_title), onBack, R.drawable.ic_walk) {
        item {
            NavRow(stringResource(R.string.plan_title), stringResource(R.string.plan_detail), R.drawable.ic_calendar) { open(Screen.PLAN) }
        }
        item { WeekPanel(state) }
        item {
            Column(Modifier.selectableGroup()) {
                SectionTitle(stringResource(R.string.workout_add), R.drawable.ic_add)
                WorkoutType.entries.forEach { ChoiceRow(stringResource(it.label()), selected = type == it, icon = it.icon()) { type = it } }
            }
        }
        item {
            Column(Modifier.selectableGroup()) {
                SectionTitle(stringResource(R.string.workout_intensity))
                Intensity.entries.forEach {
                    ChoiceRow(stringResource(it.label()), stringResource(it.detail()), intensity == it) { intensity = it }
                }
            }
        }
        item {
            NumberField(
                stringResource(R.string.field_minutes), minutes,
                if (tried) fieldError(Field.WORKOUT_MINUTES, minutes, true) else null,
            ) { minutes = it }
        }
        item {
            MainButton(stringResource(R.string.save)) {
                val value = valueOf(Field.WORKOUT_MINUTES, minutes)
                tried = value == null
                if (value != null) {
                    viewModel.addWorkout(
                        WorkoutEntity(epochDay = state.today, type = type, minutes = value.toInt(), intensity = intensity),
                    )
                    minutes = ""
                }
            }
        }
        item { Note(stringResource(R.string.workout_safety)) }
        if (workouts.isNotEmpty()) item { SectionTitle(stringResource(R.string.tracking_records)) }
        items(workouts.asReversed(), key = { it.id }) { workout ->
            RecordRow(
                stringResource(
                    R.string.workout_record, stringResource(workout.type.label()), workout.minutes,
                    stringResource(workout.intensity.label()).lowercase(),
                ),
                dateText(workout.epochDay),
            ) { toDelete = workout.id }
        }
    }
    if (toDelete != 0L) {
        ConfirmDialog(
            stringResource(R.string.delete_record_title), stringResource(R.string.delete_record_text),
            stringResource(R.string.delete), { toDelete = 0L },
        ) { viewModel.deleteWorkout(toDelete) }
    }
}

@Composable
private fun WeekPanel(state: AppState) = Panel {
    val week = WorkoutTracking.summarizeWeek(
        state.stored.workouts.map { Workout(it.epochDay, it.type, it.minutes, it.intensity) }, state.today,
    )
    val reference = state.person?.let(WorkoutTracking::reference)
    CardTitle(R.drawable.ic_calendar, stringResource(R.string.workout_week))
    Text(stringResource(R.string.workout_total, week.totalMinutes), style = MaterialTheme.typography.displaySmall)
    if (reference == null) {
        Body(stringResource(R.string.workout_blocked))
    } else {
        Details {
            Body(stringResource(R.string.workout_moderate, week.moderateEquivalentMinutes))
            Body(stringResource(R.string.workout_strength_days, week.strengthDays))
            if (reference.balanceDays != null) Body(stringResource(R.string.workout_balance_days, week.balanceDays))
            Note(
                stringResource(R.string.workout_reference, reference.minutes, reference.strengthDays) +
                    reference.balanceDays?.let { " " + stringResource(R.string.workout_reference_balance, it) }.orEmpty(),
            )
            Note(stringResource(R.string.source, Source.WHO_ACTIVITY.citation))
        }
    }
}
