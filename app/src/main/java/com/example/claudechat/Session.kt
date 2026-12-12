package com.example.claudechat

import org.json.JSONArray

/**
 * Chat state kept in memory, so it survives a language change (Activity recreate).
 * It is cleared when the app process ends; saved history is handled by Prefs.
 */
object Session {
    /** API conversation in Gemini format: {role: user|model, parts: [...]}. */
    var turns = JSONArray()
    /** What is shown on screen. */
    val msgs = ArrayList<Msg>()
    var busy = false
    var pending: ChatApi.Attachment? = null
}
