package com.example.claudechat

import android.content.Context
import android.graphics.Color
import org.json.JSONObject

/**
 * bg: screen background, card: sidebar background, accent: send button and dots,
 * text: typed text, userText / aiText: message text (no bubbles).
 */
data class AppTheme(
    val nameRes: Int,
    val bg: Int,
    val card: Int,
    val accent: Int,
    val text: Int,
    val userText: Int,
    val aiText: Int
)

object Themes {
    private const val WHITE = 0xFFFFFFFF.toInt()

    /** Five Material 3 colour roles per theme. Index 0 is the default. */
    val all = listOf(
        AppTheme(R.string.theme_mat_purple, 0xFF141218.toInt(), 0xFF211F26.toInt(), 0xFFD0BCFF.toInt(), 0xFFE6E1E5.toInt(), 0xFFEADDFF.toInt(), 0xFFE6E1E5.toInt()),
        AppTheme(R.string.theme_mat_teal, 0xFF0E1513.toInt(), 0xFF1A2421.toInt(), 0xFF7FD6C2.toInt(), 0xFFDDE5E1.toInt(), 0xFFB8F0E1.toInt(), 0xFFDDE5E1.toInt()),
        AppTheme(R.string.theme_mat_ocean, 0xFFFDFBFF.toInt(), 0xFFE8EEF8.toInt(), 0xFF1F5FBF.toInt(), 0xFF1A1C20.toInt(), 0xFF00327A.toInt(), 0xFF1A1C20.toInt()),
        AppTheme(R.string.theme_mat_sunset, 0xFFFFFBF8.toInt(), 0xFFFBE9DD.toInt(), 0xFFB4441B.toInt(), 0xFF281811.toInt(), 0xFF5C2000.toInt(), 0xFF281811.toInt()),
        AppTheme(R.string.theme_mat_oled, 0xFF000000.toInt(), 0xFF0B0F0E.toInt(), 0xFF6FE3C1.toInt(), 0xFFE6EFEB.toInt(), 0xFFB9F5DF.toInt(), 0xFFE6EFEB.toInt())
    )

    /** True if a colour is light enough that dark text should sit on it. */
    fun isLight(c: Int): Boolean =
        0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c) > 160

    /** The theme that is in use, with that theme's own colour changes applied. */
    fun current(c: Context): AppTheme = resolve(c, Prefs.theme(c))

    /** Built-in colours of theme [idx], overridden by anything the user saved for it. */
    fun resolve(c: Context, idx: Int): AppTheme {
        val t = all[idx]
        val o = overrides(c, idx)
        return t.copy(
            bg = o["bg"] ?: t.bg,
            card = o["card"] ?: t.card,
            accent = o["accent"] ?: t.accent,
            text = o["text"] ?: t.text,
            userText = o["userText"] ?: t.userText,
            aiText = o["aiText"] ?: t.aiText
        )
    }

    /** Saved colour changes for one theme only. Stored as "#RRGGBB" text. */
    fun overrides(c: Context, idx: Int): Map<String, Int> {
        val raw = Prefs.get(c).getString("tc_$idx", null) ?: return emptyMap()
        return try {
            val o = JSONObject(raw)
            o.keys().asSequence().associateWith { Color.parseColor(o.getString(it)) }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveOverrides(c: Context, idx: Int, colors: Map<String, Int>) {
        val o = JSONObject()
        colors.forEach { (k, v) -> o.put(k, String.format("#%06X", 0xFFFFFF and v)) }
        Prefs.get(c).edit().putString("tc_$idx", o.toString()).apply()
    }

    fun clearOverrides(c: Context, idx: Int) {
        Prefs.get(c).edit().remove("tc_$idx").apply()
    }
}
