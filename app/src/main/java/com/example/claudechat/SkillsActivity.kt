package com.example.claudechat

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast

/** Teach the bot a skill: a name and an instruction. The active skill is sent with every question. */
class SkillsActivity : BaseActivity() {

    private lateinit var adapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            setBackgroundColor(0xFF121212.toInt())
        }
        root.addView(TextView(this).apply {
            text = "স্কিল"
            textSize = 22f
            setTextColor(Color.WHITE)
        })
        root.addView(TextView(this).apply {
            text = "নির্দেশনা সেভ করুন, তারপর একটা স্কিলে ট্যাপ করে সক্রিয় করুন (আবার ট্যাপে বন্ধ)। " +
                "সক্রিয় স্কিলের নির্দেশনা প্রতিটা প্রশ্নের সাথে যাবে। লম্বা চাপ দিলে বদলান বা মুছুন।"
            textSize = 13f
            setTextColor(0xFFBBBBBB.toInt())
        })
        root.addView(Button(this).apply {
            text = "+ নতুন স্কিল"
            setOnClickListener { editSkill(-1) }
        })

        adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, ArrayList()) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
                super.getView(position, convertView, parent).also { (it as TextView).setTextColor(Color.WHITE) }
        }
        val listView = ListView(this)
        listView.adapter = adapter
        listView.setOnItemClickListener { _, _, pos, _ -> toggleActive(pos) }
        listView.setOnItemLongClickListener { _, _, pos, _ -> pick(pos); true }
        root.addView(listView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)
        refresh()
    }

    private fun refresh() {
        adapter.clear()
        val active = Prefs.activeSkill(this)
        Prefs.skills(this).forEachIndexed { i, s ->
            adapter.add((if (i == active) "● " else "○ ") + s.name)
        }
    }

    private fun toggleActive(pos: Int) {
        val cur = Prefs.activeSkill(this)
        Prefs.setActiveSkill(this, if (cur == pos) -1 else pos)
        refresh()
    }

    private fun pick(pos: Int) {
        AlertDialog.Builder(this)
            .setItems(arrayOf("সম্পাদনা", "মুছুন")) { _, which ->
                if (which == 0) {
                    editSkill(pos)
                } else {
                    val list = Prefs.skills(this)
                    val active = Prefs.activeSkill(this)
                    if (pos in list.indices) list.removeAt(pos)
                    Prefs.saveSkills(this, list)
                    val newActive = when {
                        active == pos -> -1
                        active > pos -> active - 1
                        else -> active
                    }
                    Prefs.setActiveSkill(this, newActive)
                    refresh()
                }
            }
            .show()
    }

    private fun editSkill(idx: Int) {
        val old = Prefs.skills(this).getOrNull(idx)
        val nameBox = EditText(this).apply {
            hint = "নাম (যেমন: অনুবাদক)"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF1E1E1E.toInt())
            setPadding(dp(10), dp(10), dp(10), dp(10))
            setText(old?.name ?: "")
        }
        val textBox = EditText(this).apply {
            hint = "নির্দেশনা (যেমন: সব উত্তর সহজ বাংলায় দাও)"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF1E1E1E.toInt())
            setPadding(dp(10), dp(10), dp(10), dp(10))
            setText(old?.text ?: "")
            minLines = 4
            gravity = Gravity.TOP
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), 0)
            addView(nameBox)
            addView(textBox)
        }
        AlertDialog.Builder(this)
            .setTitle(if (old == null) "নতুন স্কিল" else "স্কিল সম্পাদনা")
            .setView(form)
            .setPositiveButton("সেভ") { _, _ ->
                val n = nameBox.text.toString().trim()
                val t = textBox.text.toString().trim()
                if (n.isEmpty() || t.isEmpty()) {
                    Toast.makeText(this, "নাম ও নির্দেশনা দুটোই লিখুন", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val list = Prefs.skills(this)
                if (idx in list.indices) list[idx] = Skill(n, t) else list.add(Skill(n, t))
                Prefs.saveSkills(this, list)
                refresh()
            }
            .setNegativeButton("বাতিল", null)
            .show()
    }
}
