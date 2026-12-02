package ru.schoolwidget

import java.time.DayOfWeek
import java.time.LocalTime

/**
 * Один урок.
 * [rooms]  — кабинет; пустая строка = кабинет не показывается.
 * [short]  — короткое название для узкой панели «Дальше».
 * [emoji]  — если не указан, подбирается по названию.
 */
data class Lesson(
    val subject: String,
    val rooms: String = "",
    val short: String = subject,
    val emoji: String = emojiFor(subject),
)

/** Время одного звонка (урока по счёту). */
data class Bell(val start: LocalTime, val end: LocalTime)

/**
 * ============================================================
 *  ТУТ МЕНЯЕТСЯ РАСПИСАНИЕ
 * ============================================================
 * Урок №N в списке дня идёт по звонку №N (нулевой урок = первый в списке).
 * Дни без записи (суббота, воскресенье) считаются выходными.
 */
object ScheduleData {

    /** true — показывать эмодзи предметов (цветные), false — номера уроков (строго чёрно-белый вид). */
    const val SHOW_EMOJI = false

    private fun b(sh: Int, sm: Int, eh: Int, em: Int) =
        Bell(LocalTime.of(sh, sm), LocalTime.of(eh, em))

    val bells: List<Bell> = listOf(
        b(8, 0, 8, 40),     // 0 урок
        b(9, 0, 9, 40),     // 1
        b(9, 50, 10, 30),   // 2
        b(10, 40, 11, 20),  // 3
        b(11, 40, 12, 20),  // 4
        b(12, 40, 13, 20),  // 5
        b(13, 30, 14, 10),  // 6
        b(14, 20, 15, 0),   // 7
    )

    val week: Map<DayOfWeek, List<Lesson>> = mapOf(
        DayOfWeek.MONDAY to listOf(
            Lesson("Разговоры о важном", short = "РоВ"),
            Lesson("Алгебра"),
            Lesson("Русский язык"),
            Lesson("Химия"),
            Lesson("Физика"),
            Lesson("Английский"),
            Lesson("Физ-ра"),
            Lesson("Герои Вологодчины"),
        ),
        DayOfWeek.TUESDAY to listOf(
            Lesson("Обществознание"),
            Lesson("География"),
            Lesson("Русский язык"),
            Lesson("Родной (русский) язык", short = "Родной язык"),
            Lesson("История"),
            Lesson("Литература"),
            Lesson("Алгебра"),
            Lesson("Классный час"),
        ),
        DayOfWeek.WEDNESDAY to listOf(
            Lesson("Литература"),
            Lesson("Физика"),
            Lesson("Английский"),
            Lesson("Алгебра"),
            Lesson("Химия"),
            Lesson("Алгебра"),
            Lesson("География"),
            Lesson("Литература"),
        ),
        DayOfWeek.THURSDAY to listOf(
            Lesson("Алгебра"),
            Lesson("Физика"),
            Lesson("Русский язык"),
            Lesson("Физ-ра"),
            Lesson("Биология"),
            Lesson("Информатика"),
            Lesson("Английский"),
        ),
        DayOfWeek.FRIDAY to listOf(
            Lesson("Подготовка к ОГЭ по математике", short = "ОГЭ: математика"),
            Lesson("ОБРЗ"),
            Lesson("Биология"),
            Lesson("Подготовка к ОГЭ по математике", short = "ОГЭ: математика"),
            Lesson("История"),
            Lesson("Труды"),
            Lesson("Подготовка к ОГЭ по географии", short = "ОГЭ: география"),
            Lesson("Подготовка к ОГЭ по информатике", short = "ОГЭ: информатика"),
        ),
    )
}

/** Эмодзи по ключевым словам в названии предмета. */
fun emojiFor(subject: String): String {
    val s = subject.lowercase()
    return when {
        "огэ" in s || "егэ" in s -> "📝"
        s == "ров" || "разговоры о важном" in s -> "💬"
        "классный час" in s -> "🏫"
        "обрз" in s || "обж" in s -> "🛡"
        "вологод" in s -> "🏞"
        "истор" in s -> "🏛"
        "алгебр" in s -> "➗"
        "геометр" in s -> "📐"
        "матем" in s -> "➗"
        "изо" in s || "рисов" in s -> "🎨"
        "англ" in s -> "🇬🇧"
        "немец" in s -> "🇩🇪"
        "франц" in s -> "🇫🇷"
        "физкульт" in s || "физ-ра" in s -> "⚽"
        "физик" in s -> "⚛️"
        "хим" in s -> "🧪"
        "биолог" in s -> "🧬"
        "географ" in s -> "🌍"
        "информат" in s -> "💻"
        "музык" in s -> "🎵"
        "литер" in s -> "📚"
        "русск" in s -> "📖"
        "общество" in s -> "⚖️"
        "технолог" in s || "труд" in s -> "🔧"
        else -> "📘"
    }
}
