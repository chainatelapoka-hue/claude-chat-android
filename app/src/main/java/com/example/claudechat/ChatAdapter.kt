package com.example.claudechat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView

/** One message on screen. role: "user", "ai" or "sys". */
data class Msg(val role: String, val text: String)

/** Plain text messages, no bubbles. RecyclerView keeps only visible rows on screen. */
class ChatAdapter(private val ctx: Context, private val items: MutableList<Msg>) : RecyclerView.Adapter<ChatAdapter.VH>() {

    class VH(val row: LinearLayout, val text: TextView) : RecyclerView.ViewHolder(row)

    var theme: AppTheme = Themes.all[0]
    var fontSp: Float = 16f

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val row = LayoutInflater.from(parent.context).inflate(R.layout.item_message, parent, false) as LinearLayout
        return VH(row, row.findViewById(R.id.bubble))
    }

    override fun onBindViewHolder(h: VH, position: Int) {
        val m = items[position]
        val isUser = m.role == "user"
        h.row.gravity = if (isUser) Gravity.END else Gravity.START
        h.text.text = m.text
        h.text.textSize = fontSp
        h.text.typeface = Fonts.body(ctx)
        if (Prefs.msgBorder(ctx)) {
            h.text.setPadding(ctx.dp(10), ctx.dp(8), ctx.dp(10), ctx.dp(8))
            h.text.background = GradientDrawable().apply {
                setColor(0x00000000)
                cornerRadius = ctx.dp(Prefs.radius(ctx)).toFloat()
                setStroke(ctx.dp(1), theme.accent)
            }
        } else {
            h.text.setPadding(0, 0, 0, 0)
            h.text.background = null
        }
        h.text.setTextColor(
            when (m.role) {
                "user" -> theme.userText
                "sys" -> 0xFFFF6B6B.toInt()
                else -> theme.aiText
            }
        )
        h.text.maxWidth = (ctx.resources.displayMetrics.widthPixels * 0.85f).toInt()
        h.text.setOnLongClickListener {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("chat", m.text))
            Toast.makeText(ctx, ctx.getString(R.string.copied), Toast.LENGTH_SHORT).show()
            true
        }
    }

    fun add(role: String, text: String) {
        items.add(Msg(role, text))
        notifyItemInserted(items.size - 1)
    }

    fun clear() {
        items.clear()
        notifyDataSetChanged()
    }
}
