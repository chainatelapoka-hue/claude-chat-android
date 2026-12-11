package com.example.claudechat

import android.content.Context
import android.graphics.drawable.GradientDrawable

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

fun oval(color: Int, strokePx: Int = 0, strokeColor: Int = 0): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
        if (strokePx > 0) setStroke(strokePx, strokeColor)
    }
