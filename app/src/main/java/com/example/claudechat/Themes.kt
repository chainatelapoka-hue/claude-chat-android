package com.example.claudechat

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
}
