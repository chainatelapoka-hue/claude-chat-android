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

    val all = listOf(
        // Default: black background, red accent, white text
        AppTheme(R.string.theme_red, 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFFFF0000.toInt(), WHITE, WHITE, WHITE),
        AppTheme(R.string.theme_blue, 0xFF0B1020.toInt(), 0xFF111A33.toInt(), 0xFF3B82F6.toInt(), WHITE, WHITE, WHITE),
        AppTheme(R.string.theme_light, 0xFFF5F5F5.toInt(), 0xFFFFFFFF.toInt(), 0xFFD32F2F.toInt(), 0xFF111111.toInt(), 0xFF111111.toInt(), 0xFF111111.toInt())
    )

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
