package com.jondude1.rimplayer.pilot

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.jondude1.rimplayer.R
import com.jondude1.rimplayer.brain.Guide
import com.jondude1.rimplayer.brain.HermesBrain
import com.jondude1.rimplayer.data.Prefs
import com.jondude1.rimplayer.game.GameStatus
import com.jondude1.rimplayer.game.RimApi
import com.jondude1.rimplayer.net.UrlHttp
import com.jondude1.rimplayer.overlay.Panel
import com.jondude1.rimplayer.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Keeps watch for RimWorld in RimDroid and, while a colony is loaded and Jon hasn't paused,
 * gives Hermes a turn every few seconds. Runs as a foreground service so it keeps going
 * while RimDroid is on screen.
 */
class PilotService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var loop: Job? = null
    private var panel: Panel? = null

    private val game = RimApi(UrlHttp) { Prefs.gameUrl }
    private val pilot by lazy {
        val guide = Guide.load(applicationContext)
        Pilot(game, HermesBrain(UrlHttp, guide) { Prefs.hermes() }, guide)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { stopEverything(); return START_NOT_STICKY }
            ACTION_PAUSE -> Live.setPlaying(false)
            ACTION_RESUME, ACTION_PLAY -> Live.setPlaying(true)
        }
        goForeground()
        if (loop?.isActive != true) loop = scope.launch { run() }
        scope.launch { refreshNotification() }
        return START_STICKY
    }

    private fun goForeground() {
        val n = notification(textFor(Live.status.value))
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTE_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTE_ID, n)
        }
    }

    private suspend fun run() {
        var nextTurn = 0L
        var failures = 0
        var lastStatus: Status? = null
        while (scope.isActive) {
            val gs = withContext(Dispatchers.IO) { game.status() }
            Live.setGameOpen(gs !is GameStatus.NotRunning)
            showPanel(gs !is GameStatus.NotRunning)
            val now = System.currentTimeMillis()
            val status: Status = when (gs) {
                GameStatus.NotRunning -> Status.Waiting("Waiting for RimWorld in RimDroid")
                GameStatus.NoColony -> Status.Waiting("Load a colony and Hermes takes over")
                is GameStatus.Colony -> when {
                    !Live.playing.value -> Status.Paused
                    now >= nextTurn -> {
                        Live.setStatus(Status.Thinking)
                        refreshNotification()
                        val opts = Pilot.Options(Prefs.goals, Prefs.announceInGame, Prefs.allowCamera)
                        try {
                            val entry = withContext(Dispatchers.IO) { pilot.turn(gs.mapId, opts) }
                            Live.add(entry)
                            failures = 0
                            nextTurn = System.currentTimeMillis() + Prefs.turnSeconds * 1000L
                            Status.Playing(nextTurn)
                        } catch (e: IOException) {
                            failures++
                            val wait = (Prefs.turnSeconds * 1000L shl minOf(failures, 3)).coerceAtMost(5 * 60_000L)
                            nextTurn = System.currentTimeMillis() + wait
                            val msg = e.message ?: "Couldn't reach Hermes"
                            Live.add(LogEntry(System.currentTimeMillis(), "", emptyList(), msg))
                            Status.Problem(msg, nextTurn)
                        }
                    }
                    else -> Live.status.value.let { if (it is Status.Playing || it is Status.Problem) it else Status.Playing(nextTurn) }
                }
            }
            Live.setStatus(status)
            if (status != lastStatus) { refreshNotification(); lastStatus = status }
            delay(if (gs is GameStatus.NotRunning) 5_000 else 2_000)
        }
    }

    private fun showPanel(gameOpen: Boolean) {
        val want = gameOpen && Prefs.showPanel && Settings.canDrawOverlays(this)
        if (want && panel == null) panel = Panel(this, scope).also { it.show() }
        if (!want && panel != null) { panel?.hide(); panel = null }
    }

    private fun stopEverything() {
        loop?.cancel()
        panel?.hide()
        panel = null
        Live.setStatus(Status.Off)
        Live.setGameOpen(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        panel?.hide()
        panel = null
        scope.cancel()
        if (Live.status.value !is Status.Off) Live.setStatus(Status.Off)
        super.onDestroy()
    }

    private fun refreshNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTE_ID, notification(textFor(Live.status.value)))
    }

    private fun notification(text: String): Notification {
        ensureChannel(this)
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val toggle = if (Live.playing.value) action(ACTION_PAUSE, "Pause", 1) else action(ACTION_RESUME, "Play", 2)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, if (Live.playing.value) "Pause Hermes" else "Let Hermes play", toggle)
            .addAction(0, "Stop", action(ACTION_STOP, "Stop", 3))
            .build()
    }

    private fun action(act: String, @Suppress("UNUSED_PARAMETER") label: String, code: Int): PendingIntent =
        PendingIntent.getService(this, code, Intent(this, PilotService::class.java).setAction(act),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    companion object {
        const val ACTION_PLAY = "com.jondude1.rimplayer.PLAY"
        const val ACTION_PAUSE = "com.jondude1.rimplayer.PAUSE"
        const val ACTION_RESUME = "com.jondude1.rimplayer.RESUME"
        const val ACTION_STOP = "com.jondude1.rimplayer.STOP"
        private const val CHANNEL = "pilot"
        private const val NOTE_ID = 7

        fun send(context: Context, action: String) {
            val i = Intent(context, PilotService::class.java).setAction(action)
            if (action == ACTION_STOP) context.startService(i) else ContextCompat.startForegroundService(context, i)
        }

        fun ensureChannel(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(NotificationChannel(CHANNEL, "Hermes playing", NotificationManager.IMPORTANCE_LOW))
            }
        }

        fun textFor(s: Status): String = when (s) {
            Status.Off -> "Off"
            is Status.Waiting -> s.text
            Status.Paused -> "Paused. Hermes is watching but not playing"
            Status.Thinking -> "Hermes is thinking"
            is Status.Playing -> "Hermes is playing"
            is Status.Problem -> s.text
        }
    }
}
