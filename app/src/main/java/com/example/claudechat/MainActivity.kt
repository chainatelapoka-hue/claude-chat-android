package com.example.claudechat

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

class MainActivity : Activity() {

    companion object {
        private const val REQ_FILE = 101
    }

    private val io = Executors.newSingleThreadExecutor()
    private val ui = Handler(Looper.getMainLooper())

    /** What is sent to the API: the conversation so far. */
    private var history = JSONArray()
    private var busy = false
    private var pending: GeminiApi.Attachment? = null
    private var sidebarOpen = false

    private lateinit var root: FrameLayout
    private lateinit var statusDot: View
    private lateinit var statusText: TextView
    private lateinit var chatList: RecyclerView
    private lateinit var attachLabel: TextView
    private lateinit var messageInput: EditText
    private lateinit var sendButton: Button
    private lateinit var scrim: View
    private lateinit var sidebar: ScrollView
    private lateinit var modelSpinner: Spinner
    private lateinit var dotRow: LinearLayout
    private lateinit var sidebarStatus: TextView
    private lateinit var usageText: TextView
    private lateinit var skillText: TextView
    private lateinit var adapter: ChatAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        root = findViewById(R.id.root)
        statusDot = findViewById(R.id.statusDot)
        statusText = findViewById(R.id.statusText)
        chatList = findViewById(R.id.chatList)
        attachLabel = findViewById(R.id.attachLabel)
        messageInput = findViewById(R.id.messageInput)
        sendButton = findViewById(R.id.sendButton)
        scrim = findViewById(R.id.scrim)
        sidebar = findViewById(R.id.sidebar)
        modelSpinner = findViewById(R.id.modelSpinner)
        dotRow = findViewById(R.id.dotRow)
        sidebarStatus = findViewById(R.id.sidebarStatus)
        usageText = findViewById(R.id.usageText)
        skillText = findViewById(R.id.skillText)

        adapter = ChatAdapter(this)
        chatList.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
        chatList.adapter = adapter

        findViewById<ImageButton>(R.id.menuButton).setOnClickListener { toggleSidebar(true) }
        findViewById<ImageButton>(R.id.newChatButton).setOnClickListener { newChat() }
        findViewById<ImageButton>(R.id.attachButton).setOnClickListener { pickFile() }
        findViewById<ImageButton>(R.id.clearButton).setOnClickListener { deleteAll() }
        findViewById<ImageButton>(R.id.settingsButton).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<Button>(R.id.btnNewChat).setOnClickListener { newChat(); toggleSidebar(false) }
        findViewById<Button>(R.id.btnSkills).setOnClickListener {
            startActivity(Intent(this, SkillsActivity::class.java))
        }
        findViewById<Button>(R.id.btnCanvas).setOnClickListener {
            startActivity(Intent(this, CanvasActivity::class.java))
        }
        findViewById<Button>(R.id.btnFreeApis).setOnClickListener { showProviders() }
        sendButton.setOnClickListener { send() }
        scrim.setOnClickListener { toggleSidebar(false) }
        attachLabel.setOnClickListener { pending = null; attachLabel.visibility = View.GONE }

        modelSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, Prefs.MODELS)
        modelSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                Prefs.get(this@MainActivity).edit().putString(Prefs.KEY_MODEL, Prefs.MODELS[pos]).apply()
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        // Start the popup sidebar fully off-screen (after first layout, when its width is known).
        sidebar.post { sidebar.translationX = -sidebar.width.toFloat() }
        loadHistory()
    }

    override fun onResume() {
        super.onResume()
        applyTheme()
        modelSpinner.setSelection(Prefs.MODELS.indexOf(Prefs.model(this)).coerceAtLeast(0), false)
        refreshStatus()
    }

    override fun onPause() {
        super.onPause()
        saveHistoryIfEnabled()
    }

    override fun onDestroy() {
        io.shutdownNow()
        super.onDestroy()
    }

    override fun onBackPressed() {
        if (sidebarOpen) toggleSidebar(false) else super.onBackPressed()
    }

    // ---------- appearance ----------

    private fun applyTheme() {
        val t = Themes.all[Prefs.theme(this)]
        root.setBackgroundColor(t.bg)
        adapter.theme = t
        adapter.fontSp = Prefs.fontSp(this)
        adapter.notifyDataSetChanged()
        val hint = if (t.text == Color.WHITE) 0xAAFFFFFF.toInt() else 0xAA000000.toInt()
        messageInput.setTextColor(t.text)
        messageInput.setHintTextColor(hint)
        attachLabel.setTextColor(t.text)
        sidebar.setBackgroundColor((t.bg and 0x00FFFFFF) or 0xFF000000.toInt())
        paint(sidebar, t.text)
        paint(findViewById(R.id.topBar), t.text)
        buildDots()
        updateUsage()
        updateSkill()
    }

    private fun paint(v: View, color: Int) {
        if (v is TextView) v.setTextColor(color)
        if (v is ImageView) v.setColorFilter(color)
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) paint(v.getChildAt(i), color)
    }

    private fun buildDots() {
        val current = Prefs.theme(this)
        dotRow.removeAllViews()
        Themes.all.forEachIndexed { i, t ->
            val dot = View(this)
            dot.layoutParams = LinearLayout.LayoutParams(dp(30), dp(30)).apply { marginEnd = dp(10) }
            dot.background = if (i == current) oval(t.dot, dp(3), t.text) else oval(t.dot)
            dot.setOnClickListener {
                Prefs.get(this).edit().putInt(Prefs.KEY_THEME, i).apply()
                applyTheme()
            }
            dotRow.addView(dot)
        }
    }

    // ---------- status, usage, skills ----------

    private fun refreshStatus() {
        val key = Prefs.get(this).getString(Prefs.KEY_API, "").orEmpty()
        io.execute {
            val s = GeminiApi.status(key)
            ui.post { showStatus(s) }
        }
    }

    private fun showStatus(s: GeminiApi.State) {
        val (color, label) = when (s) {
            GeminiApi.State.LIVE -> Color.parseColor("#34C759") to "LIVE API অ্যাক্টিভ"
            GeminiApi.State.INVALID -> Color.parseColor("#E53935") to "ডি-অ্যাক্টিভেটেড (key ভুল)"
            GeminiApi.State.NO_KEY -> Color.parseColor("#9E9E9E") to "ডি-অ্যাক্টিভেটেড (key নেই)"
            GeminiApi.State.OFFLINE -> Color.parseColor("#FB8C00") to "ইন্টারনেট/সার্ভার সমস্যা"
        }
        statusDot.background = oval(color)
        statusText.text = label
        sidebarStatus.text = label
    }

    private fun updateUsage() {
        val used = Prefs.usedToday(this)
        val allow = Prefs.allowance(this)
        usageText.text = "আজ ব্যবহৃত: ${fmt(used)} টোকেন\n" +
            "দৈনিক বরাদ্দ: ${fmt(allow)}\n" +
            "বাকি (আনুমানিক): ${fmt((allow - used).coerceAtLeast(0))}\n" +
            "Google মোট বাকি সংখ্যা জানায় না, তাই এটা আপনার ব্যবহার থেকে হিসাব করা।"
    }

    private fun fmt(n: Int): String = "%,d".format(n)

    private fun updateSkill() {
        val list = Prefs.skills(this)
        skillText.text = "সক্রিয় স্কিল: " + (list.getOrNull(Prefs.activeSkill(this))?.name ?: "কোনোটি নয়")
    }

    private fun showProviders() {
        AlertDialog.Builder(this)
            .setTitle("ফ্রি API ও টোকেন")
            .setMessage(Providers.text)
            .setPositiveButton("ঠিক আছে", null)
            .show()
    }

    // ---------- sidebar ----------

    private fun toggleSidebar(open: Boolean) {
        sidebarOpen = open
        if (open) {
            updateUsage()
            updateSkill()
            sidebar.visibility = View.VISIBLE
            scrim.visibility = View.VISIBLE
            sidebar.animate().translationX(0f).setDuration(200).start()
        } else {
            scrim.visibility = View.GONE
            sidebar.animate().translationX(-sidebar.width.toFloat()).setDuration(200)
                .withEndAction { sidebar.visibility = View.INVISIBLE }
                .start()
        }
    }

    // ---------- chat ----------

    private fun send() {
        if (busy) return
        val text = messageInput.text.toString().trim()
        val att = pending
        if (text.isEmpty() && att == null) return

        val key = Prefs.get(this).getString(Prefs.KEY_API, "").orEmpty()
        if (key.isEmpty()) {
            toast("আগে সেটিংস থেকে API key বসান")
            return
        }
        if (Prefs.usedToday(this) >= Prefs.allowance(this)) {
            toast("আজকের টোকেন বরাদ্দ শেষ। সেটিংসে বাড়াতে পারেন")
            return
        }

        val parts = JSONArray()
        if (att != null) parts.put(att.part)
        if (text.isNotEmpty()) parts.put(JSONObject().put("text", text))
        history.put(turn("user", parts))
        addMsg("user", (if (att != null) "📎 ${att.name}\n" else "") + text)
        messageInput.setText("")
        pending = null
        attachLabel.visibility = View.GONE

        busy = true
        sendButton.isEnabled = false
        val model = Prefs.model(this)
        val maxT = Prefs.maxTokens(this)
        val system = activeSkillText()
        val recent = recentHistory()

        io.execute {
            val r = GeminiApi.send(key, model, maxT, system, recent)
            ui.post {
                busy = false
                sendButton.isEnabled = true
                val err = r.error
                val reply = r.text
                if (err != null || reply == null) {
                    addMsg("sys", err ?: "অজানা ত্রুটি")
                    history.remove(history.length() - 1) // keep history valid for the next try
                } else {
                    addMsg("ai", reply)
                    history.put(turn("model", JSONArray().put(JSONObject().put("text", reply))))
                    Prefs.addUsage(this, r.tokens)
                }
                updateUsage()
                saveHistoryIfEnabled()
            }
        }
    }

    /** Last N turns, starting with a user turn (the API expects that). */
    private fun recentHistory(): JSONArray {
        val n = history.length()
        var start = (n - Prefs.HISTORY_TURNS).coerceAtLeast(0)
        while (start < n && history.getJSONObject(start).getString("role") != "user") start++
        val out = JSONArray()
        for (i in start until n) out.put(history.get(i))
        return out
    }

    private fun activeSkillText(): String? =
        Prefs.skills(this).getOrNull(Prefs.activeSkill(this))?.text

    private fun addMsg(role: String, text: String) {
        adapter.add(role, text)
        chatList.scrollToPosition(adapter.itemCount - 1)
    }

    private fun turn(role: String, parts: JSONArray): JSONObject =
        JSONObject().put("role", role).put("parts", parts)

    private fun newChat() {
        history = JSONArray()
        adapter.clear()
        pending = null
        attachLabel.visibility = View.GONE
        saveHistoryIfEnabled()
        toast("নতুন চ্যাট শুরু হয়েছে")
    }

    private fun deleteAll() {
        newChat()
        Prefs.get(this).edit().remove(Prefs.KEY_HISTORY).apply()
        toast("সংরক্ষিত কথোপকথনও মুছে গেছে")
    }

    private fun saveHistoryIfEnabled() {
        if (!Prefs.saveHistory(this)) return
        Prefs.get(this).edit().putString(Prefs.KEY_HISTORY, compact(history).toString()).apply()
    }

    /** Saved copy without big file contents, so preferences stay small. */
    private fun compact(src: JSONArray): JSONArray {
        val out = JSONArray()
        for (i in 0 until src.length()) {
            val t = src.getJSONObject(i)
            val ps = t.getJSONArray("parts")
            val parts = JSONArray()
            for (j in 0 until ps.length()) {
                val p = ps.getJSONObject(j)
                val text = p.optString("text")
                when {
                    p.has("inline_data") -> parts.put(JSONObject().put("text", "[আগে পাঠানো ফাইল]"))
                    text.startsWith("[ফাইল:") -> parts.put(JSONObject().put("text", text.substringBefore('\n')))
                    else -> parts.put(p)
                }
            }
            out.put(JSONObject().put("role", t.getString("role")).put("parts", parts))
        }
        return out
    }

    private fun loadHistory() {
        if (!Prefs.saveHistory(this)) return
        val raw = Prefs.get(this).getString(Prefs.KEY_HISTORY, null) ?: return
        history = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        for (i in 0 until history.length()) {
            val t = history.getJSONObject(i)
            val ps = t.getJSONArray("parts")
            val text = buildString {
                for (j in 0 until ps.length()) append(ps.getJSONObject(j).optString("text"))
            }
            adapter.add(if (t.getString("role") == "user") "user" else "ai", text)
        }
    }

    // ---------- file attach ----------

    private fun pickFile() {
        startActivityForResult(
            Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),
            REQ_FILE
        )
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_FILE || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        toast("ফাইল পড়া হচ্ছে…")
        io.execute {
            val r = runCatching { GeminiApi.readAttachment(this, uri) }
            ui.post {
                r.onSuccess { a ->
                    pending = a
                    attachLabel.text = "📎 ${a.name}  (বাতিল করতে ট্যাপ করুন)"
                    attachLabel.visibility = View.VISIBLE
                }
                r.onFailure { e -> toast(e.message ?: "ফাইল পড়া যায়নি") }
            }
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
