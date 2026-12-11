package com.example.claudechat

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Skill(val name: String, val text: String)

/** All user settings live here. */
object Prefs {
    private const val FILE = "settings"

    const val KEY_API = "api_key"
    const val KEY_MODEL = "model"
    const val KEY_MAX_TOKENS = "max_tokens"
    const val KEY_FONT_SP = "font_sp"
    const val KEY_PANEL_ALPHA = "panel_alpha"
    const val KEY_SAVE_HISTORY = "save_history"
    const val KEY_HISTORY = "history_json"
    const val KEY_THEME = "theme"
    const val KEY_DAILY_ALLOWANCE = "daily_allowance"
    const val KEY_USAGE_DAY = "usage_day"
    const val KEY_USAGE_TOKENS = "usage_tokens"
    const val KEY_SKILLS = "skills_json"
    const val KEY_ACTIVE_SKILL = "active_skill"

    val MODELS = listOf("gemini-2.0-flash", "gemini-2.0-flash-lite", "gemini-1.5-flash")

    /** Only the latest turns are sent: faster responses and fewer tokens. */
    const val HISTORY_TURNS = 20

    fun get(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    fun model(c: Context): String = get(c).getString(KEY_MODEL, MODELS[0]) ?: MODELS[0]
    fun maxTokens(c: Context): Int = get(c).getInt(KEY_MAX_TOKENS, 1024)
    fun fontSp(c: Context): Float = get(c).getFloat(KEY_FONT_SP, 16f)
    fun panelAlpha(c: Context): Int = get(c).getInt(KEY_PANEL_ALPHA, 0x66)
    fun saveHistory(c: Context): Boolean = get(c).getBoolean(KEY_SAVE_HISTORY, false)
    fun theme(c: Context): Int = get(c).getInt(KEY_THEME, 0).coerceIn(0, Themes.all.lastIndex)
    fun allowance(c: Context): Int = get(c).getInt(KEY_DAILY_ALLOWANCE, 1_000_000)
    fun activeSkill(c: Context): Int = get(c).getInt(KEY_ACTIVE_SKILL, -1)

    fun setActiveSkill(c: Context, index: Int) {
        get(c).edit().putInt(KEY_ACTIVE_SKILL, index).apply()
    }

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun usedToday(c: Context): Int =
        if (get(c).getString(KEY_USAGE_DAY, "") == today()) get(c).getInt(KEY_USAGE_TOKENS, 0) else 0

    fun addUsage(c: Context, tokens: Int) {
        val total = usedToday(c) + tokens
        get(c).edit().putString(KEY_USAGE_DAY, today()).putInt(KEY_USAGE_TOKENS, total).apply()
    }

    fun skills(c: Context): MutableList<Skill> {
        val arr = try {
            JSONArray(get(c).getString(KEY_SKILLS, "[]") ?: "[]")
        } catch (_: Exception) {
            JSONArray()
        }
        return MutableList(arr.length()) { i ->
            arr.getJSONObject(i).let { Skill(it.optString("name"), it.optString("text")) }
        }
    }

    fun saveSkills(c: Context, list: List<Skill>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("name", it.name).put("text", it.text)) }
        get(c).edit().putString(KEY_SKILLS, arr.toString()).apply()
    }
}
