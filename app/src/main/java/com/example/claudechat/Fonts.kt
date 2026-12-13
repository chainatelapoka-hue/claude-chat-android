package com.example.claudechat

import android.content.Context
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat

/**
 * Body: Rajdhani (default) or system font. Titles: Orbitron Black (default) or system bold.
 * Fonts are bundled in res/font (SIL Open Font License).
 */
object Fonts {
    private var rajdhani: Typeface? = null
    private var orbitron: Typeface? = null

    private fun load(c: Context) {
        if (rajdhani == null) {
            rajdhani = ResourcesCompat.getFont(c, R.font.rajdhani_medium)
            orbitron = ResourcesCompat.getFont(c, R.font.orbitron_black)
        }
    }

    fun bodyFor(c: Context, mode: Int): Typeface? {
        load(c)
        return if (mode == 1) Typeface.DEFAULT else rajdhani
    }

    fun titleFor(c: Context, mode: Int): Typeface? {
        load(c)
        return if (mode == 1) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else orbitron
    }

    fun body(c: Context): Typeface? = bodyFor(c, Prefs.bodyFontMode(c))

    /** Text of 18sp and bigger is treated as a title. */
    fun apply(c: Context, v: View) {
        if (v is TextView) {
            val big = v.textSize >= 18f * c.resources.displayMetrics.scaledDensity
            v.typeface = if (big) titleFor(c, Prefs.titleFontMode(c)) else body(c)
        }
        if (v is ViewGroup) for (i in 0 until v.childCount) apply(c, v.getChildAt(i))
    }
}
