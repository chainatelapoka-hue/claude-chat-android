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

    const val KEY_API = "api_key"          // Gemini key (kept under the old name)
    const val KEY_LANG = "lang"
    const val KEY_PROVIDER = "provider"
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

    const val KEY_RADIUS = "design_radius"
    const val KEY_BODY_FONT = "design_body_font"
    const val KEY_TITLE_FONT = "design_title_font"
    const val KEY_MSG_BORDER = "design_msg_border"

    /** Corner radius in dp for buttons, boxes and the sidebar. */
    fun radius(c: Context): Int = get(c).getInt(KEY_RADIUS, 12)
    /** 0 = Rajdhani (default), 1 = system font. */
    fun bodyFontMode(c: Context): Int = get(c).getInt(KEY_BODY_FONT, 0)
    /** 0 = Orbitron (default), 1 = system bold. */
    fun titleFontMode(c: Context): Int = get(c).getInt(KEY_TITLE_FONT, 0)
    fun msgBorder(c: Context): Boolean = get(c).getBoolean(KEY_MSG_BORDER, false)

    fun saveDesign(c: Context, radius: Int, body: Int, title: Int, sp: Int, border: Boolean) {
        get(c).edit()
            .putInt(KEY_RADIUS, radius)
            .putInt(KEY_BODY_FONT, body)
            .putInt(KEY_TITLE_FONT, title)
            .putFloat(KEY_FONT_SP, sp.toFloat())
            .putBoolean(KEY_MSG_BORDER, border)
            .apply()
    }

    /** Only the latest turns are sent: faster responses and fewer tokens. */
    const val HISTORY_TURNS = 20

    fun get(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun lang(c: Context): String = get(c).getString(KEY_LANG, "bn") ?: "bn"
    fun provider(c: Context): Provider = Providers.byId(get(c).getString(KEY_PROVIDER, "gemini"))
    fun setProvider(c: Context, id: String) {
        get(c).edit().putString(KEY_PROVIDER, id).apply()
    }

    /** Gemini keeps the old pref name; other providers get key_<id>. */
    fun keyPref(p: Provider): String = if (p.gemini) KEY_API else "key_${p.id}"
    fun apiKey(c: Context, p: Provider): String = get(c).getString(keyPref(p), "") ?: ""

    fun model(c: Context, p: Provider): String = get(c).getString("model_${p.id}", p.defaultModel) ?: p.defaultModel
    fun setModel(c: Context, p: Provider, id: String) {
        get(c).edit().putString("model_${p.id}", id).apply()
    }

    /** Model list fetched from the provider, cached per provider. */
    fun cachedModels(c: Context, p: Provider): List<ChatApi.ModelInfo> {
        val raw = get(c).getString("models_${p.id}", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                arr.getJSONObject(i).let { ChatApi.ModelInfo(it.optString("id"), it.optString("label")) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveModels(c: Context, p: Provider, list: List<ChatApi.ModelInfo>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("id", it.id).put("label", it.label)) }
        get(c).edit().putString("models_${p.id}", arr.toString()).apply()
    }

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
