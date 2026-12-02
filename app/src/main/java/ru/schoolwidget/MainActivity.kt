package ru.schoolwidget

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

/** Заглушка, чтобы приложение можно было запустить из Android Studio. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply {
            text = "Школьный виджет установлен.\n\nУдерживай пустое место на рабочем столе → " +
                "Виджеты → «Школьный виджет»."
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
        })
    }
}
