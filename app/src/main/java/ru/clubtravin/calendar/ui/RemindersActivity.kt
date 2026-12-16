package ru.clubtravin.calendar.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Calendar
import ru.clubtravin.calendar.R
import ru.clubtravin.calendar.api.GoogleSheetsClient
import ru.clubtravin.calendar.api.RemindersStore
import ru.clubtravin.calendar.api.ReminderScheduler
import ru.clubtravin.calendar.model.Event
import ru.clubtravin.calendar.util.DateFormatter

/**
 * «Мои напоминания»: список событий, для которых поставлено напоминание.
 * Внутренние напоминания: локальное уведомление (push + звуковой сигнал) по расписанию AlarmManager.
 * Удаление напоминания — удаление из локального хранилища.
 */
class RemindersActivity : ThemedActivity() {

    private lateinit var remindersList: RecyclerView
    private lateinit var emptyText: TextView
    private val adapter = RemindersAdapter(this, emptyList(), { updateEmptyState() }, ::onEditReminderTime)

    private val remindersById = mutableMapOf<String, RemindersStore.Entry>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reminders)

        // Фон по сезону текущего месяца (как на главном экране)
        val pageBg = findViewById<ImageView>(R.id.pageBg)
        if (ThemeManager.hasImages(this)) {
            val m = Calendar.getInstance().get(Calendar.MONTH)
            val bgRes = when (m) {
                11, 0, 1 -> R.drawable.page_bg_winter
                2, 3, 4 -> R.drawable.page_bg_spring
                5, 6, 7 -> R.drawable.page_bg_summer
                else -> R.drawable.page_bg_autumn
            }
            pageBg.setImageResource(bgRes)
        } else {
            pageBg.visibility = View.GONE
        }

        findViewById<android.view.View>(R.id.backButton).setOnClickListener { finish() }

        remindersList = findViewById(R.id.remindersList)
        emptyText = findViewById(R.id.emptyText)
        remindersList.layoutManager = LinearLayoutManager(this)
        remindersList.adapter = adapter

        loadReminders()
    }

    override fun onResume() {
        super.onResume()
        loadReminders()
    }

    private fun updateEmptyState() {
        emptyText.visibility = if (adapter.itemCount == 0) View.VISIBLE else View.GONE
    }

    /** Загружает события, для которых есть напоминания, и связывает их с временем оповещения. */
    private fun loadReminders() {
        Thread {
            val events = try {
                GoogleSheetsClient.fetchEvents(this@RemindersActivity).sortedBy { it.startMillis }
            } catch (_: Exception) {
                emptyList()
            }
            runOnUiThread {
                val entries = RemindersStore.load(this@RemindersActivity)
                remindersById.clear()
                entries.forEach { remindersById[it.eventId] = it }
                adapter.setReminders(remindersById)
                adapter.items = events.filter { event -> entries.any { it.eventId == event.id } }
                adapter.notifyDataSetChanged()
                updateEmptyState()
            }
        }.start()
    }

    /** Открывает диалог выбора даты и времени оповещения (по умолчанию — текущее напоминание). */
    fun onEditReminderTime(event: Event) {
        val entry = remindersById[event.id]
        val baseMillis = entry?.remindAtMillis ?: event.startMillis
        val cal = Calendar.getInstance().apply { timeInMillis = baseMillis }
        DatePickerDialog(
            this,
            { _, year, month, day ->
                TimePickerDialog(
                    this,
                    { _, hourOfDay, minute ->
                        val target = Calendar.getInstance().apply {
                            set(year, month, day, hourOfDay, minute, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        val eventId = event.id
                        val remindAtMillis = target.timeInMillis
                        RemindersStore.save(this@RemindersActivity, eventId, remindAtMillis, soundEnabled = true)
                        ReminderScheduler.schedule(this@RemindersActivity, eventId, remindAtMillis, event.title)
                        remindersById[eventId] = RemindersStore.get(this@RemindersActivity, eventId)
                            ?: RemindersStore.Entry(eventId, remindAtMillis, soundEnabled = true)
                        adapter.notifyDataSetChanged()
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    true
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    companion object {
        fun intent(context: Context): android.content.Intent =
            android.content.Intent(context, RemindersActivity::class.java)
    }

    class RemindersAdapter(
        private val context: Context,
        var items: List<Event> = emptyList(),
        val onChanged: () -> Unit = {},
        val onEditTime: (Event) -> Unit = {}
    ) : RecyclerView.Adapter<RemindersAdapter.ViewHolder>() {

        private var remindersById: MutableMap<String, RemindersStore.Entry> = mutableMapOf()

        fun setReminders(reminders: MutableMap<String, RemindersStore.Entry>) {
            remindersById = reminders
        }

        /** Масштаб centerCrop с выравниванием по правому краю (как на главной странице). */
        private fun applyRightCrop(iv: ImageView) {
            val d = iv.drawable ?: return
            val vW = iv.width.toFloat()
            val vH = iv.height.toFloat()
            val dW = d.intrinsicWidth.toFloat()
            val dH = d.intrinsicHeight.toFloat()
            if (vW <= 0f || vH <= 0f || dW <= 0f || dH <= 0f) return
            val scale = maxOf(vW / dW, vH / dH)
            val dx = vW - dW * scale
            val dy = (vH - dH * scale) / 2f
            val m = android.graphics.Matrix()
            m.setScale(scale, scale)
            m.postTranslate(dx, dy)
            iv.imageMatrix = m
        }

        private fun cardImageRes(type: ru.clubtravin.calendar.model.EventType): Int = when (type) {
            ru.clubtravin.calendar.model.EventType.CLUB -> R.drawable.card_club
            ru.clubtravin.calendar.model.EventType.VODA -> R.drawable.card_water
            ru.clubtravin.calendar.model.EventType.HIKING -> R.drawable.card_hiking
            ru.clubtravin.calendar.model.EventType.SKI -> R.drawable.card_ski
            ru.clubtravin.calendar.model.EventType.ATTEST -> R.drawable.card_attest
            ru.clubtravin.calendar.model.EventType.LEKTSIYA -> R.drawable.card_lecture
            ru.clubtravin.calendar.model.EventType.TURSECTION -> R.drawable.card_tursection
            ru.clubtravin.calendar.model.EventType.MASTERCLASS -> R.drawable.card_masterclass
            ru.clubtravin.calendar.model.EventType.SEMINAR -> R.drawable.card_seminar
            ru.clubtravin.calendar.model.EventType.PROCH -> R.drawable.card_other
        }

        class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val reminderBg: ImageView = itemView.findViewById(R.id.reminderBg)
            val reminderBgOverlay: View = itemView.findViewById(R.id.reminderBgOverlay)
            val eventTitle: TextView = itemView.findViewById(R.id.eventTitle)
            val eventDate: TextView = itemView.findViewById(R.id.eventDate)
            val eventStartTime: TextView = itemView.findViewById(R.id.eventStartTime)
            val eventTime: TextView = itemView.findViewById(R.id.eventTime)
            val deleteReminder: TextView = itemView.findViewById(R.id.deleteReminder)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
            ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_reminder, parent, false))

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val event = items[position]
            val withImages = ThemeManager.hasImages(context)
            holder.reminderBg.visibility = if (withImages) View.VISIBLE else View.GONE
            holder.reminderBgOverlay.visibility = if (withImages) View.VISIBLE else View.GONE
            holder.reminderBg.scaleType = ImageView.ScaleType.MATRIX
            holder.reminderBg.setImageResource(cardImageRes(event.type))
            if (holder.reminderBg.getTag(R.id.reminderBg) != true) {
                holder.reminderBg.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ -> applyRightCrop(v as ImageView) }
                holder.reminderBg.setTag(R.id.reminderBg, true)
            }
            holder.reminderBg.post { applyRightCrop(holder.reminderBg) }
            holder.reminderBg.colorFilter = if (event.isPast) {
                ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            } else {
                ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.82f) })
            }
            holder.reminderBg.alpha = if (event.isPast) 0.55f else 0.92f
            holder.eventTitle.text = event.title
            val entry = remindersById[event.id]
            holder.eventDate.text = DateFormatter.dateShort(event.startMillis)
            holder.eventStartTime.text = context.getString(R.string.time_start).trim() + " " + DateFormatter.timeShort(event.startMillis)
            val remindAt = entry?.remindAtMillis ?: event.startMillis
            holder.eventTime.text = context.getString(R.string.remind_at, DateFormatter.dateShort(remindAt) + " в " + DateFormatter.timeShort(remindAt))
            holder.deleteReminder.setOnClickListener { onDelete(event) }
            holder.itemView.setOnClickListener { onEditTime(event) }
        }

        /** Удаление напоминания: отмена локального расписания и очистка хранилища. */
        private fun onDelete(event: Event) {
            ReminderScheduler.cancel(context, event.id)
            RemindersStore.remove(context, event.id)
            val position = items.indexOf(event)
            if (position >= 0) items = items.filterIndexed { i, _ -> i != position }
            remindersById.remove(event.id)
            notifyDataSetChanged()
            onChanged()
        }

        override fun getItemCount(): Int = items.size
    }
}
