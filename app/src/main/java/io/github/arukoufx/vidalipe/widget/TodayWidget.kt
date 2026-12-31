package io.github.arukoufx.vidalipe.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.toArgb
import io.github.arukoufx.vidalipe.AppState
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.VidaApp
import io.github.arukoufx.vidalipe.core.MealClock
import io.github.arukoufx.vidalipe.core.MealSlot
import io.github.arukoufx.vidalipe.core.MenuResult
import io.github.arukoufx.vidalipe.core.WaterRules
import io.github.arukoufx.vidalipe.reminders.Reminders
import io.github.arukoufx.vidalipe.ui.Palette
import io.github.arukoufx.vidalipe.ui.icon
import io.github.arukoufx.vidalipe.ui.label
import io.github.arukoufx.vidalipe.ui.timeText
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Resumen del día en la pantalla de inicio: comida, agua y ejercicio.
 * Cualquiera puede verlo, así que nunca muestra peso, medidas, fotos ni condiciones de salud.
 */
class TodayWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != ACTION_REFRESH && intent.action != AppWidgetManager.ACTION_APPWIDGET_UPDATE) return
        val result = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                refresh(context.applicationContext as VidaApp)
            } finally {
                result.finish()
            }
        }
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(pending(context))
    }

    companion object {
        private const val ACTION_REFRESH = "io.github.arukoufx.vidalipe.WIDGET"

        /** Lee los datos y actualiza. Sin un widget puesto no hace nada. */
        suspend fun refresh(app: VidaApp) {
            if (ids(app).isEmpty()) return
            val now = LocalDateTime.now()
            update(app, AppState.from(app.repository.stored().first(), now.toLocalDate().toEpochDay()), now)
        }

        fun update(app: VidaApp, state: AppState, now: LocalDateTime = LocalDateTime.now()) {
            val ids = ids(app)
            if (ids.isEmpty()) return
            AppWidgetManager.getInstance(app).updateAppWidget(ids, views(app, state, app.settings.softColors, now))
            // Sin despertar el teléfono: se actualiza al encender la pantalla si ya pasó la hora.
            val next = listOfNotNull(MealClock.nextChange(now), nextWater(state, now)).min()
            app.getSystemService(AlarmManager::class.java).set(
                AlarmManager.RTC, next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pending(app),
            )
        }

        fun canPin(context: Context): Boolean =
            AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

        /** El teléfono pregunta dónde ponerlo. */
        fun pin(context: Context) {
            AppWidgetManager.getInstance(context)
                .requestPinAppWidget(ComponentName(context, TodayWidget::class.java), null, null)
        }

        internal fun views(context: Context, state: AppState, soft: Boolean, now: LocalDateTime): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_today)
            views.setInt(R.id.widget, "setBackgroundResource", if (soft) R.drawable.widget_soft else R.drawable.widget_neon)
            views.setOnClickPendingIntent(R.id.widget, Reminders.openApp(context))

            // Sin menú no se dice el motivo, porque puede ser una condición de salud.
            val type = MealClock.mealAt(now.hour * 60 + now.minute)
            val own = state.ownPlan[MealSlot(state.weekday, type)].takeIf { state.usesOwnPlan }
            val meals = (state.menu as? MenuResult.Ready)?.takeUnless { state.usesOwnPlan }?.days
                ?.get(state.weekday)?.meals.orEmpty()
            val meal = meals.firstOrNull { it.type == type }
            views.setViewVisibility(R.id.meal_row, if (meal == null && own == null) View.GONE else View.VISIBLE)
            if (meal != null) {
                views.row(
                    MEAL, soft, meal.type.icon(), context.getString(meal.type.label()),
                    meal.portions.take(2).joinToString(", ") { context.getString(it.food.label()) },
                )
            }
            if (own != null) views.row(MEAL, soft, type.icon(), context.getString(type.label()), own.lines().joinToString(", "))
            views.row(
                WATER, soft, R.drawable.ic_water, context.getString(R.string.today_water),
                nextWater(state, now)?.let {
                    context.getString(R.string.today_water_next, timeText(context, it.hour * 60 + it.minute))
                } ?: context.getString(R.string.today_water_off),
            )
            val minutes = state.stored.workouts.filter { it.epochDay == state.today }.sumOf { it.minutes }
            views.row(
                WORKOUT, soft, R.drawable.ic_walk, context.getString(R.string.workout_title),
                if (minutes == 0) context.getString(R.string.today_workout_empty)
                else context.getString(R.string.duration_minutes, minutes),
            )
            return views
        }

        private class Row(val icon: Int, val title: Int, val text: Int)

        private val MEAL = Row(R.id.meal_icon, R.id.meal_title, R.id.meal_text)
        private val WATER = Row(R.id.water_icon, R.id.water_title, R.id.water_text)
        private val WORKOUT = Row(R.id.workout_icon, R.id.workout_title, R.id.workout_text)

        private fun RemoteViews.row(row: Row, soft: Boolean, @DrawableRes icon: Int, title: String, text: String) {
            val colors = if (soft) Palette.soft else Palette.neon
            setImageViewResource(row.icon, icon)
            setInt(row.icon, "setColorFilter", colors.secondary.toArgb())
            setTextViewText(row.title, title)
            setTextColor(row.title, colors.onSurface.toArgb())
            setTextViewText(row.text, text)
            setTextColor(row.text, colors.onSurfaceVariant.toArgb())
        }

        private fun nextWater(state: AppState, now: LocalDateTime) =
            state.stored.reminders?.takeIf { it.waterEnabled }?.let { WaterRules.next(it.waterPlan(), now) }

        private fun ids(context: Context): IntArray =
            AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, TodayWidget::class.java))

        private fun pending(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context, 0, Intent(context, TodayWidget::class.java).setAction(ACTION_REFRESH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
