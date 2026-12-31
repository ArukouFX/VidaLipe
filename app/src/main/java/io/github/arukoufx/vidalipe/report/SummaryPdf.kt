package io.github.arukoufx.vidalipe.report

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.StringRes
import io.github.arukoufx.vidalipe.AppState
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.AgeRules
import io.github.arukoufx.vidalipe.core.Field
import io.github.arukoufx.vidalipe.core.Origin
import io.github.arukoufx.vidalipe.core.Results
import io.github.arukoufx.vidalipe.core.Sex
import io.github.arukoufx.vidalipe.core.SleepNight
import io.github.arukoufx.vidalipe.core.SleepRules
import io.github.arukoufx.vidalipe.core.WeightPoint
import io.github.arukoufx.vidalipe.core.WorkoutTracking
import io.github.arukoufx.vidalipe.data.MeasurementEntity
import io.github.arukoufx.vidalipe.ui.dateText
import io.github.arukoufx.vidalipe.ui.label
import io.github.arukoufx.vidalipe.ui.text
import java.io.OutputStream
import kotlin.math.roundToInt

/** Una línea del resumen: qué es, cuánto y de dónde sale. */
data class SummaryRow(val name: String, val value: String, val origin: Origin? = null)

data class SummarySection(val title: String, val rows: List<SummaryRow>, val chart: List<WeightPoint> = emptyList())

/**
 * Resumen para llevar a un profesional. Se arma en el teléfono.
 * No incluye fotos ni las respuestas de seguridad.
 */
object SummaryPdf {
    private const val WIDTH = 595
    private const val HEIGHT = 842
    private const val MARGIN = 48f
    private const val MAX_MEASUREMENTS = 12
    private const val DAYS = 30

    fun sections(context: Context, state: AppState): List<SummarySection> {
        fun t(@StringRes id: Int, vararg args: Any) = context.getString(id, *args)
        fun date(day: Long) = dateText(context, day)
        val stored = state.stored
        val profile = stored.profile ?: return emptyList()
        val since = state.today - DAYS + 1
        return buildList {
            val age = AgeRules.currentAge(profile.recordedAge, profile.recordedAgeDay, state.today)
            add(
                SummarySection(
                    t(R.string.pdf_data),
                    listOf(
                        SummaryRow(t(R.string.pdf_age), t(R.string.pdf_years, age)),
                        SummaryRow(t(R.string.basics_sex), t(if (profile.sex == Sex.FEMALE) R.string.sex_female else R.string.sex_male)),
                        SummaryRow(t(R.string.pdf_height), "${profile.heightCm.text()} cm", Origin.MEASURED),
                        SummaryRow(t(R.string.activity_title), profile.activity?.let { t(it.label()) } ?: t(R.string.not_set)),
                    ),
                ),
            )
            if (state.mayShowBodyTrend) {
                fun trend(@StringRes title: Int, unit: String, read: (MeasurementEntity) -> Double?) {
                    val points = stored.measurements.mapNotNull { m -> read(m)?.let { WeightPoint(m.epochDay, it) } }
                    if (points.isEmpty()) return
                    val rows = points.takeLast(MAX_MEASUREMENTS).reversed()
                        .map { SummaryRow(date(it.epochDay), "${it.kg.text()} $unit", Origin.MEASURED) }
                    add(SummarySection(t(title), rows, points))
                }
                trend(R.string.tracking_weight, "kg") { it.weightKg }
                trend(R.string.tracking_waist, "cm") { it.waistCm }
            }
            (state.results as? Results.Ready)?.let { r ->
                val rows = listOfNotNull(
                    SummaryRow(t(R.string.bmi_title), r.bmi.value.text(), Origin.CALCULATED),
                    r.waist?.let {
                        SummaryRow(t(R.string.waist_title), t(R.string.waist_value, (it.ratio * 100).roundToInt()), Origin.CALCULATED)
                    },
                    SummaryRow(
                        t(R.string.energy_title), t(R.string.energy_value, r.energy.dailyLowKcal, r.energy.dailyHighKcal), Origin.ESTIMATED,
                    ),
                )
                add(SummarySection(t(R.string.pdf_results), rows))
                // El informe tiene grasa y músculo: solo va si la persona puede ver sus resultados.
                state.latestReport?.let { m ->
                    val percent = context.getString(R.string.percent_value)
                    add(
                        SummarySection(
                            t(R.string.report_title) + ", " + date(m.epochDay),
                            listOfNotNull(
                                m.bodyFatPercent?.let { SummaryRow(t(R.string.report_name_fat), percent.format(it.text()), Origin.REPORTED) },
                                m.muscleMassKg?.let { SummaryRow(t(R.string.report_name_muscle), t(R.string.kilograms, it.text()), Origin.REPORTED) },
                                m.waterPercent?.let { SummaryRow(t(R.string.report_name_water), percent.format(it.text()), Origin.REPORTED) },
                                m.visceralFatLevel?.let { SummaryRow(t(R.string.report_name_visceral), it.text(), Origin.REPORTED) },
                                m.restingKcal?.let { SummaryRow(t(R.string.report_name_resting), t(R.string.kcal_value, it.roundToInt()), Origin.REPORTED) },
                            ) + Field.reportExtras.mapNotNull { field ->
                                m.extras[field]?.let { SummaryRow(t(field.label()), it.text(2), Origin.REPORTED) }
                            },
                        ),
                    )
                }
            }
            val nights = stored.sleep.map { SleepNight(it.wakeDay, it.asleep, it.awake) }
            val sleep = SleepRules.average(nights, state.today, DAYS)
            val water = stored.water.filter { it.epochDay in since..state.today && it.ml > 0 }
            val habits = listOfNotNull(
                sleep?.let {
                    SummaryRow(t(R.string.pdf_sleep, it.nights), t(R.string.duration_both, it.minutes / 60, it.minutes % 60), Origin.NOTED)
                },
                if (water.isEmpty()) null else SummaryRow(
                    t(R.string.pdf_water, water.size), t(R.string.liters, (water.sumOf { it.ml } / water.size / 1000.0).text()), Origin.NOTED,
                ),
            )
            if (habits.isNotEmpty()) add(SummarySection(t(R.string.pdf_habits), habits))
            val monday = WorkoutTracking.weekStart(state.today)
            val weeks = (0L..3L).map { monday - it * 7 }.map { start ->
                val minutes = stored.workouts.filter { it.epochDay in start..start + 6 }.sumOf { it.minutes }
                SummaryRow(t(R.string.pdf_week, date(start)), t(R.string.duration_minutes, minutes), Origin.NOTED)
            }
            if (stored.workouts.any { it.epochDay >= monday - 21 }) add(SummarySection(t(R.string.workout_title), weeks))
        }
    }

