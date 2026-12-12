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

/**
 * All network code. Gemini uses Google's format; Groq, OpenRouter, Cerebras and Mistral
 * use the OpenAI-style /chat/completions format. Plain HttpURLConnection: no extra libraries.
 */
object ChatApi {
    /** Marker put in front of text file contents, so saved history can recognise them. */
    const val FILE_PREFIX = "[File: "

    private const val MAX_FILE_BYTES = 10 * 1024 * 1024
    private const val MAX_TEXT_CHARS = 200_000
    private val TEXT_EXT = setOf(
        "txt", "md", "csv", "json", "xml", "html", "kt", "java", "py", "js",
        "kts", "gradle", "yml", "yaml", "log"
    )

    class Reply(val text: String?, val error: String?, val tokens: Int)
    class Attachment(val part: JSONObject, val name: String)
    class ModelInfo(val id: String, val label: String)
    class ModelList(val models: List<ModelInfo>?, val error: String?)
    enum class State { LIVE, INVALID, OFFLINE, NO_KEY }

    /** contents: history in Gemini format. */
    fun send(ctx: Context, p: Provider, key: String, model: String, maxTokens: Int, system: String?, contents: JSONArray): Reply {
        if (!p.gemini && hasInlineData(contents)) return Reply(null, ctx.getString(R.string.err_no_files), 0)
        return try {
            if (p.gemini) sendGemini(ctx, p, key, model, maxTokens, system, contents)
            else sendOpenAi(ctx, p, key, model, maxTokens, system, contents)
        } catch (e: Exception) {
            Reply(null, ctx.getString(R.string.network_error, e.message ?: "?"), 0)
        }
    }

