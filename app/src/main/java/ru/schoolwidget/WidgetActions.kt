package ru.schoolwidget

import android.content.Context
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState

object WidgetKeys {
    /** Какой день недели показан (DayOfWeek.value, 1 = понедельник). */
    val PinnedDay = intPreferencesKey("pinned_day")

    /** До какого момента (мс) держать режим дня; потом виджет вернётся к «следующему уроку». */
    val PinnedUntil = longPreferencesKey("pinned_until")

    /** Параметр клика: какой день открыть. */
    val DayParam = ActionParameters.Key<Int>("day")

    /** Через сколько после последнего нажатия виджет сам вернётся назад. */
    const val TIMEOUT_MS = 60_000L
}

/** Показать расписание выбранного дня (и продлить таймер). */
class ShowDayAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val day = parameters[WidgetKeys.DayParam] ?: return
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[WidgetKeys.PinnedDay] = day
            prefs[WidgetKeys.PinnedUntil] = System.currentTimeMillis() + WidgetKeys.TIMEOUT_MS
        }
        SchoolWidget().update(context, glanceId)
    }
}

/** Вернуться к режиму «следующий урок». */
class CloseDayAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[WidgetKeys.PinnedUntil] = 0L
        }
        SchoolWidget().update(context, glanceId)
    }
}
