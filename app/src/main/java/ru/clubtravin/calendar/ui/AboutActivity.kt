package ru.clubtravin.calendar.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import ru.clubtravin.calendar.R

/** Экран «О приложении» (доступен из Настроек). */
class AboutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        // Фон по сезону текущего месяца (как на главном экране)
        val m = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)
        val bgRes = when (m) {
            11, 0, 1 -> R.drawable.page_bg_winter
            2, 3, 4 -> R.drawable.page_bg_spring
            5, 6, 7 -> R.drawable.page_bg_summer
            else -> R.drawable.page_bg_autumn
        }
        findViewById<ImageView>(R.id.pageBg).setImageResource(bgRes)

        findViewById<android.view.View>(R.id.backButton).setOnClickListener { finish() }

        findViewById<android.view.View>(R.id.checkUpdatesButton).setOnClickListener {
            ru.clubtravin.calendar.api.UpdateChecker.checkManual(this) { info ->
                ru.clubtravin.calendar.api.UpdateChecker.showUpdateDialog(this, info)
            }
        }

        val webVersionText = findViewById<TextView>(R.id.webVersionText)
        webVersionText.text = "Web-версия для iPhone и других устройств"
        webVersionText.paintFlags = webVersionText.paintFlags or android.graphics.Paint.UNDERLINE_TEXT_FLAG
        webVersionText.isClickable = true
        webVersionText.setOnClickListener {
            startActivity(
                android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://travin-club.github.io/")
                )
            )
        }
    }

    companion object {
        fun intent(context: Context): Intent = Intent(context, AboutActivity::class.java)
    }
}