    private fun sendGemini(ctx: Context, p: Provider, key: String, model: String, maxTokens: Int, system: String?, contents: JSONArray): Reply {
        val body = JSONObject()
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("maxOutputTokens", maxTokens))
        if (!system.isNullOrBlank()) {
            body.put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
        }
        val (code, raw) = call("${p.base}/models/$model:generateContent", mapOf("x-goog-api-key" to key),
            "POST", body.toString(), 15_000, 90_000)
        if (code !in 200..299) return Reply(null, errorText(ctx, code), 0)
        val o = JSONObject(raw)
        val parts = o.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
        val text = joinText(parts)
        val tokens = o.optJSONObject("usageMetadata")?.optInt("totalTokenCount", 0) ?: 0
        return Reply(text.ifEmpty { ctx.getString(R.string.empty_reply) }, null, tokens)
    }

    private fun sendOpenAi(ctx: Context, p: Provider, key: String, model: String, maxTokens: Int, system: String?, contents: JSONArray): Reply {
        val msgs = JSONArray()
        if (!system.isNullOrBlank()) msgs.put(JSONObject().put("role", "system").put("content", system))
        for (i in 0 until contents.length()) {
            val t = contents.getJSONObject(i)
            val role = if (t.getString("role") == "model") "assistant" else "user"
            msgs.put(JSONObject().put("role", role).put("content", joinText(t.optJSONArray("parts"))))
        }
        val body = JSONObject().put("model", model).put("messages", msgs).put("max_tokens", maxTokens)
        val (code, raw) = call("${p.base}/chat/completions", bearer(key), "POST", body.toString(), 15_000, 90_000)
        if (code !in 200..299) return Reply(null, errorText(ctx, code), 0)
        val o = JSONObject(raw)
        val text = o.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty()
        val tokens = o.optJSONObject("usage")?.optInt("total_tokens", 0) ?: 0
        return Reply(text.ifEmpty { ctx.getString(R.string.empty_reply) }, null, tokens)
    }

    /** Live check for the LIVE / DE-ACTIVATED indicator. Uses the model-list call. */
    fun status(p: Provider, key: String): State {
        if (key.isEmpty()) return State.NO_KEY
        return try {
            when (modelsCall(p, key).first) {
                in 200..299 -> State.LIVE
                400, 401, 403 -> State.INVALID
                else -> State.OFFLINE
            }
        } catch (_: Exception) {
            State.OFFLINE
        }
    }

    /** Fetches the models this key can use. Gemini: generateContent models only. OpenRouter: :free only. */
    fun listModels(ctx: Context, p: Provider, key: String): ModelList {
        if (key.isEmpty()) return ModelList(null, ctx.getString(R.string.need_key))
        return try {
            val (code, raw) = modelsCall(p, key)
            if (code !in 200..299) return ModelList(null, errorText(ctx, code))
            val arr = JSONObject(raw).optJSONArray(if (p.gemini) "models" else "data") ?: JSONArray()
            val out = ArrayList<ModelInfo>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (p.gemini) {
                    val name = o.optString("name")
                    val methods = o.optJSONArray("supportedGenerationMethods")
                    val canChat = methods != null && (0 until methods.length()).any { methods.getString(it) == "generateContent" }
                    if (name.startsWith("models/gemini") && canChat) {
                        val id = name.removePrefix("models/")
                        out.add(ModelInfo(id, o.optString("displayName").ifEmpty { id }))
                    }
                } else {
                    val id = o.optString("id")
                    if (id.isEmpty()) continue
                    if (p.freeOnly && !id.endsWith(":free")) continue
                    out.add(ModelInfo(id, id))
                }
            }
            if (out.isEmpty()) ModelList(null, ctx.getString(R.string.models_none))
            else ModelList(out.sortedBy { it.id }, null)
        } catch (e: Exception) {
            ModelList(null, ctx.getString(R.string.network_error, e.message ?: "?"))
        }
    }

    /** Reads a picked file: text becomes a text part, anything else goes as inline data. */
    fun readAttachment(ctx: Context, uri: Uri): Attachment {
        val cr = ctx.contentResolver
        val name = cr.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && i >= 0) c.getString(i) else null
        } ?: "file"
        val ext = name.substringAfterLast('.', "").lowercase()
        val mime = cr.getType(uri)
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: "application/octet-stream"
        val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException(ctx.getString(R.string.file_open_fail))
        if (bytes.size > MAX_FILE_BYTES) throw IllegalStateException(ctx.getString(R.string.file_too_big))
        val isText = mime.startsWith("text/") || mime == "application/json" || mime == "application/xml" || ext in TEXT_EXT
        val part = if (isText) {
            val text = String(bytes, Charsets.UTF_8).take(MAX_TEXT_CHARS)
            JSONObject().put("text", "$FILE_PREFIX$name]\n$text")
        } else {
            JSONObject().put(
                "inline_data",
                JSONObject().put("mime_type", mime).put("data", Base64.encodeToString(bytes, Base64.NO_WRAP))
            )
        }
        return Attachment(part, name)
    }

    fun hasInlineData(contents: JSONArray): Boolean {
        for (i in 0 until contents.length()) {
            val parts = contents.getJSONObject(i).optJSONArray("parts") ?: continue
            for (j in 0 until parts.length()) if (parts.getJSONObject(j).has("inline_data")) return true
        }
        return false
    }

    private fun joinText(parts: JSONArray?): String {
        if (parts == null) return ""
        return buildString {
            for (i in 0 until parts.length()) append(parts.optJSONObject(i)?.optString("text").orEmpty())
        }
    }

    private fun bearer(key: String) = mapOf("Authorization" to "Bearer $key")

    private fun modelsCall(p: Provider, key: String): Pair<Int, String> =
        if (p.gemini) call("${p.base}/models?pageSize=1000", mapOf("x-goog-api-key" to key), "GET", null, 8_000, 10_000)
        else call("${p.base}/models", bearer(key), "GET", null, 8_000, 10_000)

    private fun errorText(ctx: Context, code: Int): String = when (code) {
        429 -> ctx.getString(R.string.err_429)
        400 -> ctx.getString(R.string.err_400)
        401, 403 -> ctx.getString(R.string.err_auth, code)
        404 -> ctx.getString(R.string.err_404)
        else -> ctx.getString(R.string.err_server, code)
    }

    /** Key goes in a header, never in the URL. */
    private fun call(url: String, headers: Map<String, String>, method: String, body: String?, connectMs: Int, readMs: Int): Pair<Int, String> {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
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
