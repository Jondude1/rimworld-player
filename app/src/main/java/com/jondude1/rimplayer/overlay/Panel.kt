package com.jondude1.rimplayer.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.jondude1.rimplayer.data.Prefs
import com.jondude1.rimplayer.pilot.Live
import com.jondude1.rimplayer.pilot.LogEntry
import com.jondude1.rimplayer.pilot.PilotService
import com.jondude1.rimplayer.pilot.Status
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * A small see-through panel that floats over RimDroid while the game is open: what Hermes is
 * thinking, its last few moves, and Play/Pause and Stop. Drag it by its title; tap the title
 * to fold it down to one line. It never takes touches away from the game outside itself.
 */
class Panel(private val context: Context, private val scope: CoroutineScope) {

    private val wm = context.getSystemService(WindowManager::class.java)
    private var root: LinearLayout? = null
    private var job: Job? = null
    private var folded = false

    private lateinit var title: TextView
    private lateinit var playBtn: TextView
    private lateinit var thought: TextView
    private lateinit var moves: TextView

    private fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), context.resources.displayMetrics).toInt()

    private val params = WindowManager.LayoutParams(
        dp(280),
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = Prefs.panelX
        y = Prefs.panelY
    }

    fun show() {
        if (root != null) return
        val view = build()
        root = view
        try {
            wm.addView(view, params)
        } catch (e: RuntimeException) {
            root = null
            return
        }
        job = scope.launch {
            combine(Live.status, Live.playing, Live.log) { s, p, l -> Triple(s, p, l) }.collect { (s, p, l) -> render(s, p, l) }
        }
    }

    fun hide() {
        job?.cancel()
        root?.let { runCatching { wm.removeView(it) } }
        root = null
    }

    private fun text(sizeSp: Float, color: Int, bold: Boolean = false) = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun button(label: String, onClick: () -> Unit) = text(14f, Color.WHITE, bold = true).apply {
        text = label
        setPadding(dp(12), dp(6), dp(12), dp(6))
        background = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(0x33FFFFFF) }
        setOnClickListener { onClick() }
        contentDescription = label
    }

    @SuppressLint("ClickableViewAccessibility", "SetTextI18n")
    private fun build(): LinearLayout {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(0xD9141A22.toInt())
                setStroke(dp(1), 0x55E8B04B)
            }
        }
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        title = text(14f, 0xFFE8B04B.toInt(), bold = true).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        playBtn = button("Pause") {
            PilotService.send(context, if (Live.playing.value) PilotService.ACTION_PAUSE else PilotService.ACTION_RESUME)
        }
        val stop = button("Stop") { PilotService.send(context, PilotService.ACTION_STOP) }
        header.addView(title)
        header.addView(playBtn)
        header.addView(View(context), LinearLayout.LayoutParams(dp(6), 1))
        header.addView(stop)

        thought = text(13f, 0xFFEDEFF2.toInt()).apply {
            setPadding(0, dp(8), 0, 0)
            maxLines = 5
            ellipsize = TextUtils.TruncateAt.END
        }
        moves = text(12f, 0xFFB8C2CC.toInt()).apply {
            setPadding(0, dp(6), 0, 0)
            maxLines = 6
            ellipsize = TextUtils.TruncateAt.END
        }
        panel.addView(header)
        panel.addView(thought)
        panel.addView(moves)

        // Drag by the title; a tap without moving folds or unfolds the panel.
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        title.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY; startX = params.x; startY = params.y; true }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (e.rawX - downX).toInt()
                    params.y = startY + (e.rawY - downY).toInt()
                    root?.let { runCatching { wm.updateViewLayout(it, params) } }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (abs(e.rawX - downX) < dp(8) && abs(e.rawY - downY) < dp(8)) {
                        folded = !folded
                        thought.visibility = if (folded) View.GONE else View.VISIBLE
                        moves.visibility = if (folded) View.GONE else View.VISIBLE
                    } else {
                        Prefs.panelX = params.x
                        Prefs.panelY = params.y
                    }
                    true
                }
                else -> false
            }
        }
        return panel
    }

    @SuppressLint("SetTextI18n")
    private fun render(s: Status, playing: Boolean, log: List<LogEntry>) {
        if (root == null) return
        title.text = "Hermes · " + when (s) {
            Status.Thinking -> "thinking…"
            is Status.Playing -> "playing"
            Status.Paused -> "paused"
            is Status.Problem -> "stuck"
            is Status.Waiting -> "waiting"
            Status.Off -> "off"
        }
        playBtn.text = if (playing) "Pause" else "Play"
        playBtn.contentDescription = if (playing) "Pause Hermes" else "Let Hermes play"
        val last = log.firstOrNull()
        thought.text = when {
            s is Status.Waiting -> s.text
            s is Status.Problem -> s.text
            last == null -> "Hermes takes its first look in a moment."
            last.problem != null -> last.problem
            last.thought.isNotBlank() -> last.thought
            else -> "No change this turn."
        }
        moves.text = last?.lines?.take(5)?.joinToString("\n") { (if (it.ok) "✓ " else "✗ ") + it.text }.orEmpty()
        moves.visibility = if (folded || moves.text.isNullOrEmpty()) View.GONE else View.VISIBLE
    }
}
