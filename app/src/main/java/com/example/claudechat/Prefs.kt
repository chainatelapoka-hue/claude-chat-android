package com.example.claudechat

import android.content.Context

/** All user settings live here. One place, one file. */
object Prefs {
    private const val FILE = "settings"

    const val KEY_API = "api_key"
    const val KEY_MODEL = "model"
    const val KEY_MAX_TOKENS = "max_tokens"
    const val KEY_FONT_SP = "font_sp"
    const val KEY_PANEL_ALPHA = "panel_alpha"   // 0..255, lower = more transparent
    const val KEY_SAVE_HISTORY = "save_history"
    const val KEY_HISTORY = "history_json"

    val MODELS = listOf("gemini-2.0-flash", "gemini-2.0-flash-lite", "gemini-1.5-flash")

    fun get(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun model(c: Context): String = get(c).getString(KEY_MODEL, MODELS[0]) ?: MODELS[0]
    fun maxTokens(c: Context): Int = get(c).getInt(KEY_MAX_TOKENS, 1024)
    fun fontSp(c: Context): Float = get(c).getFloat(KEY_FONT_SP, 16f)
    fun panelAlpha(c: Context): Int = get(c).getInt(KEY_PANEL_ALPHA, 0x66)
    fun saveHistory(c: Context): Boolean = get(c).getBoolean(KEY_SAVE_HISTORY, false)
}
