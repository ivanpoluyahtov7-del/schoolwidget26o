package ru.schoolwidget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint

/**
 * Рисует текст точечной матрицей 5×7 — фирменный шрифт Nothing.
 * Glance не умеет подключать свои шрифты, поэтому текст превращается в Bitmap.
 */
object DotMatrix {

    private val glyphs: Map<Char, List<String>> = mapOf(
        '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
        '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
        '2' to listOf("01110", "10001", "00001", "00010", "00100", "01000", "11111"),
        '3' to listOf("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
        '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
        '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
        '6' to listOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
        '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
        '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
        '9' to listOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
        ':' to listOf("0", "0", "1", "0", "1", "0", "0"),
        '–' to listOf("000", "000", "000", "111", "000", "000", "000"),
    )

    const val ROWS = 7

    /** Ширина текста в «точках» (с межбуквенными промежутками). */
    fun columns(text: String): Int =
        text.sumOf { glyphs[it]?.first()?.length ?: 0 } + (text.length - 1).coerceAtLeast(0)

    /** [pitchPx] — шаг сетки в пикселях. */
    fun render(text: String, pitchPx: Int, color: Int): Bitmap {
        val cols = columns(text)
        val bmp = Bitmap.createBitmap(
            (cols * pitchPx).coerceAtLeast(1),
            ROWS * pitchPx,
            Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        val r = pitchPx * 0.38f

        var x = 0
        for (ch in text) {
            val g = glyphs[ch] ?: continue
            for (row in 0 until ROWS) {
                for (col in g[row].indices) {
                    if (g[row][col] == '1') {
                        canvas.drawCircle(
                            (x + col + 0.5f) * pitchPx,
                            (row + 0.5f) * pitchPx,
                            r,
                            paint,
                        )
                    }
                }
            }
            x += g[0].length + 1
        }
        return bmp
    }
}
