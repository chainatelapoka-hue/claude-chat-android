package com.example.claudechat

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

/** One place to design the look: colours, fonts, corner radius and message style. Save applies everywhere. */
class DesignActivity : BaseActivity() {

    private var tab = 0
    private var radius = 12
    private var bodyMode = 0
    private var titleMode = 0
    private var fontSp = 16
    private var msgBorder = false
    private lateinit var content: FrameLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        radius = Prefs.radius(this)
        bodyMode = Prefs.bodyFontMode(this)
        titleMode = Prefs.titleFontMode(this)
        fontSp = Prefs.fontSp(this).toInt()
        msgBorder = Prefs.msgBorder(this)
        val t = Themes.current(this)

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(16), dp(16), dp(16), dp(16))
        col.setBackgroundColor(t.bg)

        val title = TextView(this)
        title.text = getString(R.string.design_title)
        title.textSize = 22f
        title.setTextColor(t.text)
        title.typeface = Fonts.titleFor(this, titleMode)
        col.addView(title)

        val hint = TextView(this)
        hint.text = getString(R.string.design_hint)
        hint.textSize = 13f
        hint.setTextColor(t.text)
        hint.alpha = 0.7f
        col.addView(hint)

        val tabs = LinearLayout(this)
        tabs.orientation = LinearLayout.HORIZONTAL
        tabs.setPadding(0, dp(12), 0, dp(8))
        val labels = listOf(R.string.design_tab_colours, R.string.design_tab_fonts, R.string.design_tab_corners, R.string.design_tab_chat)
        labels.forEachIndexed { i, res ->
            val b = Button(this)
            b.text = getString(res)
            b.textSize = 12f
            b.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            b.setOnClickListener { tab = i; render() }
            tabs.addView(b)
        }
        col.addView(tabs)

        content = FrameLayout(this)
        col.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val bottom = LinearLayout(this)
        bottom.orientation = LinearLayout.HORIZONTAL
        bottom.setPadding(0, dp(8), 0, 0)
        val cancel = Button(this)
        cancel.text = getString(R.string.design_cancel)
        cancel.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }
        cancel.setOnClickListener { finish() }
        bottom.addView(cancel)
        val save = Button(this)
        save.text = getString(R.string.design_save)
        save.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        save.setBackgroundColor(t.accent)
        save.setTextColor(if (Themes.isLight(t.accent)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt())
        save.setOnClickListener { saveAndClose() }
        bottom.addView(save)
        col.addView(bottom)

        setContentView(col)
        render()
    }

    private fun render() {
        content.removeAllViews()
        content.addView(
            when (tab) {
                0 -> coloursTab()
                1 -> fontsTab()
                2 -> cornersTab()
                else -> chatTab()
            }
        )
    }

    private fun coloursTab(): View {
        val t = Themes.current(this)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL

        val note = TextView(this)
        note.text = getString(R.string.design_colour_note)
        note.textSize = 13f
        note.setTextColor(t.text)
        box.addView(note)

        val open = Button(this)
        open.text = getString(R.string.design_open_colours)
        open.setOnClickListener { startActivity(Intent(this, ThemeEditActivity::class.java)) }
        box.addView(open)

        val parts = listOf(
            t.bg to R.string.part_bg, t.card to R.string.part_card, t.accent to R.string.part_accent,
            t.text to R.string.part_text, t.userText to R.string.part_user_text, t.aiText to R.string.part_ai_text
        )
        for ((color, labelRes) in parts) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(8), 0, dp(8))
            val sw = View(this)
            sw.layoutParams = LinearLayout.LayoutParams(dp(30), dp(24)).apply { marginEnd = dp(10) }
            sw.background = box(color, 6)
            row.addView(sw)
            val label = TextView(this)
            label.text = getString(labelRes)
            label.textSize = 14f
            label.setTextColor(t.text)
            label.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            row.addView(label)
            val hex = TextView(this)
            hex.text = String.format("#%06X", 0xFFFFFF and color)
            hex.typeface = android.graphics.Typeface.MONOSPACE
            hex.textSize = 13f
            hex.setTextColor(t.text)
            row.addView(hex)
            box.addView(row)
        }
        return box
    }

    private fun fontsTab(): View {
        val t = Themes.current(this)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL

        val sizeLabel = TextView(this)
        sizeLabel.text = getString(R.string.design_text_size, fontSp)
        sizeLabel.setTextColor(t.text)
        box.addView(sizeLabel)
        val seek = SeekBar(this)
        seek.max = 12
        seek.progress = (fontSp - 12).coerceIn(0, 12)
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                if (fromUser) { fontSp = 12 + p; sizeLabel.text = getString(R.string.design_text_size, fontSp) }
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        box.addView(seek)

        box.addView(sectionLabel(R.string.design_body_font, t))
        box.addView(choiceRow(listOf("Rajdhani", getString(R.string.design_font_system)), bodyMode) { bodyMode = it; render() })
        box.addView(sectionLabel(R.string.design_title_font, t))
        box.addView(choiceRow(listOf("Orbitron", getString(R.string.design_font_system)), titleMode) { titleMode = it; render() })

        val sample = TextView(this)
        sample.text = getString(R.string.design_sample_title)
        sample.textSize = 20f
        sample.setTextColor(t.text)
        sample.typeface = Fonts.titleFor(this, titleMode)
        box.addView(sample)
        val body = TextView(this)
        body.text = getString(R.string.design_sample_ai)
        body.textSize = fontSp.toFloat()
        body.setTextColor(t.text)
        body.typeface = Fonts.bodyFor(this, bodyMode)
        box.addView(body)
        return box
    }

    private fun cornersTab(): View {
        val t = Themes.current(this)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL

        val label = TextView(this)
        label.text = getString(R.string.design_corner, radius)
        label.setTextColor(t.text)
        box.addView(label)
        val seek = SeekBar(this)
        seek.max = 24
        seek.progress = radius
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                if (fromUser) { radius = p; label.text = getString(R.string.design_corner, radius) }
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        box.addView(seek)

        val preview = Button(this)
        preview.text = getString(R.string.design_sample_button)
        preview.setBackgroundColor(t.accent)
        preview.setTextColor(if (Themes.isLight(t.accent)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt())
        preview.setOnClickListener { }
        box.addView(preview)
        val card = View(this)
        card.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(90)).apply { topMargin = dp(12) }
        card.background = box(t.card, radius)
        box.addView(card)
        return box
    }

    private fun chatTab(): View {
        val t = Themes.current(this)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL

        val check = CheckBox(this)
        check.text = getString(R.string.design_msg_border)
        check.setTextColor(t.text)
        check.isChecked = msgBorder
        check.setOnCheckedChangeListener { _, on -> msgBorder = on; render() }
        box.addView(check)

        val user = sample(getString(R.string.design_sample_user), t.userText, t)
        user.gravity = Gravity.END
        val ai = sample(getString(R.string.design_sample_ai), t.aiText, t)
        ai.gravity = Gravity.START
        box.addView(user)
        box.addView(ai)
        return box
    }

    private fun sample(text: String, color: Int, t: AppTheme): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = fontSp.toFloat()
        tv.setTextColor(color)
        tv.typeface = Fonts.bodyFor(this, bodyMode)
        tv.setPadding(0, dp(10), 0, dp(10))
        if (msgBorder) {
            tv.setPadding(dp(10), dp(8), dp(10), dp(8))
            tv.background = box(0x00000000, radius, t.accent)
        }
        tv.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        return tv
    }

    private fun sectionLabel(res: Int, t: AppTheme): TextView {
        val tv = TextView(this)
        tv.text = getString(res)
        tv.setTextColor(t.text)
        tv.setPadding(0, dp(14), 0, dp(4))
        return tv
    }

    /** Two buttons side by side; the chosen one is filled with the accent colour. */
    private fun choiceRow(options: List<String>, selected: Int, onPick: (Int) -> Unit): LinearLayout {
        val t = Themes.current(this)
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        options.forEachIndexed { i, text ->
            val b = Button(this)
            b.text = text
            b.textSize = 13f
            b.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
            if (i == selected) {
                b.setBackgroundColor(t.accent)
                b.setTextColor(if (Themes.isLight(t.accent)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt())
            } else {
                b.setTextColor(t.text)
            }
            b.setOnClickListener { onPick(i) }
            row.addView(b)
        }
        return row
    }

    private fun box(fill: Int, radiusDp: Int, stroke: Int = 0x66888888): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radiusDp).toFloat()
            setStroke(dp(1), stroke)
        }

    private fun saveAndClose() {
        Prefs.saveDesign(this, radius, bodyMode, titleMode, fontSp, msgBorder)
        Toast.makeText(this, getString(R.string.design_saved), Toast.LENGTH_SHORT).show()
        finish()
    }
}
