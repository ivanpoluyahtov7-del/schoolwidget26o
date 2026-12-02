package ru.schoolwidget

import android.content.Context
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import android.graphics.Color as AColor
import java.time.DayOfWeek
import java.time.LocalDateTime

// Палитра Nothing: чёрный, белый и один красный акцент.
private val White = ColorProvider(Color.White)
private val WhiteSoft = ColorProvider(Color(0x99FFFFFF))
private val WhiteDim = ColorProvider(Color(0x66FFFFFF))
private val Black = ColorProvider(Color.Black)
private val Red = ColorProvider(Color(0xFFD71921))
private val Mono = FontFamily.Monospace

class SchoolWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val now = LocalDateTime.now()

        val prefs = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)
        val pinnedDay = prefs[WidgetKeys.PinnedDay]
        val pinnedUntil = prefs[WidgetKeys.PinnedUntil] ?: 0L
        val pinned = pinnedDay != null && pinnedUntil > System.currentTimeMillis()

        val dayView = if (pinned) {
            ScheduleEngine.dayView(DayOfWeek.of(pinnedDay!!), now)
        } else null
        val state = if (!pinned) ScheduleEngine.compute(now) else null

        // Каждый раз, когда виджет перерисовывается, ставим следующий будильник
        // (в режиме дня — ещё и таймер автовозврата).
        RefreshScheduler.schedule(context, now, if (pinned) pinnedUntil else null)

        provideContent {
            if (dayView != null) DayContent(dayView, now) else Content(state)
        }
    }
}

// ============================================================
//  Общая подложка
// ============================================================
@Composable
private fun Shell(modifier: GlanceModifier = GlanceModifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(ImageProvider(R.drawable.widget_bg))
            .cornerRadius(28.dp)
            .padding(16.dp),
    ) {
        content()
    }
}

private fun iconText(slot: Slot): String =
    if (ScheduleData.SHOW_EMOJI) slot.lesson.emoji else slot.number.toString()


/** Точечный текст (Bitmap). [maxWidthDp] — сколько места доступно, шаг сетки подбирается под него. */
@Composable
private fun DotText(text: String, maxPitchDp: Float, maxWidthDp: Float, white: Boolean = true) {
    val density = LocalContext.current.resources.displayMetrics.density
    val cols = DotMatrix.columns(text)
    val pitchDp = minOf(maxPitchDp, maxWidthDp / cols)
    val pitchPx = (pitchDp * density).toInt().coerceAtLeast(2)
    val bmp = remember(text, pitchPx, white) {
        DotMatrix.render(text, pitchPx, if (white) AColor.WHITE else AColor.parseColor("#D71921"))
    }
    Image(
        provider = ImageProvider(bmp),
        contentDescription = text,
        modifier = GlanceModifier.size((bmp.width / density).dp, (bmp.height / density).dp),
    )
}

// ============================================================
//  Режим 1: «Следующий урок»
// ============================================================
@Composable
private fun Content(state: WidgetState?) {
    if (state == null) {
        Shell {
            Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Уроков нет",
                    style = TextStyle(color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                )
            }
        }
        return
    }

    // Нажатие на виджет открывает расписание этого дня.
    Shell(
        GlanceModifier.clickable(
            actionRunCallback<ShowDayAction>(
                actionParametersOf(WidgetKeys.DayParam to state.date.dayOfWeek.value),
            ),
        ),
    ) {
        Lesson(state)
    }
}

