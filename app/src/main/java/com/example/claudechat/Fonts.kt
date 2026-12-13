package com.example.claudechat

import android.content.Context
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat

/**
 * Import Wave style: Orbitron Black for big titles, Rajdhani for body text.
 * Fonts are bundled in res/font (SIL Open Font License).
 */
object Fonts {
    private var body: Typeface? = null
    private var display: Typeface? = null

    private fun load(c: Context) {
        if (body == null) {
            body = ResourcesCompat.getFont(c, R.font.rajdhani_medium)
            display = ResourcesCompat.getFont(c, R.font.orbitron_black)
        }
    }

    fun body(c: Context): Typeface? {
        load(c)
        return body
    }

    /** Text of 18sp and bigger is treated as a title. */
    fun apply(c: Context, v: View) {
        load(c)
        if (v is TextView) {
            val big = v.textSize >= 18f * c.resources.displayMetrics.scaledDensity
            v.typeface = if (big) display else body
        }
        if (v is ViewGroup) for (i in 0 until v.childCount) apply(c, v.getChildAt(i))
    }
}
