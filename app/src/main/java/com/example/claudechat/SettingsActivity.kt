package com.example.claudechat

import android.app.Activity
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class SettingsActivity : Activity() {

    private lateinit var keyInput: EditText
    private lateinit var showKey: CheckBox
    private lateinit var tokensInput: EditText
    private lateinit var allowanceInput: EditText
    private lateinit var fontSeek: SeekBar
    private lateinit var fontLabel: TextView
    private lateinit var alphaSeek: SeekBar
    private lateinit var alphaLabel: TextView
    private lateinit var saveHistory: CheckBox

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        keyInput = findViewById(R.id.keyInput)
        showKey = findViewById(R.id.showKey)
        tokensInput = findViewById(R.id.tokensInput)
        allowanceInput = findViewById(R.id.allowanceInput)
        fontSeek = findViewById(R.id.fontSeek)
        fontLabel = findViewById(R.id.fontLabel)
        alphaSeek = findViewById(R.id.alphaSeek)
        alphaLabel = findViewById(R.id.alphaLabel)
        saveHistory = findViewById(R.id.saveHistory)

        load()

        showKey.setOnCheckedChangeListener { _, on ->
            keyInput.transformationMethod =
                if (on) HideReturnsTransformationMethod.getInstance() else PasswordTransformationMethod.getInstance()
            keyInput.setSelection(keyInput.text.length)
        }
        fontSeek.max = 12
        fontSeek.setOnSeekBarChangeListener(simpleSeek { p -> fontLabel.text = "ফন্ট: ${12 + p} sp" })
        alphaSeek.max = 255
        alphaSeek.setOnSeekBarChangeListener(simpleSeek { p -> alphaLabel.text = "প্যানেলের স্বচ্ছতা: ${p * 100 / 255}% কালো" })

        findViewById<Button>(R.id.saveButton).setOnClickListener { save() }
        findViewById<Button>(R.id.clearKeyButton).setOnClickListener {
            Prefs.get(this).edit().remove(Prefs.KEY_API).apply()
            keyInput.setText("")
            toast("API key মুছে গেছে")
        }
        findViewById<Button>(R.id.clearHistoryButton).setOnClickListener {
            Prefs.get(this).edit().remove(Prefs.KEY_HISTORY).apply()
            toast("সংরক্ষিত কথোপকথন মুছে গেছে")
        }
        findViewById<Button>(R.id.resetButton).setOnClickListener {
            Prefs.get(this).edit().clear().apply()
            load()
            toast("সব সেটিংস ডিফল্টে ফিরেছে (স্কিলও মুছেছে)")
        }
    }

    private fun load() {
        val p = Prefs.get(this)
        keyInput.setText(p.getString(Prefs.KEY_API, ""))
        tokensInput.setText(Prefs.maxTokens(this).toString())
        allowanceInput.setText(Prefs.allowance(this).toString())
        fontSeek.progress = (Prefs.fontSp(this) - 12).toInt().coerceIn(0, 12)
        fontLabel.text = "ফন্ট: ${Prefs.fontSp(this).toInt()} sp"
        alphaSeek.progress = Prefs.panelAlpha(this)
        alphaLabel.text = "প্যানেলের স্বচ্ছতা: ${Prefs.panelAlpha(this) * 100 / 255}% কালো"
        saveHistory.isChecked = Prefs.saveHistory(this)
    }

    private fun save() {
        val tokens = tokensInput.text.toString().toIntOrNull()
        if (tokens == null || tokens !in 64..4096) {
            toast("সর্বোচ্চ উত্তর দৈর্ঘ্য 64 থেকে 4096 এর মধ্যে হতে হবে")
            return
        }
        val allowance = allowanceInput.text.toString().toIntOrNull()
        if (allowance == null || allowance < 1000) {
            toast("দৈনিক বরাদ্দ কমপক্ষে 1000 হতে হবে")
            return
        }
        Prefs.get(this).edit()
            .putString(Prefs.KEY_API, keyInput.text.toString().trim())
            .putInt(Prefs.KEY_MAX_TOKENS, tokens)
            .putInt(Prefs.KEY_DAILY_ALLOWANCE, allowance)
            .putFloat(Prefs.KEY_FONT_SP, 12f + fontSeek.progress)
            .putInt(Prefs.KEY_PANEL_ALPHA, alphaSeek.progress)
            .putBoolean(Prefs.KEY_SAVE_HISTORY, saveHistory.isChecked)
            .apply()
        toast("সেভ হয়েছে")
        finish()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun simpleSeek(onChange: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(s: SeekBar?, progress: Int, fromUser: Boolean) = onChange(progress)
        override fun onStartTrackingTouch(s: SeekBar?) {}
        override fun onStopTrackingTouch(s: SeekBar?) {}
    }
}