@Composable
private fun Lesson(state: WidgetState) {
    // На низких виджетах влезает только 2 урока в панель «Дальше».
    val maxLater = if (LocalSize.current.height >= 140.dp) 3 else 2
    val panelWidth = 124
    // Ширина левой колонки: весь виджет минус отступы, панель и зазор.
    val leftWidth = LocalSize.current.width.value - 32f - panelWidth - 8f

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // ---------- Левая часть ----------
        Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    provider = ImageProvider(R.drawable.dot_on),
                    contentDescription = null,
                    modifier = GlanceModifier.size(6.dp),
                )
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    "СЛЕДУЮЩИЙ УРОК",
                    style = TextStyle(color = WhiteSoft, fontSize = 10.sp, fontFamily = Mono),
                    maxLines = 1,
                )
            }
            Spacer(GlanceModifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = GlanceModifier
                        .size(44.dp)
                        .background(ImageProvider(R.drawable.icon_bg)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (ScheduleData.SHOW_EMOJI) {
                        Text(state.next.lesson.emoji, style = TextStyle(color = White, fontSize = 24.sp))
                    } else {
                        DotText(state.next.number.toString(), maxPitchDp = 3f, maxWidthDp = 20f)
                    }
                }
                Spacer(GlanceModifier.width(10.dp))
                Column {
                    val hasRoom = state.next.lesson.rooms.isNotBlank()
                    Text(
                        state.next.lesson.subject,
                        style = TextStyle(
                            color = White,
                            fontSize = if (hasRoom) 15.sp else 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = if (hasRoom) 1 else 3,
                    )
                    if (hasRoom) {
                        Spacer(GlanceModifier.height(4.dp))
                        Box(
                            modifier = GlanceModifier
                                .background(ImageProvider(R.drawable.chip_bg))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                "КАБ. ${state.next.lesson.rooms}",
                                style = TextStyle(color = White, fontSize = 10.sp, fontFamily = Mono),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(GlanceModifier.defaultWeight())

            // Время — точечной матрицей.
            val b = state.next.bell
            DotText(
                "${ScheduleEngine.time(b.start)}–${ScheduleEngine.time(b.end)}",
                maxPitchDp = 3.5f,
                maxWidthDp = leftWidth,
            )
            Spacer(GlanceModifier.height(6.dp))
            Text(
                state.dayLabel.uppercase(),
                style = TextStyle(color = WhiteSoft, fontSize = 11.sp, fontFamily = Mono),
                maxLines = 1,
            )
            Spacer(GlanceModifier.height(8.dp))

            // Точки: сколько уроков в дне и какой из них сейчас показан.
            Row(verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until state.totalInDay.coerceAtMost(10)) {
                    Image(
                        provider = ImageProvider(
                            if (i == state.indexInDay) R.drawable.dot_on else R.drawable.dot_off,
                        ),
                        contentDescription = null,
                        modifier = GlanceModifier.size(6.dp),
                    )
                    Spacer(GlanceModifier.width(5.dp))
                }
            }
        }

        Spacer(GlanceModifier.width(8.dp))

        // ---------- Правая панель «Дальше» ----------
        Column(
            modifier = GlanceModifier
                .width(panelWidth.dp)
                .fillMaxHeight()
                .background(ImageProvider(R.drawable.panel_bg))
                .padding(10.dp),
        ) {
            Text(
                "ДАЛЬШЕ",
                style = TextStyle(color = WhiteSoft, fontSize = 10.sp, fontFamily = Mono),
                maxLines = 1,
            )
            Spacer(GlanceModifier.height(6.dp))

            val shown = state.later.take(maxLater)
            if (shown.isEmpty()) {
                Text(
                    "Это последний урок",
                    style = TextStyle(color = White, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                )
            } else {
                shown.forEach { slot ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            iconText(slot),
                            style = TextStyle(color = Red, fontSize = 12.sp, fontFamily = Mono),
                        )
                        Spacer(GlanceModifier.width(6.dp))
                        Text(
                            slot.lesson.short,
                            style = TextStyle(color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                    }
                    Text(
                        if (slot.lesson.rooms.isBlank()) {
                            ScheduleEngine.time(slot.bell.start)
                        } else {
                            "${ScheduleEngine.time(slot.bell.start)} · КАБ. ${slot.lesson.rooms}"
                        },
                        style = TextStyle(color = WhiteSoft, fontSize = 9.sp, fontFamily = Mono),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(5.dp))
                }
            }
        }
    }
}

// ============================================================
//  Режим 2: «Расписание дня» со стрелками ‹ ›
// ============================================================
@Composable
private fun DayContent(view: DayView, now: LocalDateTime) {
    val prev = ScheduleEngine.neighbor(view.day, -1)
    val next = ScheduleEngine.neighbor(view.day, +1)

    Shell {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            // ----- Шапка: день слева, кнопки справа -----
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    view.name,
                    style = TextStyle(color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                if (view.label != null) {
                    Spacer(GlanceModifier.width(8.dp))
                    Image(
                        provider = ImageProvider(R.drawable.dot_on),
                        contentDescription = null,
                        modifier = GlanceModifier.size(6.dp),
                    )
                    Spacer(GlanceModifier.width(5.dp))
                    Text(
                        view.label.uppercase(),
                        style = TextStyle(color = WhiteSoft, fontSize = 10.sp, fontFamily = Mono),
                        maxLines = 1,
                    )
                }
                Spacer(GlanceModifier.defaultWeight())
                RoundButton("‹", R.drawable.btn_bg, ShowDayAction::class.java, prev.value)
                Spacer(GlanceModifier.width(6.dp))
                RoundButton("›", R.drawable.btn_bg, ShowDayAction::class.java, next.value)
                Spacer(GlanceModifier.width(6.dp))
                RoundButton("✕", R.drawable.btn_close_bg, CloseDayAction::class.java, null)
            }

            Spacer(GlanceModifier.height(10.dp))

            // ----- Уроки в две колонки -----
            val half = (view.slots.size + 1) / 2
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    view.slots.take(half).forEach { SlotLine(it, view, now) }
                }
                Spacer(GlanceModifier.width(12.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    view.slots.drop(half).forEach { SlotLine(it, view, now) }
                }
            }
        }
    }
}

@Composable
private fun SlotLine(slot: Slot, view: DayView, now: LocalDateTime) {
    val isToday = view.label == "Сегодня"
    val t = now.toLocalTime()
    // Для сегодняшнего дня уже прошедшие уроки приглушаем, идущий сейчас — красный номер.
    val isPast = isToday && slot.bell.end.isBefore(t)
    val isCurrent = isToday && !slot.bell.start.isAfter(t) && !slot.bell.end.isBefore(t)
    val main = if (isPast) WhiteDim else White
    val soft = if (isPast) WhiteDim else WhiteSoft

    Row(
        modifier = GlanceModifier.padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            iconText(slot),
            modifier = GlanceModifier.width(14.dp),
            style = TextStyle(color = if (isCurrent) Red else soft, fontSize = 11.sp, fontFamily = Mono),
        )
        Text(
            ScheduleEngine.time(slot.bell.start),
            modifier = GlanceModifier.width(36.dp),
            style = TextStyle(color = soft, fontSize = 11.sp, fontFamily = Mono),
            maxLines = 1,
        )
        Text(
            slot.lesson.short,
            style = TextStyle(color = main, fontSize = 12.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
    }
}

@Composable
private fun RoundButton(
    symbol: String,
    background: Int,
    action: Class<out androidx.glance.appwidget.action.ActionCallback>,
    day: Int?,
) {
    val params = if (day != null) actionParametersOf(WidgetKeys.DayParam to day) else actionParametersOf()
    Box(
        modifier = GlanceModifier
            .size(30.dp)
            .background(ImageProvider(background))
            .clickable(actionRunCallback(action, params)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            symbol,
            style = TextStyle(color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold),
        )
    }
}
