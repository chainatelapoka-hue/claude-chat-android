package com.example.claudechat

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Chat client for the Gemini API (free tier).
 *
 * How it works:
 * 1. You type a message; it is added to `history` (the whole conversation so far).
 * 2. The full history is sent as JSON to Google's generateContent endpoint, with your API key.
 * 3. Google returns the model's reply as text; it is shown and added to `history`.
 * Sending the history each time is what lets the bot remember earlier turns.
 */
class MainActivity : Activity() {

    private val io = Executors.newSingleThreadExecutor()
    private val ui = Handler(Looper.getMainLooper())
    private var history = JSONArray()
    private var busy = false

    private lateinit var chatLog: TextView
    private lateinit var chatScroll: ScrollView
    private lateinit var messageInput: EditText
    private lateinit var sendButton: Button
    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        root = findViewById(R.id.root)
        chatLog = findViewById(R.id.chatLog)
        chatScroll = findViewById(R.id.chatScroll)
        messageInput = findViewById(R.id.messageInput)
        sendButton = findViewById(R.id.sendButton)

        findViewById<ImageButton>(R.id.settingsButton).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<ImageButton>(R.id.clearButton).setOnClickListener { clearChat() }
        sendButton.setOnClickListener { send() }

        loadHistory()
        applyAppearance()
    }

    override fun onResume() {
        super.onResume()
        applyAppearance()
    }

    override fun onPause() {
        super.onPause()
        saveHistoryIfEnabled()
    }

    override fun onDestroy() {
        io.shutdownNow()
        super.onDestroy()
    }

    private fun applyAppearance() {
        val c = this
        chatLog.textSize = Prefs.fontSp(c)
        val alpha = Prefs.panelAlpha(c)
        // Panels get the chosen transparency; the window itself stays see-through.
        val panelColor = Color.argb(alpha, 0, 0, 0)
        root.findViewById<View>(R.id.topBar).setBackgroundColor(panelColor)
        findViewById<View>(R.id.chatScroll).setBackgroundColor(panelColor)
        findViewById<View>(R.id.inputBar).setBackgroundColor(panelColor)
    }

    private fun send() {
        if (busy) return
        val text = messageInput.text.toString().trim()
        if (text.isEmpty()) return

        val key = Prefs.get(this).getString(Prefs.KEY_API, "").orEmpty()
        if (key.isEmpty()) {
            toast("আগে Settings থেকে API key বসান")
            return
        }

        messageInput.setText("")
        appendLog("আপনি", text)
        history.put(turn("user", text))
        setBusy(true)

        val model = Prefs.model(this)
        val maxTokens = Prefs.maxTokens(this)
        val snapshot = JSONArray(history.toString())

        io.execute {
            val started = System.currentTimeMillis()
            val reply = try {
                callGemini(key, model, maxTokens, snapshot)
            } catch (e: Exception) {
                "ত্রুটি: ${e.message ?: "নেটওয়ার্ক সমস্যা"}"
            }
            val took = System.currentTimeMillis() - started
            ui.post {
                setBusy(false)
                if (reply.startsWith("ত্রুটি")) {
                    appendLog("সতর্কতা", reply)
                    history.remove(history.length() - 1) // keep history valid for the next try
                } else {
                    appendLog("AI", reply)
                    history.put(turn("model", reply))
                    if (took > 15_000) appendLog("সতর্কতা", "উত্তর আসতে বেশি সময় লেগেছে (${took / 1000} সেকেন্ড)। ইন্টারনেট বা মডেল ধীর থাকতে পারে।")
                }
                saveHistoryIfEnabled()
            }
        }
    }

    private fun callGemini(key: String, model: String, maxTokens: Int, contents: JSONArray): String {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
        val body = JSONObject()
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("maxOutputTokens", maxTokens))

        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", key) // key in a header, not in the URL
            connectTimeout = 15_000
            readTimeout = 90_000
            doOutput = true
        }
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()

        if (code !in 200..299) {
            return when (code) {
                429 -> "ফ্রি সীমা শেষ। কিছুক্ষণ পরে বা আগামীকাল আবার চেষ্টা করুন।"
                400 -> "অনুরোধ ভুল (HTTP 400)। মডেল বা সেটিংস পরিবর্তন করে দেখুন।"
                401, 403 -> "API key ভুল বা অনুমতি নেই (HTTP $code)। Settings-এ key ঠিক করুন।"
                404 -> "এই মডেল পাওয়া যাচ্ছে না (HTTP 404)। Settings থেকে অন্য মডেল বাছুন।"
                else -> "সার্ভার ত্রুটি (HTTP $code)।"
            }
        }

        val candidates = JSONObject(raw).optJSONArray("candidates")
        val parts = candidates?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
        val text = parts?.optJSONObject(0)?.optString("text").orEmpty()
        return text.ifEmpty { "(খালি উত্তর — প্রশ্নটি আবার লিখে দেখুন)" }
    }

    private fun setBusy(b: Boolean) {
        busy = b
        sendButton.isEnabled = !b
        sendButton.text = if (b) "..." else "Send"
    }

    private fun appendLog(who: String, text: String) {
        chatLog.append("$who: $text\n\n")
        chatScroll.post { chatScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun turn(role: String, text: String): JSONObject =
        JSONObject().put("role", role).put("parts", JSONArray().put(JSONObject().put("text", text)))

    private fun clearChat() {
        history = JSONArray()
        chatLog.text = ""
        Prefs.get(this).edit().remove(Prefs.KEY_HISTORY).apply()
        toast("কথোপকথন মুছে গেছে")
    }

    private fun saveHistoryIfEnabled() {
        if (Prefs.saveHistory(this)) {
            Prefs.get(this).edit().putString(Prefs.KEY_HISTORY, history.toString()).apply()
        }
    }

    private fun loadHistory() {
        if (!Prefs.saveHistory(this)) return
        val saved = Prefs.get(this).getString(Prefs.KEY_HISTORY, null) ?: return
        history = try { JSONArray(saved) } catch (_: Exception) { JSONArray() }
        for (i in 0 until history.length()) {
            val t = history.getJSONObject(i)
            val who = if (t.getString("role") == "user") "আপনি" else "AI"
            val text = t.getJSONArray("parts").getJSONObject(0).getString("text")
            chatLog.append("$who: $text\n\n")
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
