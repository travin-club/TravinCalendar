package ru.clubtravin.calendar.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import ru.clubtravin.calendar.R

/** Экран «О приложении» (доступен из Настроек). */
class AboutActivity : ThemedActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        // Фон по сезону текущего месяца (как на главном экране).
        // В светлой и тёмной темах картинки не показываются — только ровный фон.
        val pageBg = findViewById<ImageView>(R.id.pageBg)
        if (ThemeManager.hasImages(this)) {
            val m = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)
            val bgRes = when (m) {
                11, 0, 1 -> R.drawable.page_bg_winter
                2, 3, 4 -> R.drawable.page_bg_spring
                5, 6, 7 -> R.drawable.page_bg_summer
                else -> R.drawable.page_bg_autumn
            }
            pageBg.setImageResource(bgRes)
        } else {
            pageBg.visibility = android.view.View.GONE
        }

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

        setupThemeSelector()
    }

    /** Три кнопки выбора оформления: цветная, светлая, тёмная. */
    private fun setupThemeSelector() {
        val chips = mapOf(
            AppTheme.COLORFUL to findViewById<TextView>(R.id.themeColorful),
            AppTheme.LIGHT to findViewById<TextView>(R.id.themeLight),
            AppTheme.DARK to findViewById<TextView>(R.id.themeDark)
        )
        chips.forEach { (theme, chip) ->
            chip.setOnClickListener { selectTheme(theme) }
        }
        updateThemeChips(chips)
    }

    private fun selectTheme(theme: AppTheme) {
        if (ThemeManager.current(this) == theme) return
        ThemeManager.set(this, theme)
        recreate()
    }

    private fun updateThemeChips(chips: Map<AppTheme, TextView>) {
        val current = ThemeManager.current(this)
        val palette = ThemeManager.palette(this, current)
        val radius = 12f * resources.displayMetrics.density
        chips.forEach { (theme, chip) ->
            val selected = theme == current
            chip.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                if (selected) {
                    setColor(palette.accent)
                } else {
                    setColor(palette.buttonBg)
                    setStroke((1f * resources.displayMetrics.density).toInt(), palette.muted)
                }
            }
            chip.setTextColor(if (selected) Color.WHITE else palette.buttonText)
        }
    }

    companion object {
        fun intent(context: Context): Intent = Intent(context, AboutActivity::class.java)
    }
}
