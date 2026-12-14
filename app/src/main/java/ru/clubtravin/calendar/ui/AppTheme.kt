package ru.clubtravin.calendar.ui

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import ru.clubtravin.calendar.R

/** Три темы оформления приложения. */
enum class AppTheme(val key: String) {
    COLORFUL("colorful"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): AppTheme = entries.firstOrNull { it.key == key } ?: COLORFUL
    }
}

/** Набор цветов текущей темы для программно создаваемых элементов (сетка календаря, карточки). */
data class AppPalette(
    val title: Int,
    val text: Int,
    val muted: Int,
    val accent: Int,
    val primary: Int,
    val dayPast: Int,
    val card: Int,
    val cardPast: Int,
    val panel: Int,
    val buttonBg: Int,
    val buttonText: Int,
    val withImages: Boolean
)

/** Хранение выбранной темы и её применение. */
object ThemeManager {
    private const val PREFS = "app_settings"
    private const val KEY_THEME = "theme"

    fun current(context: Context): AppTheme {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return AppTheme.fromKey(prefs.getString(KEY_THEME, null))
    }

    fun set(context: Context, theme: AppTheme) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, theme.key)
            .apply()
    }

    fun themeRes(theme: AppTheme): Int = when (theme) {
        AppTheme.COLORFUL -> R.style.AppTheme
        AppTheme.LIGHT -> R.style.AppTheme_Light
        AppTheme.DARK -> R.style.AppTheme_Dark
    }

    /** true, если тема рисует сезонные фотографии и картинки карточек. */
    fun hasImages(context: Context): Boolean = current(context) == AppTheme.COLORFUL

    fun palette(context: Context, theme: AppTheme = current(context)): AppPalette = when (theme) {
        AppTheme.COLORFUL -> AppPalette(
            title = ContextCompat.getColor(context, R.color.primary_dark),
            text = ContextCompat.getColor(context, R.color.text_primary),
            muted = ContextCompat.getColor(context, R.color.text_secondary),
            accent = ContextCompat.getColor(context, R.color.accent),
            primary = ContextCompat.getColor(context, R.color.primary),
            dayPast = ContextCompat.getColor(context, R.color.day_past),
            card = ContextCompat.getColor(context, R.color.card),
            cardPast = ContextCompat.getColor(context, R.color.card_past),
            panel = Color.parseColor("#ECEFF1"),
            buttonBg = Color.parseColor("#ECEFF1"),
            buttonText = Color.parseColor("#37474F"),
            withImages = true
        )
        AppTheme.LIGHT -> AppPalette(
            title = Color.parseColor("#004A3F"),
            text = Color.parseColor("#212121"),
            muted = Color.parseColor("#616161"),
            accent = Color.parseColor("#FF6D00"),
            primary = Color.parseColor("#00695C"),
            dayPast = Color.parseColor("#A0A0A0"),
            card = Color.parseColor("#FFFFFF"),
            cardPast = Color.parseColor("#E8EBEC"),
            panel = Color.parseColor("#FFFFFF"),
            buttonBg = Color.parseColor("#ECEFF1"),
            buttonText = Color.parseColor("#37474F"),
            withImages = false
        )
        AppTheme.DARK -> AppPalette(
            title = Color.parseColor("#7FD8CB"),
            text = Color.parseColor("#E6E6E6"),
            muted = Color.parseColor("#A8B0B0"),
            accent = Color.parseColor("#FFB74D"),
            primary = Color.parseColor("#4DB6AC"),
            dayPast = Color.parseColor("#7A8484"),
            card = Color.parseColor("#1E1E1E"),
            cardPast = Color.parseColor("#262626"),
            panel = Color.parseColor("#1E1E1E"),
            buttonBg = Color.parseColor("#2F2F2F"),
            buttonText = Color.parseColor("#DADADA"),
            withImages = false
        )
    }
}

/**
 * Базовый экран, который применяет выбранную тему до раздувания разметки
 * и пересоздаёт себя, если тему поменяли на другом экране.
 */
open class ThemedActivity : AppCompatActivity() {
    private var appliedTheme: AppTheme = AppTheme.COLORFUL

    override fun onCreate(savedInstanceState: Bundle?) {
        appliedTheme = ThemeManager.current(this)
        setTheme(ThemeManager.themeRes(appliedTheme))
        super.onCreate(savedInstanceState)
    }

    override fun onResume() {
        super.onResume()
        if (ThemeManager.current(this) != appliedTheme) {
            recreate()
        }
    }
}
