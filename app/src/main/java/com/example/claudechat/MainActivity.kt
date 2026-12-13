package com.example.claudechat

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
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

class MainActivity : BaseActivity() {

    companion object {
        private const val REQ_FILE = 101
        /** Shared worker, so a reply still arrives if the screen was rebuilt (language change). */
        private val io = Executors.newSingleThreadExecutor()
    }

    private val ui = Handler(Looper.getMainLooper())
    private var sidebarOpen = false
    private var shownModels: List<ChatApi.ModelInfo> = emptyList()

    private lateinit var root: FrameLayout
    private lateinit var statusDot: View
    private lateinit var statusText: TextView
    private lateinit var chatList: RecyclerView
    private lateinit var attachLabel: TextView
    private lateinit var messageInput: EditText
    private lateinit var sendButton: Button
    private lateinit var scrim: View
    private lateinit var sidebar: ScrollView
    private lateinit var providerSpinner: Spinner
    private lateinit var modelSpinner: Spinner
    private lateinit var refreshModels: Button
    private lateinit var langButton: Button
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
        providerSpinner = findViewById(R.id.providerSpinner)
        modelSpinner = findViewById(R.id.modelSpinner)
        refreshModels = findViewById(R.id.refreshModels)
        langButton = findViewById(R.id.langButton)
        dotRow = findViewById(R.id.dotRow)
        sidebarStatus = findViewById(R.id.sidebarStatus)
        usageText = findViewById(R.id.usageText)
        skillText = findViewById(R.id.skillText)

