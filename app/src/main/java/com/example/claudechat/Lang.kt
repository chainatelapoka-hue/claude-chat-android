package com.example.claudechat

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** Bengali (bn) or English (en). Applied in attachBaseContext, so every screen uses it. */
object Lang {
    fun code(c: Context): String = Prefs.lang(c)

    fun wrap(base: Context): Context {
        val locale = Locale(code(base))
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    fun toggle(c: Context) {
        val next = if (code(c) == "bn") "en" else "bn"
        Prefs.get(c).edit().putString(Prefs.KEY_LANG, next).apply()
    }
}
