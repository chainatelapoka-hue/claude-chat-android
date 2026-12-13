package com.example.claudechat

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Lets the user change each colour of the chosen theme, with hex codes. Saved per theme. */
class ThemeEditActivity : BaseActivity() {

    private val fields = LinkedHashMap<String, EditText>()
    private val swatches = HashMap<String, View>()
    private var idx = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        idx = Prefs.theme(this)
        val cur = Themes.resolve(this, idx)
        val white = 0xFFFFFFFF.toInt()

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(0xFF111111.toInt())
            addView(col)
        }
        setContentView(scroll)

        col.addView(TextView(this).apply {
            text = getString(R.string.theme_edit_title) + " • " + getString(cur.nameRes)
            setTextColor(white)
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
        })
        col.addView(TextView(this).apply {
            text = getString(R.string.theme_edit_hint)
            setTextColor(0xFFBBBBBB.toInt())
            textSize = 13f
            setPadding(0, dp(6), 0, dp(8))
        })

        val parts = listOf(
            "bg" to R.string.part_bg,
            "card" to R.string.part_card,
            "accent" to R.string.part_accent,
            "text" to R.string.part_text,
            "userText" to R.string.part_user_text,
            "aiText" to R.string.part_ai_text
        )
        for ((key, labelRes) in parts) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(8), 0, dp(8))
            }
            val label = TextView(this).apply {
                text = getString(labelRes)
                setTextColor(white)
                textSize = 14f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val sw = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(30)).apply { marginEnd = dp(8) }
            }
            val start = colorOf(cur, key)
            sw.background = swatch(start)
            val hex = EditText(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(120), ViewGroup.LayoutParams.WRAP_CONTENT)
                setSingleLine(true)
                setTextColor(white)
                setHintTextColor(0x88FFFFFF.toInt())
                setBackgroundColor(0xFF1E1E1E.toInt())
                setPadding(dp(10), dp(10), dp(10), dp(10))
                typeface = Typeface.MONOSPACE
                hint = "#RRGGBB"
                setText(hexOf(start))
            }
            hex.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    parseHex(s.toString())?.let { sw.background = swatch(it) }
                }
            })
            row.addView(label)
            row.addView(sw)
            row.addView(hex)
            col.addView(row)
            fields[key] = hex
            swatches[key] = sw
        }

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(16), 0, 0)
        }
        buttons.addView(Button(this).apply {
            text = getString(R.string.btn_save_colors)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }
            setBackgroundColor(cur.accent)
            setTextColor(Color.WHITE)
            setOnClickListener { save() }
        })
        buttons.addView(Button(this).apply {
            text = getString(R.string.btn_reset_colors)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                Themes.clearOverrides(this@ThemeEditActivity, idx)
                toast(getString(R.string.colors_reset))
                finish()
            }
        })
        col.addView(buttons)
    }

    private fun save() {
        val map = LinkedHashMap<String, Int>()
        for ((key, field) in fields) {
            val c = parseHex(field.text.toString())
            if (c == null) {
                toast(getString(R.string.hex_invalid))
                return
            }
            map[key] = c
        }
        Themes.saveOverrides(this, idx, map)
        toast(getString(R.string.colors_saved))
        finish()
    }

    private fun parseHex(s: String): Int? {
        val h = s.trim().removePrefix("#")
        if (!Regex("[0-9a-fA-F]{6}").matches(h)) return null
        return Color.parseColor("#$h")
    }

    private fun hexOf(c: Int): String = String.format("#%06X", 0xFFFFFF and c)

    private fun colorOf(t: AppTheme, key: String): Int = when (key) {
        "bg" -> t.bg
        "card" -> t.card
        "accent" -> t.accent
        "text" -> t.text
        "userText" -> t.userText
        else -> t.aiText
    }

    private fun swatch(color: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(6).toFloat()
        setStroke(dp(1), 0xFF666666.toInt())
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
