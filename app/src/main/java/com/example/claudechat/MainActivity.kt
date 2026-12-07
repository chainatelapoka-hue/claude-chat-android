package com.example.claudechat

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Minimal chat client using the Google Gemini API (free tier).
 * No extra libraries: plain HttpURLConnection + org.json keeps the APK small and fast.
 */
class MainActivity : Activity() {

    private val io = Executors.newSingleThreadExecutor()
    private val ui = Handler(Looper.getMainLooper())
    private val history = JSONArray()

    private lateinit var apiKeyInput: EditText
    private lateinit var chatLog: TextView
    private lateinit var chatScroll: ScrollView
    private lateinit var messageInput: EditText

    private val prefs by lazy { getSharedPreferences("settings", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        apiKeyInput = findViewById(R.id.apiKeyInput)
        chatLog = findViewById(R.id.chatLog)
        chatScroll = findViewById(R.id.chatScroll)
        messageInput = findViewById(R.id.messageInput)

        apiKeyInput.setText(prefs.getString("api_key", ""))

        findViewById<Button>(R.id.saveKeyButton).setOnClickListener {
            prefs.edit().putString("api_key", apiKeyInput.text.toString().trim()).apply()
            Toast.makeText(this, "Key saved", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.sendButton).setOnClickListener { send() }
    }

    override fun onDestroy() {
        io.shutdownNow()
        super.onDestroy()
    }

    private fun send() {
        val text = messageInput.text.toString().trim()
        val key = prefs.getString("api_key", "").orEmpty()
        if (text.isEmpty()) return
        if (key.isEmpty()) {
            Toast.makeText(this, "আগে API key বসিয়ে Save চাপুন", Toast.LENGTH_LONG).show()
            return
        }

        messageInput.setText("")
        appendLog("আপনি: $text")
        history.put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", text))))

        io.execute {
            val reply = try {
                callGemini(key)
            } catch (e: Exception) {
                "ত্রুটি: ${e.message}"
            }
            ui.post {
                appendLog("AI: $reply")
                if (!reply.startsWith("ত্রুটি")) {
                    history.put(JSONObject().put("role", "model").put("parts", JSONArray().put(JSONObject().put("text", reply))))
                } else {
                    // drop the unanswered user turn so the next request stays valid
                    history.remove(history.length() - 1)
                }
            }
        }
    }

    private fun callGemini(key: String): String {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=$key")
        val body = JSONObject()
            .put("contents", history)
            .put("generationConfig", JSONObject().put("maxOutputTokens", 1024))

        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            connectTimeout = 15_000
            readTimeout = 60_000
            doOutput = true
        }
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()

        if (code !in 200..299) {
            return when (code) {
                429 -> "ফ্রি সীমা শেষ। কিছুক্ষণ পরে আবার চেষ্টা করুন।"
                400, 403 -> "API key ভুল বা অনুমতি নেই (HTTP $code)।"
                else -> "সার্ভার ত্রুটি (HTTP $code)।"
            }
        }

        val candidates = JSONObject(raw).optJSONArray("candidates")
        val parts = candidates?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
        return parts?.optJSONObject(0)?.optString("text").orEmpty().ifEmpty { "(খালি উত্তর)" }
    }

    private fun appendLog(line: String) {
        chatLog.append(line + "\n\n")
        chatScroll.post { chatScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    companion object {
        // Cheap, fast model that has a free tier. Change here if Google renames it.
        private const val MODEL = "gemini-2.0-flash"
    }
}
