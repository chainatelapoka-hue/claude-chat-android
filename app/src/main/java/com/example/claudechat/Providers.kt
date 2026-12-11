package com.example.claudechat

object Providers {
    val text: String = """
গ্রুপ: Google
• Gemini API (AI Studio): ফ্রি টিয়ার আছে। মডেল ভেদে প্রতি মিনিট ও প্রতিদিনের সীমা আলাদা। কী: aistudio.google.com/apikey

গ্রুপ: দ্রুত ইনফারেন্স
• Groq: ক্রেডিট কার্ড লাগে না। নমুনা সীমা: প্রতি মিনিট ৩০ রিকোয়েস্ট, দিনে ১৪,৪০০ রিকোয়েস্ট (মডেল ভেদে আলাদা)। কী: console.groq.com
• Cerebras: প্রায় দিনে ১০ লাখ টোকেন, প্রসঙ্গ সীমা ৮K। কী: cloud.cerebras.ai

গ্রুপ: একাধিক মডেলের গেটওয়ে
• OpenRouter: ':free' মডেল বিনা খরচে। দিনে ৫০ রিকোয়েস্ট, ১০ ডলার ক্রেডিট কিনলে ১,০০০। কী: openrouter.ai
• Mistral: 'Experiment' ফ্রি প্ল্যান, কার্ড লাগে না। কী: console.mistral.ai

সতর্কতা: সীমা প্রায়ই বদলায়। নির্দিষ্ট সংখ্যা প্রতিটি সাইটের নিজস্ব পাতায় যাচাই করুন।
Google মোট বাকি টোকেন জানায় না। তাই অ্যাপ আপনার ব্যবহার থেকে আনুমানিক বাকি হিসাব করে।
""".trimIndent()
}
