package com.example.claudechat

import android.app.Activity
import android.content.Context

/** Shared base: applies the chosen language and the app fonts to every screen. */
abstract class BaseActivity : Activity() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(Lang.wrap(base))
    }

    override fun onResume() {
        super.onResume()
        Fonts.apply(this, window.decorView)
    }
}
