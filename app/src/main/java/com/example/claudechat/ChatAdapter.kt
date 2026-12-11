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

/** RecyclerView keeps only visible bubbles on screen: long chats stay smooth. */
class ChatAdapter(private val ctx: Context) : RecyclerView.Adapter<ChatAdapter.VH>() {

    data class Msg(val role: String, val text: String) // role: "user", "ai", "sys"

    class VH(val row: LinearLayout, val bubble: TextView) : RecyclerView.ViewHolder(row)

    private val items = ArrayList<Msg>()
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
        h.bubble.text = m.text
        h.bubble.textSize = fontSp
        h.bubble.setTextColor(theme.text)
        h.bubble.maxWidth = (ctx.resources.displayMetrics.widthPixels * 0.82f).toInt()
        val color = when (m.role) {
            "user" -> theme.user
            "sys" -> 0xCCB03A2E.toInt()
            else -> theme.ai
        }
        h.bubble.background = GradientDrawable().apply {
            cornerRadius = ctx.resources.displayMetrics.density * 16
            setColor(color)
        }
        h.bubble.setOnLongClickListener {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("chat", m.text))
            Toast.makeText(ctx, "কপি হয়েছে", Toast.LENGTH_SHORT).show()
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
