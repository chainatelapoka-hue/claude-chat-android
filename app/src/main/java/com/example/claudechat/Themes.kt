package com.example.claudechat

import android.graphics.Color

/** bg: screen background (may be translucent), user/ai: bubble colours, dot: picker colour. */
data class AppTheme(val name: String, val bg: Int, val text: Int, val user: Int, val ai: Int, val dot: Int)

object Themes {
    val all = listOf(
        AppTheme("গ্লাস", 0x66000000, Color.WHITE, 0xCC2F6FEB.toInt(), 0x88000000.toInt(), 0xFF2F6FEB.toInt()),
        AppTheme("হালকা", 0xFFF5F5F5.toInt(), 0xFF111111.toInt(), 0xFFD6E4FF.toInt(), 0xFFFFFFFF.toInt(), 0xFFB0BEC5.toInt()),
        AppTheme("সমুদ্র", 0xAA0B2540.toInt(), Color.WHITE, 0xCC1E88E5.toInt(), 0x88163A5C.toInt(), 0xFF1E88E5.toInt()),
        AppTheme("বন", 0xAA0E2A1C.toInt(), Color.WHITE, 0xCC2E7D32.toInt(), 0x88173F28.toInt(), 0xFF2E7D32.toInt()),
        AppTheme("সূর্যাস্ত", 0xAA3B1F0E.toInt(), Color.WHITE, 0xCCE65100.toInt(), 0x88552A18.toInt(), 0xFFE65100.toInt())
    )
}
