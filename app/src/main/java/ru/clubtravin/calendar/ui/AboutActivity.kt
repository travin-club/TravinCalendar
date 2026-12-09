package ru.clubtravin.calendar.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.util.Linkify
import android.view.MenuItem
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import ru.clubtravin.calendar.R

/** Экран «О приложении» (доступен из Настроек). */
class AboutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)
        setSupportActionBar(findViewById(R.id.toolbar))
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = getString(R.string.about_app)
        }

        findViewById<android.view.View>(R.id.checkUpdatesButton).setOnClickListener {
            ru.clubtravin.calendar.api.UpdateChecker.checkManual(this) { info ->
                ru.clubtravin.calendar.api.UpdateChecker.showUpdateDialog(this, info)
            }
        }

        val webVersionText = findViewById<TextView>(R.id.webVersionText)
        val text = "Web-версия для iPhone и других устройств\nhttps://travin-club.github.io/"
        val spannable = SpannableStringBuilder(text)
        val urlSpan = Linkify.addLinks(spannable, Linkify.WEB_URLS)
        spannable.setSpan(urlSpan, text.length - "https://travin-club.github.io/".length, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        webVersionText.text = spannable
        webVersionText.movementMethod = LinkMovementMethod.getInstance()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean =
        if (item.itemId == android.R.id.home) {
            finish()
            true
        } else {
            super.onOptionsItemSelected(item)
        }

    companion object {
        fun intent(context: Context): Intent = Intent(context, AboutActivity::class.java)
    }
}
