package io.github.arukoufx.vidalipe.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.arukoufx.vidalipe.core.Exercise
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Dibujo de línea en una hoja de 100 x 100. Cada trazo es una lista de x, y. */
private class Figure(
    val head: Pair<Int, Int>,
    val body: List<List<Int>>,
    val props: List<List<Int>> = emptyList(),
    val arrows: List<List<Int>> = emptyList(),
)

private val floor = listOf(5, 94, 95, 94)
private val chairInFront = listOf(listOf(72, 45, 72, 92), listOf(72, 66, 92, 66, 92, 92))
private val chairBehind = listOf(listOf(24, 30, 24, 92), listOf(24, 61, 54, 61, 54, 92))
private val wall = listOf(86, 8, 86, 92)
private val seatedBody = listOf(listOf(34, 26, 34, 57, 60, 59, 60, 91, 69, 91))

private fun figureOf(exercise: Exercise): Figure = when (exercise) {
    Exercise.SIT_TO_STAND -> Figure(
        66 to 20, listOf(listOf(62, 29, 46, 55, 62, 63, 57, 91, 67, 91), listOf(61, 32, 78, 44)),
        listOf(listOf(16, 32, 16, 92), listOf(16, 63, 42, 63, 42, 92)), listOf(listOf(88, 66, 88, 34)),
    )
    Exercise.MINI_SQUAT -> Figure(
        49 to 23, listOf(listOf(46, 32, 38, 60, 54, 72, 45, 91, 55, 91), listOf(46, 36, 58, 48, 72, 45)),
        chairInFront, listOf(listOf(20, 38, 20, 66)),
    )
    Exercise.CALF_RAISE -> Figure(
        46 to 16, listOf(listOf(46, 25, 46, 55, 46, 82, 55, 91), listOf(46, 31, 58, 45, 72, 45)),
        chairInFront, listOf(listOf(26, 88, 26, 60)),
    )
    Exercise.WALL_PRESS -> Figure(
        60 to 20, listOf(listOf(57, 29, 46, 60, 32, 91, 42, 91), listOf(56, 33, 68, 46, 86, 35)),
        listOf(wall), listOf(listOf(18, 34, 40, 34)),
    )
    Exercise.SIDEWAYS_WALK -> Figure(
        44 to 16, listOf(listOf(44, 25, 44, 56, 32, 91), listOf(44, 56, 58, 91), listOf(30, 52, 44, 31, 58, 52)),
        arrows = listOf(listOf(70, 60, 94, 60)),
    )
    Exercise.HEEL_TO_TOE -> Figure(
        46 to 16, listOf(
            listOf(46, 25, 46, 56, 30, 91, 45, 91), listOf(46, 56, 50, 91, 65, 91), listOf(30, 48, 46, 31, 62, 48),
        ),
        arrows = listOf(listOf(72, 74, 94, 74)),
    )
    Exercise.ONE_LEG_STAND -> Figure(
        44 to 16, listOf(listOf(44, 25, 44, 56, 44, 91, 53, 91), listOf(44, 56, 60, 66, 54, 81), listOf(44, 31, 86, 36)),
        listOf(wall), listOf(listOf(72, 86, 72, 62)),
    )
    Exercise.CHEST_STRETCH -> Figure(
        50 to 16, listOf(
            listOf(50, 25, 50, 58), listOf(16, 40, 50, 31, 84, 40), listOf(40, 91, 40, 63, 50, 58, 60, 63, 60, 91),
        ),
        listOf(listOf(30, 61, 30, 92), listOf(30, 61, 70, 61, 70, 92)), listOf(listOf(18, 54, 4, 54), listOf(82, 54, 96, 54)),
    )
    Exercise.UPPER_BODY_TWIST -> Figure(
        50 to 16, listOf(
            listOf(50, 25, 50, 58), listOf(50, 30, 37, 44, 58, 34), listOf(50, 30, 63, 44, 42, 34),
            listOf(40, 91, 40, 63, 50, 58, 60, 63, 60, 91),
        ),
        listOf(listOf(30, 61, 30, 92), listOf(30, 61, 70, 61, 70, 92)), listOf(listOf(70, 24, 92, 24), listOf(30, 24, 8, 24)),
    )
    Exercise.HIP_MARCH -> Figure(
        34 to 16, seatedBody + listOf(listOf(34, 57, 60, 44, 62, 74, 71, 74), listOf(34, 31, 40, 58)),
        chairBehind, listOf(listOf(86, 76, 86, 48)),
    )
    Exercise.ANKLE_STRETCH -> Figure(
        34 to 16, seatedBody + listOf(listOf(34, 57, 82, 62, 86, 50), listOf(34, 31, 40, 58)),
        chairBehind, listOf(listOf(95, 68, 95, 46)),
    )
    Exercise.ARM_CURL -> Figure(
        34 to 16, seatedBody + listOf(listOf(34, 31, 38, 49, 54, 37), listOf(50, 32, 58, 42)),
        chairBehind, listOf(listOf(74, 52, 74, 28)),
    )
}

/** Dibujo del movimiento. Los pasos escritos dicen lo mismo, por eso no lleva descripción. */
@Composable
fun ExerciseFigure(exercise: Exercise) {
    val figure = figureOf(exercise)
    val person = MaterialTheme.colorScheme.secondary
    val thing = MaterialTheme.colorScheme.outline
    val arrow = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.size(132.dp)) {
        val unit = size.width / 100f
        fun point(x: Int, y: Int) = Offset(x * unit, y * unit)
        fun path(points: List<Int>) = Path().apply {
            points.chunked(2).forEachIndexed { i, (x, y) -> point(x, y).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
        }
        fun stroke(width: Float) = Stroke(width * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
        (figure.props + listOf(floor)).forEach { drawPath(path(it), thing, style = stroke(2f)) }
        figure.body.forEach { drawPath(path(it), person, style = stroke(5f)) }
        drawCircle(person, 8 * unit, point(figure.head.first, figure.head.second))
        figure.arrows.forEach { (x1, y1, x2, y2) ->
            val end = point(x2, y2)
            drawPath(path(listOf(x1, y1, x2, y2)), arrow, style = stroke(2.5f))
            val angle = atan2((y2 - y1).toFloat(), (x2 - x1).toFloat())
            listOf(2.5f, -2.5f).forEach { side ->
                val tip = Offset(end.x + 7 * unit * cos(angle + side), end.y + 7 * unit * sin(angle + side))
                drawLine(arrow, end, tip, 2.5f * unit, StrokeCap.Round)
            }
        }
    }
}
