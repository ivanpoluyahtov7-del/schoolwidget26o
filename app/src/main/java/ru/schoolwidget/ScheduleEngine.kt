package ru.schoolwidget

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

/** Урок вместе со своим звонком; [number] — номер урока (0 = нулевой). */
data class Slot(val lesson: Lesson, val bell: Bell, val number: Int)

/** Режим «следующий урок». */
data class WidgetState(
    val date: LocalDate,       // дата, на которую выпал ближайший урок
    val dayLabel: String,      // «Сегодня», «Завтра», «Понедельник»
    val next: Slot,            // ближайший урок
    val indexInDay: Int,       // позиция урока в дне — для точек
    val totalInDay: Int,       // сколько всего уроков в этот день
    val later: List<Slot>,     // что идёт после него в тот же день
    val refreshAt: LocalDateTime, // когда виджет надо перерисовать
)

/** Режим «расписание дня» (после нажатия на виджет). */
data class DayView(
    val day: DayOfWeek,
    val name: String,          // «Среда»
    val label: String?,        // «Сегодня» / «Завтра» / null
    val slots: List<Slot>,
)

object ScheduleEngine {

    private val ru = Locale("ru")

    fun slotsFor(day: DayOfWeek): List<Slot> =
        ScheduleData.week[day].orEmpty().mapIndexedNotNull { i, lesson ->
            ScheduleData.bells.getOrNull(i)?.let { Slot(lesson, it, i) }
        }

    fun compute(now: LocalDateTime): WidgetState? {
        val today = now.toLocalDate()

        // Ищем ближайший день (до 7 дней вперёд), где ещё есть урок.
        for (offset in 0..7) {
            val date = today.plusDays(offset.toLong())
            val slots = slotsFor(date.dayOfWeek)
            if (slots.isEmpty()) continue

            // Сегодня — только те, что ещё не начались; в другие дни — с первого.
            val idx = slots.indexOfFirst { offset > 0 || it.bell.start.isAfter(now.toLocalTime()) }
            if (idx == -1) continue

            val refreshAt = if (offset == 0) {
                // Когда урок начнётся, «следующим» станет уже другой.
                LocalDateTime.of(today, slots[idx].bell.start)
            } else {
                // В другие дни меняется только подпись — после полуночи.
                LocalDateTime.of(today.plusDays(1), LocalTime.of(0, 0, 5))
            }

            return WidgetState(
                date = date,
                dayLabel = dayLabel(offset, date),
                next = slots[idx],
                indexInDay = idx,
                totalInDay = slots.size,
                later = slots.drop(idx + 1),
                refreshAt = refreshAt,
            )
        }
        return null
    }

    /** Когда в следующий раз обновлять виджет (даже если уроков нет вообще). */
    fun nextRefresh(now: LocalDateTime): LocalDateTime =
        compute(now)?.refreshAt
            ?: LocalDateTime.of(now.toLocalDate().plusDays(1), LocalTime.of(0, 0, 5))

    fun dayView(day: DayOfWeek, now: LocalDateTime): DayView {
        val offset = (day.value - now.dayOfWeek.value + 7) % 7
        return DayView(
            day = day,
            name = dayName(day),
            label = when (offset) {
                0 -> "Сегодня"
                1 -> "Завтра"
                else -> null
            },
            slots = slotsFor(day),
        )
    }

    /** Соседний учебный день (пропускает выходные). [dir] = +1 вперёд, -1 назад. */
    fun neighbor(day: DayOfWeek, dir: Int): DayOfWeek {
        for (k in 1..7) {
            val d = DayOfWeek.of(((day.value - 1 + dir * k) % 7 + 7) % 7 + 1)
            if (ScheduleData.week[d].orEmpty().isNotEmpty()) return d
        }
        return day
    }

    private fun dayName(day: DayOfWeek): String =
        day.getDisplayName(TextStyle.FULL_STANDALONE, ru).replaceFirstChar { it.uppercase(ru) }

    private fun dayLabel(offset: Int, date: LocalDate): String = when (offset) {
        0 -> "Сегодня"
        1 -> "Завтра"
        else -> dayName(date.dayOfWeek)
    }

    fun time(t: LocalTime): String = "${t.hour}:${t.minute.toString().padStart(2, '0')}"

    fun range(b: Bell): String = "${time(b.start)} – ${time(b.end)}"
}
