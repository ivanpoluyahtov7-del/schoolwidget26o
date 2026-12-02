package ru.schoolwidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

/** Точка входа виджета для системы. */
class SchoolWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SchoolWidget()
}

/** Ловит будильник «пора перерисовать» и смену времени/даты/часового пояса. */
class RefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                // provideGlance сам поставит следующий будильник
                SchoolWidget().updateAll(context)
            } finally {
                pending.finish()
            }
        }
    }
}

object RefreshScheduler {
    private const val ACTION_REFRESH = "ru.schoolwidget.REFRESH"

    /** Ставит будильник на момент, когда изменится «следующий урок». */
    fun schedule(
        context: Context,
        now: LocalDateTime = LocalDateTime.now(),
        pinnedUntilMillis: Long? = null,
    ) {
        val at = ScheduleEngine.nextRefresh(now)
        var millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // Если открыт режим дня — ещё и вернуть виджет назад по таймауту.
        if (pinnedUntilMillis != null) millis = minOf(millis, pinnedUntilMillis)

        val intent = Intent(context, RefreshReceiver::class.java).setAction(ACTION_REFRESH)
        val pi = PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val alarms = context.getSystemService(AlarmManager::class.java)
        // Неточный будильник: разрешения не нужны, сработает с небольшой задержкой.
        alarms.setAndAllowWhileIdle(AlarmManager.RTC, millis, pi)
    }
}