        adapter = ChatAdapter(this, Session.msgs)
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
        findViewById<Button>(R.id.btnDesign).setOnClickListener {
            startActivity(Intent(this, DesignActivity::class.java))
        }
        findViewById<Button>(R.id.btnThemeEdit).setOnClickListener {
            startActivity(Intent(this, ThemeEditActivity::class.java))
        }
        findViewById<Button>(R.id.btnFreeApis).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.btn_free_info)
                .setMessage(R.string.provider_info)
                .setPositiveButton(android.R.string.ok, null)
                .show()
        }
        langButton.setOnClickListener {
            Lang.toggle(this)
            recreate()
        }
        refreshModels.setOnClickListener { fetchModels() }
        sendButton.setOnClickListener { send() }
        scrim.setOnClickListener { toggleSidebar(false) }
        attachLabel.setOnClickListener { Session.pending = null; attachLabel.visibility = View.GONE }

        providerSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                val chosen = Providers.all[pos]
                if (chosen.id != Prefs.provider(this@MainActivity).id) {
                    Prefs.setProvider(this@MainActivity, chosen.id)
                    loadModelSpinner()
                    autoFetch()
                    refreshStatus()
                    updateUsage()
                }
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        modelSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pos in shownModels.indices) {
                    Prefs.setModel(this@MainActivity, Prefs.provider(this@MainActivity), shownModels[pos].id)
                }
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        // Start the popup sidebar fully off-screen (after first layout, when its width is known).
        sidebar.post { sidebar.translationX = -sidebar.width.toFloat() }
        if (Session.msgs.isEmpty()) loadHistory()
    }

    override fun onResume() {
        super.onResume()
        applyTheme()
        providerSpinner.setSelection(Providers.all.indexOf(Prefs.provider(this)).coerceAtLeast(0), false)
        loadModelSpinner()
        autoFetch()
        sendButton.isEnabled = !Session.busy
        refreshStatus()
    }

    override fun onPause() {
        super.onPause()
        saveHistoryIfEnabled()
    }

    override fun onBackPressed() {
        if (sidebarOpen) toggleSidebar(false) else super.onBackPressed()
    }

    // ---------- appearance ----------

    private fun applyTheme() {
        val t = Themes.current(this)
        root.setBackgroundColor(t.bg)
        adapter.theme = t
        adapter.fontSp = Prefs.fontSp(this)
        adapter.notifyDataSetChanged()
        messageInput.setTextColor(t.text)
        messageInput.setBackgroundColor(t.card)
        messageInput.setHintTextColor((t.text and 0x00FFFFFF) or 0x88000000.toInt())
        sendButton.setBackgroundColor(t.accent)
        sendButton.setTextColor(if (Themes.isLight(t.accent)) Color.BLACK else Color.WHITE)
        attachLabel.setTextColor(t.text)
        sidebar.setBackgroundColor(t.card)
        paint(sidebar, t.text)
        paint(findViewById(R.id.topBar), t.text)
        styleSidebar(t)
        buildDots()
        updateUsage()
        updateSkill()
    }

    /** Sidebar buttons and dropdowns get the theme's own fill and text colour. */
    private fun styleSidebar(t: AppTheme) {
        fun box(fill: Int) = GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(Prefs.radius(this@MainActivity)).toFloat()
            setStroke(dp(1), 0x66888888)
        }
        fun walk(v: View) {
            when (v) {
                is Button -> { v.background = box(t.bg); v.setTextColor(t.text) }
                is Spinner -> v.background = box(t.bg)
                is android.view.ViewGroup -> for (i in 0 until v.childCount) walk(v.getChildAt(i))
            }
        }
        walk(sidebar)
        val saved = Providers.all.indexOf(Prefs.provider(this)).coerceAtLeast(0)
        providerSpinner.adapter = themedAdapter(Providers.all.map { it.title })
        providerSpinner.setSelection(saved, false)
        loadModelSpinner()
    }

    /** Spinner rows that use the theme's text and card colours (the default ones are white on white). */
    private fun themedAdapter(items: List<String>): ArrayAdapter<String> {
        val t = Themes.current(this)
        return object : ArrayAdapter<String>(this@MainActivity, android.R.layout.simple_spinner_item, items) {
            override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View =
                super.getView(position, convertView, parent).also { (it as TextView).setTextColor(t.text) }

            override fun getDropDownView(position: Int, convertView: View?, parent: android.view.ViewGroup): View =
                super.getDropDownView(position, convertView, parent).also {
                    (it as TextView).setTextColor(t.text)
                    it.setBackgroundColor(t.card)
                }
        }
    }

    private fun paint(v: View, color: Int) {
        if (v is TextView) v.setTextColor(color)
        if (v is ImageView) v.setColorFilter(color)
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) paint(v.getChildAt(i), color)
    }

    private fun buildDots() {
        val current = Prefs.theme(this)
        dotRow.removeAllViews()
        Themes.all.forEachIndexed { i, _ ->
            val t = Themes.resolve(this, i)
            val dot = View(this)
            dot.layoutParams = LinearLayout.LayoutParams(dp(30), dp(30)).apply { marginEnd = dp(10) }
            dot.background = if (i == current) oval(t.accent, dp(3), Color.WHITE) else oval(t.accent)
            dot.setOnClickListener {
                Prefs.get(this).edit().putInt(Prefs.KEY_THEME, i).apply()
                applyTheme()
            }
            dotRow.addView(dot)
        }
    }

    // ---------- provider, models, status ----------

    /** Fills the model spinner with this provider's cached list, or its default model. */
    private fun loadModelSpinner() {
        val p = Prefs.provider(this)
        val cached = Prefs.cachedModels(this, p)
        shownModels = cached.ifEmpty { listOf(ChatApi.ModelInfo(p.defaultModel, p.defaultModel)) }
        modelSpinner.adapter = themedAdapter(shownModels.map { it.label })
        val current = Prefs.model(this, p)
        modelSpinner.setSelection(shownModels.indexOfFirst { it.id == current }.coerceAtLeast(0), false)
    }

    /** Key present but no model list yet: fetch the names automatically. */
    private fun autoFetch() {
        val p = Prefs.provider(this)
        if (Prefs.apiKey(this, p).isNotEmpty() && Prefs.cachedModels(this, p).isEmpty()) fetchModels(silent = true)
    }

    /** Asks the provider which models this key can use, then stores the list. */
    private fun fetchModels(silent: Boolean = false) {
        val p = Prefs.provider(this)
        val key = Prefs.apiKey(this, p)
        if (key.isEmpty()) {
            if (!silent) toast(getString(R.string.need_key))
            return
        }
        if (!silent) toast(getString(R.string.models_fetching))
        io.execute {
            val r = ChatApi.listModels(this, p, key)
            ui.post {
                val list = r.models
                if (list != null) {
                    Prefs.saveModels(this, p, list)
                    if (Prefs.provider(this).id == p.id) loadModelSpinner()
                    if (!silent) toast(getString(R.string.models_count, list.size))
                } else if (!silent) {
                    toast(r.error ?: getString(R.string.unknown_error))
                }
            }
        }
    }

    private fun refreshStatus() {
        val p = Prefs.provider(this)
        val key = Prefs.apiKey(this, p)
        io.execute {
            val s = ChatApi.status(p, key)
            ui.post { if (Prefs.provider(this).id == p.id) showStatus(p, s) }
        }
    }

    private fun showStatus(p: Provider, s: ChatApi.State) {
        val (color, label) = when (s) {
            ChatApi.State.LIVE -> Color.parseColor("#34C759") to getString(R.string.status_live, p.title)
            ChatApi.State.INVALID -> Color.parseColor("#E53935") to getString(R.string.status_invalid, p.title)
            ChatApi.State.NO_KEY -> Color.parseColor("#9E9E9E") to getString(R.string.status_nokey, p.title)
            ChatApi.State.OFFLINE -> Color.parseColor("#FB8C00") to getString(R.string.status_offline, p.title)
        }
        statusDot.background = oval(color)
        statusText.text = label
        sidebarStatus.text = label
    }

    private fun updateUsage() {
        val used = Prefs.usedToday(this)
        val allow = Prefs.allowance(this)
        usageText.text = getString(R.string.usage_today, fmt(used)) + "\n" +
            getString(R.string.usage_allowance, fmt(allow)) + "\n" +
            getString(R.string.usage_left, fmt((allow - used).coerceAtLeast(0))) + "\n" +
            getString(R.string.usage_note)
    }

    private fun fmt(n: Int): String = "%,d".format(n)

    private fun updateSkill() {
        val list = Prefs.skills(this)
        val name = list.getOrNull(Prefs.activeSkill(this))?.name ?: getString(R.string.skill_none)
        skillText.text = getString(R.string.skill_active, name)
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
        if (Session.busy) return
        val text = messageInput.text.toString().trim()
        val att = Session.pending
        if (text.isEmpty() && att == null) return

        val p = Prefs.provider(this)
        val key = Prefs.apiKey(this, p)
        if (key.isEmpty()) {
            toast(getString(R.string.need_key))
            return
        }
        if (Prefs.usedToday(this) >= Prefs.allowance(this)) {
            toast(getString(R.string.limit_reached))
            return
        }

        val parts = JSONArray()
        if (att != null) parts.put(att.part)
        if (text.isNotEmpty()) parts.put(JSONObject().put("text", text))
        Session.turns.put(turn("user", parts))
        addMsg("user", (if (att != null) "📎 ${att.name}\n" else "") + text)
        messageInput.setText("")
        Session.pending = null
        attachLabel.visibility = View.GONE

        Session.busy = true
        sendButton.isEnabled = false
        val model = Prefs.model(this, p)
        val maxT = Prefs.maxTokens(this)
        val system = activeSkillText()
        val recent = recentHistory()

        io.execute {
            val r = ChatApi.send(this, p, key, model, maxT, system, recent)
            ui.post {
                Session.busy = false
                sendButton.isEnabled = true
                val err = r.error
                val reply = r.text
                if (err != null || reply == null) {
                    addMsg("sys", err ?: getString(R.string.unknown_error))
                    Session.turns.remove(Session.turns.length() - 1) // keep history valid for the next try
                } else {
                    addMsg("ai", reply)
                    Session.turns.put(turn("model", JSONArray().put(JSONObject().put("text", reply))))
                    Prefs.addUsage(this, r.tokens)
                }
                updateUsage()
                saveHistoryIfEnabled()
            }
        }
    }

    /** Last N turns, starting with a user turn (the API expects that). */
    private fun recentHistory(): JSONArray {
        val h = Session.turns
        val n = h.length()
        var start = (n - Prefs.HISTORY_TURNS).coerceAtLeast(0)
        while (start < n && h.getJSONObject(start).getString("role") != "user") start++
        val out = JSONArray()
        for (i in start until n) out.put(h.get(i))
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
        Session.turns = JSONArray()
        adapter.clear()
        Session.pending = null
        attachLabel.visibility = View.GONE
        saveHistoryIfEnabled()
        toast(getString(R.string.new_chat_started))
    }

    private fun deleteAll() {
        newChat()
        Prefs.get(this).edit().remove(Prefs.KEY_HISTORY).apply()
        toast(getString(R.string.all_deleted))
    }

    private fun saveHistoryIfEnabled() {
        if (!Prefs.saveHistory(this)) return
        Prefs.get(this).edit().putString(Prefs.KEY_HISTORY, compact(Session.turns).toString()).apply()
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
                    p.has("inline_data") -> parts.put(JSONObject().put("text", "[file sent earlier]"))
                    text.startsWith(ChatApi.FILE_PREFIX) -> parts.put(JSONObject().put("text", text.substringBefore('\n')))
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
        Session.turns = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        for (i in 0 until Session.turns.length()) {
            val t = Session.turns.getJSONObject(i)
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
        toast(getString(R.string.file_reading))
        io.execute {
            val r = runCatching { ChatApi.readAttachment(this, uri) }
            ui.post {
                r.onSuccess { a ->
                    Session.pending = a
                    attachLabel.text = getString(R.string.attach_cancel, a.name)
                    attachLabel.visibility = View.VISIBLE
                }
                r.onFailure { e -> toast(e.message ?: getString(R.string.file_read_fail)) }
            }
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
