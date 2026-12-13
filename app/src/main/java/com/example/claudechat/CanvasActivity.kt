package com.example.claudechat

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout

/** Interactive drawing pad: draw, undo, clear, pick a colour. */
class CanvasActivity : BaseActivity() {

    private class Stroke(val path: Path, val paint: Paint)

    private class DrawView(c: Context) : View(c) {
        private val strokes = ArrayList<Stroke>()
        private var current: Path? = null
        var color: Int = Color.BLACK

        init {
            setBackgroundColor(Color.WHITE)
        }

        override fun onDraw(canvas: Canvas) {
            for (s in strokes) canvas.drawPath(s.path, s.paint)
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val path = Path().apply { moveTo(e.x, e.y) }
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 8f
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    paint.color = color
                    current = path
                    strokes.add(Stroke(path, paint))
                }
                MotionEvent.ACTION_MOVE -> current?.lineTo(e.x, e.y)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> current = null
            }
            invalidate()
            return true
        }

        fun undo() {
            if (strokes.isNotEmpty()) strokes.removeAt(strokes.size - 1)
            invalidate()
        }

        fun clear() {
            strokes.clear()
            invalidate()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val draw = DrawView(this)

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(0xFF222222.toInt())
        }
        bar.addView(Button(this).apply { text = "↶"; setOnClickListener { draw.undo() } })
        bar.addView(Button(this).apply { text = "মুছুন"; setOnClickListener { draw.clear() } })
        listOf(0xFF000000, 0xFFE53935, 0xFF1E88E5, 0xFF2E7D32, 0xFFFB8C00).forEach { col ->
            val c = col.toInt()
            bar.addView(View(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(32), dp(32)).apply { setMargins(dp(6), 0, dp(6), 0) }
                background = oval(c)
                setOnClickListener { draw.color = c }
            })
        }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(draw, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        })
    }
}
