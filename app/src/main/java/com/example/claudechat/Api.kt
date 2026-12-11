package com.example.claudechat

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.webkit.MimeTypeMap
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** All network code for Gemini. Plain HttpURLConnection: no extra libraries, small APK. */
object GeminiApi {
    private const val MODELS_URL = "https://generativelanguage.googleapis.com/v1beta/models"
    private const val MAX_FILE_BYTES = 10 * 1024 * 1024
    private const val MAX_TEXT_CHARS = 200_000
    private val TEXT_EXT = setOf(
        "txt", "md", "csv", "json", "xml", "html", "kt", "java", "py", "js",
        "kts", "gradle", "yml", "yaml", "log"
    )

    class Reply(val text: String?, val error: String?, val tokens: Int)
    class Attachment(val part: JSONObject, val name: String)
    enum class State { LIVE, INVALID, OFFLINE, NO_KEY }

    fun send(key: String, model: String, maxTokens: Int, system: String?, contents: JSONArray): Reply {
        val body = JSONObject()
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("maxOutputTokens", maxTokens))
        if (!system.isNullOrBlank()) {
            body.put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
        }
        return try {
            val (code, raw) = call("$MODELS_URL/$model:generateContent", key, "POST", body.toString(), 15_000, 90_000)
            if (code !in 200..299) return Reply(null, errorText(code), 0)
            val o = JSONObject(raw)
            val parts = o.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            val text = buildString {
                if (parts != null) for (i in 0 until parts.length()) append(parts.optJSONObject(i)?.optString("text").orEmpty())
            }
            val tokens = o.optJSONObject("usageMetadata")?.optInt("totalTokenCount", 0) ?: 0
            Reply(text.ifEmpty { "(খালি উত্তর, প্রশ্নটি আবার লিখে দেখুন)" }, null, tokens)
        } catch (e: Exception) {
            Reply(null, "নেটওয়ার্ক/উত্তর সমস্যা: ${e.message ?: "অজানা"}", 0)
        }
    }

    /** Live check used for the LIVE / DE-ACTIVATED indicator. */
    fun status(key: String): State {
        if (key.isEmpty()) return State.NO_KEY
        return try {
            when (call("$MODELS_URL?pageSize=1", key, "GET", null, 8_000, 8_000).first) {
                in 200..299 -> State.LIVE
                400, 401, 403 -> State.INVALID
                else -> State.OFFLINE
            }
        } catch (_: Exception) {
            State.OFFLINE
        }
    }

    /** Reads a picked file: text becomes a text part, anything else goes as inline data. */
    fun readAttachment(ctx: Context, uri: Uri): Attachment {
        val cr = ctx.contentResolver
        val name = cr.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && i >= 0) c.getString(i) else null
        } ?: "ফাইল"
        val ext = name.substringAfterLast('.', "").lowercase()
        val mime = cr.getType(uri)
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: "application/octet-stream"
        val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: throw IllegalStateException("ফাইল খোলা যায়নি")
        if (bytes.size > MAX_FILE_BYTES) throw IllegalStateException("ফাইল ১০ MB-র বেশি হলে পাঠানো যাবে না")
        val isText = mime.startsWith("text/") || mime == "application/json" || mime == "application/xml" || ext in TEXT_EXT
        val part = if (isText) {
            val text = String(bytes, Charsets.UTF_8).take(MAX_TEXT_CHARS)
            JSONObject().put("text", "[ফাইল: $name]\n$text")
        } else {
            JSONObject().put(
                "inline_data",
                JSONObject().put("mime_type", mime).put("data", Base64.encodeToString(bytes, Base64.NO_WRAP))
            )
        }
        return Attachment(part, name)
    }

    private fun errorText(code: Int): String = when (code) {
        429 -> "ফ্রি সীমা শেষ। কিছুক্ষণ বা আগামীকাল আবার চেষ্টা করুন।"
        400 -> "অনুরোধ ভুল (400)। ফাইলের ধরন হয়তো সমর্থিত নয়।"
        401, 403 -> "API key ভুল বা অনুমতি নেই (HTTP $code)। সেটিংসে key ঠিক করুন।"
        404 -> "এই মডেল পাওয়া যাচ্ছে না (404)। সেটিংসে অন্য মডেল বাছুন।"
        else -> "সার্ভার ত্রুটি (HTTP $code)"
    }

    private fun call(url: String, key: String, method: String, body: String?, connectMs: Int, readMs: Int): Pair<Int, String> {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.setRequestProperty("x-goog-api-key", key) // key in a header, not in the URL
            conn.connectTimeout = connectMs
            conn.readTimeout = readMs
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            return code to raw
        } finally {
            conn.disconnect()
        }
    }
}
