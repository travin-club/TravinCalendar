package ru.clubtravin.calendar.ui

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import ru.clubtravin.calendar.R
import ru.clubtravin.calendar.model.Event
import ru.clubtravin.calendar.util.DateFormatter

/**
 * Адаптер списка событий:
 * - краткое описание события (вместо колонки «Место»);
 * - полное описание раскрывается при нажатии на карточку;
 * - кнопка-колокольчик (`reminderBellButton`) ставит напоминание.
 */
class EventAdapter(
    private val context: Context,
    private var events: List<Event>
) : RecyclerView.Adapter<EventAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val eventBg: ImageView = itemView.findViewById(R.id.eventBg)
        val eventBgOverlay: View = itemView.findViewById(R.id.eventBgOverlay)
        val cardBody: LinearLayout = itemView.findViewById(R.id.eventCardBody)

        val typeBadge: TextView = itemView.findViewById(R.id.typeBadge)
        val doneBadge: TextView = itemView.findViewById(R.id.doneBadge)
        val eventTitle: TextView = itemView.findViewById(R.id.eventTitle)
        val eventDate: TextView = itemView.findViewById(R.id.eventDate)
        val eventTime: TextView = itemView.findViewById(R.id.eventTime)
        val eventShortDesc: TextView = itemView.findViewById(R.id.eventShortDesc)
        val eventDescription: TextView = itemView.findViewById(R.id.eventDescription)
        val reminderBellButton: TextView = itemView.findViewById(R.id.reminderBellButton)
        val expandButton: com.google.android.material.button.MaterialButton = itemView.findViewById(R.id.expandButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_event, parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val event = events[position]
        val palette = ThemeManager.palette(context)
        val withImages = ThemeManager.hasImages(context)
        holder.eventBg.visibility = if (withImages) View.VISIBLE else View.GONE
        holder.eventBgOverlay.visibility = if (withImages) View.VISIBLE else View.GONE
        holder.eventBg.scaleType = ImageView.ScaleType.MATRIX
        holder.eventBg.setImageResource(cardImageRes(event.type))
        if (holder.eventBg.getTag(R.id.eventBg) != true) {
            holder.eventBg.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ -> applyRightCrop(v as ImageView) }
            holder.eventBg.setTag(R.id.eventBg, true)
        }
        holder.eventBg.post { applyRightCrop(holder.eventBg) }
        holder.eventBg.colorFilter = if (event.isPast) {
            ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
        } else {
            ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.82f) })
        }
        holder.eventBg.alpha = if (event.isPast) 0.55f else 0.92f
        holder.typeBadge.text = event.type.label
        holder.cardBody.background = null
        // Текст бейджа — белый
        holder.typeBadge.setTextColor(android.graphics.Color.WHITE)
        // Значок типа — скруглённая заливка цвета (как было в старом дизайне)
        holder.typeBadge.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f
            setColor(ContextCompat.getColor(context, event.type.colorRes))
        }
        // Зелёная плашка «ЗАВЕРШЕНО» (стиль как у типа, зелёная заливка) — для прошедших событий
        val isPast = event.isPast
        holder.doneBadge.text = context.getString(R.string.done)
        holder.doneBadge.visibility = if (isPast) View.VISIBLE else View.GONE
        // Карточка прошедшего по времени события — серый фон
        setCardBackground(holder, isPast, palette)
        holder.doneBadge.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f
            setColor(ContextCompat.getColor(context, R.color.done))
        }
        // У прошедших событий колокольчик убирается — вместо него плашка «ЗАВЕРШЕНО»
        holder.reminderBellButton.visibility = if (isPast) View.GONE else View.VISIBLE
        holder.eventTitle.text = event.title
        holder.eventDate.text = DateFormatter.dateShort(event.startMillis)
        holder.eventTime.text = context.getString(R.string.time_start).trim() + " " + DateFormatter.timeShort(event.startMillis)
        // Краткое описание: столбец «Кратко», если нет — первая строка «Описания» или «Место»
        holder.eventShortDesc.text = event.shortDesc ?: shortDesc(event)
        holder.eventShortDesc.visibility = View.VISIBLE
        // Полное описание — по умолчанию свёрнуто, раскрывается при нажатии на карточку
        val fullText = event.description.orEmpty().trim()
        holder.eventDescription.text = fullText
        holder.eventDescription.movementMethod = android.text.method.LinkMovementMethod.getInstance()
        holder.eventDescription.visibility = View.GONE
        if (fullText.isNotEmpty()) {
            holder.expandButton.visibility = View.VISIBLE
            holder.expandButton.text = context.getString(R.string.details_show)
            val toggle: (View) -> Unit = {
                val expanded = holder.eventDescription.visibility == View.VISIBLE
                holder.eventDescription.visibility = if (expanded) View.GONE else View.VISIBLE
                holder.expandButton.text = context.getString(
                    if (expanded) R.string.details_show else R.string.details_hide
                )
                holder.eventBg.post { applyRightCrop(holder.eventBg) }
            }
            holder.expandButton.setOnClickListener(toggle)
            holder.itemView.setOnClickListener { v ->
                if (v.id != R.id.expandButton) toggle(v)
            }
        } else {
            holder.expandButton.visibility = View.GONE
            holder.expandButton.setOnClickListener(null)
            holder.itemView.setOnClickListener(null)
        }
        // Кнопка-колокольчик — ставит напоминание
        holder.reminderBellButton.setOnClickListener { ReminderPicker.showWithPermission(context as Activity, event) }
    }

    /** Масштаб centerCrop с выравниванием по правому краю (как background-position: right center в web). */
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

    /** Краткое описание: первая строка полного описания или место, если оно есть. */
    private fun shortDesc(event: Event): String =
        event.description?.lineSequence()?.firstOrNull()?.trim() ?: event.location.orEmpty()

    /**
     * Фон карточки: прошедшие по времени события — серый, остальные — обычный белый.
     */
    private fun setCardBackground(holder: ViewHolder, isPast: Boolean, palette: AppPalette) {
        (holder.itemView as MaterialCardView).setCardBackgroundColor(
            ColorStateList.valueOf(if (isPast) palette.cardPast else palette.card)
        )
    }

    override fun getItemCount(): Int = events.size

    fun update(newEvents: List<Event>) {
        events = newEvents
        notifyDataSetChanged()
    }
}