    fun write(context: Context, state: AppState, output: OutputStream) {
        val sections = sections(context, state)
        val document = PdfDocument()
        try {
            val writer = Writer(context, document)
            writer.text(context.getString(R.string.pdf_title), 20f, bold = true, color = VIOLET)
            writer.text(context.getString(R.string.pdf_date, dateText(context, state.today)), 11f)
            writer.text(context.getString(R.string.pdf_notice), 11f)
            sections.forEach(writer::section)
            writer.finish()
            document.writeTo(output)
        } finally {
            // Si algo falló a mitad de una página, cerrar también falla y taparía el error original.
            runCatching { document.close() }
        }
    }

    private val VIOLET = Color.rgb(99, 58, 143)
    private val INK = Color.rgb(33, 26, 41)
    private val DIM = Color.rgb(81, 71, 92)
    private val LINE = Color.rgb(214, 204, 223)

    private class Writer(private val context: Context, private val document: PdfDocument) {
        private var number = 0
        private lateinit var page: PdfDocument.Page
        private lateinit var canvas: Canvas
        private var y = 0f

        init {
            newPage()
        }

        private fun newPage() {
            if (number > 0) closePage()
            number++
            page = document.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, number).create())
            canvas = page.canvas
            y = MARGIN
        }

        private fun closePage() {
            canvas.drawText(context.getString(R.string.pdf_page, number), MARGIN, HEIGHT - 24f, paint(9f, DIM))
            document.finishPage(page)
        }

        fun finish() = closePage()

        private fun reserve(height: Float) {
            if (y + height > HEIGHT - MARGIN) newPage()
        }

        private fun paint(size: Float, color: Int, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

        fun text(value: String, size: Float, bold: Boolean = false, color: Int = INK) {
            val layout = StaticLayout.Builder
                .obtain(value, 0, value.length, paint(size, color, bold), (WIDTH - 2 * MARGIN).toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
            reserve(layout.height.toFloat())
            canvas.save()
            canvas.translate(MARGIN, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 4f
        }

        fun section(section: SummarySection) {
            // El título no queda solo al pie de una página.
            reserve(if (section.chart.size >= 2) 160f else 64f)
            y += 12f
            text(section.title, 14f, bold = true, color = VIOLET)
            if (section.chart.size >= 2) chart(section.chart)
            section.rows.forEach(::row)
        }

        private fun row(row: SummaryRow) {
            reserve(20f)
            canvas.drawText(row.name, MARGIN, y + 13f, paint(11f, INK))
            canvas.drawText(row.value, 330f, y + 13f, paint(11f, INK, bold = true))
            row.origin?.let { canvas.drawText(context.getString(it.label()), 470f, y + 13f, paint(10f, DIM)) }
            canvas.drawLine(MARGIN, y + 19f, WIDTH - MARGIN, y + 19f, Paint().apply { color = LINE; strokeWidth = 0.6f })
            y += 20f
        }

        /** Igual que en la app: la escala abarca al menos 4 unidades. */
        private fun chart(points: List<WeightPoint>) {
            val height = 80f
            val low = points.minOf { it.kg }
            val high = points.maxOf { it.kg }
            val padding = ((4.0 - (high - low)) / 2).coerceAtLeast((high - low) * 0.1)
            val bottom = low - padding
            val top = high + padding
            val left = MARGIN + 34f
            val right = WIDTH - MARGIN
            val label = paint(9f, DIM)
            val grid = Paint().apply { color = LINE; strokeWidth = 0.8f }
            canvas.drawLine(left, y, right, y, grid)
            canvas.drawLine(left, y + height, right, y + height, grid)
            canvas.drawText(top.text(), MARGIN, y + 4f, label)
            canvas.drawText(bottom.text(), MARGIN, y + height + 4f, label)
            val days = points.last().epochDay - points.first().epochDay
            val path = Path()
            points.forEachIndexed { i, p ->
                val fraction = if (days == 0L) i / points.lastIndex.toFloat() else (p.epochDay - points.first().epochDay) / days.toFloat()
                val x = left + 4 + fraction * (right - left - 8)
                val at = y + ((top - p.kg) / (top - bottom)).toFloat() * height
                if (i == 0) path.moveTo(x, at) else path.lineTo(x, at)
            }
            canvas.drawPath(
                path,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = VIOLET; style = Paint.Style.STROKE; strokeWidth = 1.8f },
            )
            y += height + 14f
            canvas.drawText(dateText(context, points.first().epochDay), left, y, label)
            val last = dateText(context, points.last().epochDay)
            canvas.drawText(last, right - label.measureText(last), y, label)
            y += 8f
        }
    }
}
