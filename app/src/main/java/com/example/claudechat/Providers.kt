package com.example.claudechat

/**
 * One free AI provider.
 * gemini: uses Google's own API format; others use the OpenAI-style format.
 * freeOnly: only models whose id ends with ":free" are shown (OpenRouter).
 */
data class Provider(
    val id: String,
    val title: String,
    val base: String,
    val defaultModel: String,
    val gemini: Boolean = false,
    val freeOnly: Boolean = false
)

object Providers {
    val all = listOf(
        Provider("gemini", "Google Gemini", "https://generativelanguage.googleapis.com/v1beta", "gemini-2.5-flash", gemini = true),
        Provider("groq", "Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile"),
        Provider("openrouter", "OpenRouter", "https://openrouter.ai/api/v1", "meta-llama/llama-3.3-70b-instruct:free", freeOnly = true),
        Provider("cerebras", "Cerebras", "https://api.cerebras.ai/v1", "llama3.1-8b"),
        Provider("mistral", "Mistral", "https://api.mistral.ai/v1", "mistral-small-latest")
    )

    fun byId(id: String?): Provider = all.firstOrNull { it.id == id } ?: all[0]
}
