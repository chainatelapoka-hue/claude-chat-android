package com.example.claudechat

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.text.InputType
import android.text.method.PasswordTransformationMethod
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class SettingsActivity : Activity() {

    private val keyFields = LinkedHashMap<Provider, EditText>()
    private lateinit var showKey: CheckBox
    private lateinit var tokensInput: EditText
    private lateinit var allowanceInput: EditText
    private lateinit var fontSeek: SeekBar
    private lateinit var fontLabel: TextView
    private lateinit var alphaSeek: SeekBar
    private lateinit var alphaLabel: TextView
    private lateinit var saveHistory: CheckBox

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(Lang.wrap(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        showKey = findViewById(R.id.showKey)
        tokensInput = findViewById(R.id.tokensInput)
        allowanceInput = findViewById(R.id.allowanceInput)
        fontSeek = findViewById(R.id.fontSeek)
        fontLabel = findViewById(R.id.fontLabel)
        alphaSeek = findViewById(R.id.alphaSeek)
        alphaLabel = findViewById(R.id.alphaLabel)
        saveHistory = findViewById(R.id.saveHistory)

        buildKeyFields(findViewById(R.id.keyContainer))
        load()

        showKey.setOnCheckedChangeListener { _, on ->
            keyFields.values.forEach { f ->
                f.transformationMethod = if (on) null else PasswordTransformationMethod.getInstance()
            }
        }
        fontSeek.max = 12
        fontSeek.setOnSeekBarChangeListener(simpleSeek { p -> fontLabel.text = getString(R.string.settings_font, 12 + p) })
        alphaSeek.max = 255
        alphaSeek.setOnSeekBarChangeListener(simpleSeek { p ->
            alphaLabel.text = getString(R.string.settings_alpha, p * 100 / 255)
        })

        findViewById<Button>(R.id.saveButton).setOnClickListener { save() }
        findViewById<Button>(R.id.clearKeyButton).setOnClickListener {
            val edit = Prefs.get(this).edit()
            Providers.all.forEach { edit.remove(Prefs.keyPref(it)) }
            edit.apply()
            keyFields.values.forEach { it.setText("") }
            toast(getString(R.string.settings_keys_cleared))
        }
        findViewById<Button>(R.id.clearHistoryButton).setOnClickListener {
            Prefs.get(this).edit().remove(Prefs.KEY_HISTORY).apply()
            toast(getString(R.string.settings_history_cleared))
        }
        findViewById<Button>(R.id.resetButton).setOnClickListener {
            val lang = Prefs.lang(this)
            Prefs.get(this).edit().clear().putString(Prefs.KEY_LANG, lang).apply()
            load()
            toast(getString(R.string.settings_reset_done))
        }
    }

    /** One labelled key box per provider, so each free service keeps its own key. */
    private fun buildKeyFields(container: LinearLayout) {
        container.removeAllViews()
        Providers.all.forEach { p ->
            val label = TextView(this).apply {
                text = getString(R.string.settings_key_suffix, p.title)
                setTextColor(0xFFFFFFFF.toInt())
                textSize = 14f
                setPadding(0, dp(12), 0, 0)
            }
            val field = EditText(this).apply {
                inputType = InputType.TYPE_CLASS_TEXT
                transformationMethod = PasswordTransformationMethod.getInstance()
                setSingleLine(true)
                setTextColor(0xFFFFFFFF.toInt())
                setHintTextColor(0x88FFFFFF.toInt())
                setBackgroundColor(0xFF1E1E1E.toInt())
                setPadding(dp(10), dp(10), dp(10), dp(10))
                hint = p.title
            }
            container.addView(label)
            container.addView(field)
            keyFields[p] = field
        }
    }

    private fun load() {
        keyFields.forEach { (p, field) -> field.setText(Prefs.apiKey(this, p)) }
        tokensInput.setText(Prefs.maxTokens(this).toString())
        allowanceInput.setText(Prefs.allowance(this).toString())
        fontSeek.progress = (Prefs.fontSp(this) - 12).toInt().coerceIn(0, 12)
        fontLabel.text = getString(R.string.settings_font, Prefs.fontSp(this).toInt())
        alphaSeek.progress = Prefs.panelAlpha(this)
        alphaLabel.text = getString(R.string.settings_alpha, Prefs.panelAlpha(this) * 100 / 255)
        saveHistory.isChecked = Prefs.saveHistory(this)
    }

    private fun save() {
        val tokens = tokensInput.text.toString().toIntOrNull()
        if (tokens == null || tokens !in 64..4096) {
            toast(getString(R.string.settings_tokens_error))
            return
        }
        val allowance = allowanceInput.text.toString().toIntOrNull()
        if (allowance == null || allowance < 1000) {
            toast(getString(R.string.settings_allowance_error))
            return
        }
        val edit = Prefs.get(this).edit()
        keyFields.forEach { (p, field) ->
            val newKey = field.text.toString().trim()
            // A changed key means the old model list may not apply: fetch again on the main screen.
            if (newKey != Prefs.apiKey(this, p)) edit.remove("models_${p.id}")
            edit.putString(Prefs.keyPref(p), newKey)
        }
        edit.putInt(Prefs.KEY_MAX_TOKENS, tokens)
            .putInt(Prefs.KEY_DAILY_ALLOWANCE, allowance)
            .putFloat(Prefs.KEY_FONT_SP, 12f + fontSeek.progress)
            .putInt(Prefs.KEY_PANEL_ALPHA, alphaSeek.progress)
            .putBoolean(Prefs.KEY_SAVE_HISTORY, saveHistory.isChecked)
            .apply()
        toast(getString(R.string.settings_saved))
        finish()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun simpleSeek(onChange: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(s: SeekBar?, progress: Int, fromUser: Boolean) = onChange(progress)
        override fun onStartTrackingTouch(s: SeekBar?) {}
        override fun onStopTrackingTouch(s: SeekBar?) {}
    }
}
