package io.github.vicariusagent.pollux.floating

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import io.github.vicariusagent.pollux.model.RemoteCommand
import io.github.vicariusagent.pollux.remote.RemoteRuntime
import io.github.vicariusagent.pollux.remote.TvConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray

/** User-started always-on-top mini remote. It shares the process-wide TV connection. */
class FloatingRemoteService : Service() {
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(serviceJob + Dispatchers.Default)
    private lateinit var windowManager: WindowManager
    private var overlay: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var expanded = true
    private var statusText: TextView? = null
    private val remoteButtons = mutableListOf<Button>()
    private var connectionObserver: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        startAsForegroundService()
        showOverlay()
        observeConnection()
        return START_STICKY
    }

    private fun startAsForegroundService() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Floating Remote", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val stopIntent = Intent(this, FloatingRemoteService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(
            this, 0, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Pollux Floating Remote")
            .setContentText("Your TV remote is available above other apps.")
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(
                    android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
                    "Stop",
                    stopPending
                ).build()
            )
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun showOverlay() {
        if (overlay != null) return
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            dp(264),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = dp(14)
        }
        layoutParams = params
        rebuildOverlay()
    }

    private fun rebuildOverlay() {
        overlay?.let { runCatching { windowManager.removeView(it) } }
        remoteButtons.clear()
        statusText = null
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.rgb(38, 42, 51))
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), Color.rgb(83, 91, 108))
            }
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "Pollux"
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        header.addView(title, LinearLayout.LayoutParams(0, dp(44), 1f))
        val collapse = smallButton(if (expanded) "−" else "+") {
            expanded = !expanded
            rebuildOverlay()
        }
        val close = smallButton("×") { stopSelf() }
        header.addView(collapse, LinearLayout.LayoutParams(dp(42), dp(42)))
        header.addView(close, LinearLayout.LayoutParams(dp(42), dp(42)))
        panel.addView(header)
        attachDragHandle(title)
        statusText = TextView(this).apply {
            text = "Checking TV connection…"
            setTextColor(Color.LTGRAY)
            textSize = 11f
            setPadding(dp(8), dp(2), dp(8), dp(8))
        }
        panel.addView(statusText)

        if (expanded) {
            panel.addView(remoteRow(button("↑", onClick = { send(RemoteCommand.UP) })))
            panel.addView(remoteRow(
                button("←", onClick = { send(RemoteCommand.LEFT) }),
                button("OK", onClick = { send(RemoteCommand.SELECT) }),
                button("→", onClick = { send(RemoteCommand.RIGHT) })
            ))
            panel.addView(remoteRow(button("↓", onClick = { send(RemoteCommand.DOWN) })))
            panel.addView(remoteRow(
                button("Back", onClick = { send(RemoteCommand.BACK) }),
                button("Home", onClick = { send(RemoteCommand.HOME) })
            ))
            panel.addView(remoteRow(
                button("Vol −", onClick = { send(RemoteCommand.VOLUME_DOWN) }),
                button("Vol +", onClick = { send(RemoteCommand.VOLUME_UP) }),
                button("Mute", onClick = { send(RemoteCommand.MUTE) })
            ))
            val shortcuts = loadShortcutButtons()
            if (shortcuts.isNotEmpty()) {
                val heading = TextView(this).apply {
                    text = "Shortcuts"
                    setTextColor(Color.LTGRAY)
                    textSize = 11f
                    setPadding(dp(8), dp(8), dp(8), dp(2))
                }
                panel.addView(heading)
                shortcuts.chunked(3).forEach { row ->
                    panel.addView(remoteRow(*row.toTypedArray()))
                }
            }
        } else {
            val hint = TextView(this).apply {
                text = "Tap + to expand"
                setTextColor(Color.LTGRAY)
                textSize = 12f
                setPadding(dp(8), dp(6), dp(8), dp(4))
            }
            panel.addView(hint)
        }

        overlay = panel
        try {
            if (layoutParams == null) {
                layoutParams = WindowManager.LayoutParams(
                    dp(264), WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                ).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL; x = dp(14) }
            }
            val params = layoutParams ?: return
            windowManager.addView(panel, params)
            renderConnectionState(RemoteRuntime.get(applicationContext).connectionState.value)
        } catch (_: Exception) {
            overlay = null
            stopSelf()
        }
    }

    private fun attachDragHandle(handle: View) {
        handle.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f

            override fun onTouch(view: View, event: MotionEvent): Boolean {
                val params = layoutParams ?: return false
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = params.x
                        startY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = startX - (event.rawX - touchX).toInt()
                        params.y = startY + (event.rawY - touchY).toInt()
                        overlay?.let { view -> runCatching { windowManager.updateViewLayout(view, params) } }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        val screenMid = resources.displayMetrics.widthPixels / 2
                        params.gravity = (if (event.rawX < screenMid) Gravity.START else Gravity.END) or Gravity.CENTER_VERTICAL
                        params.x = dp(14)
                        overlay?.let { view -> runCatching { windowManager.updateViewLayout(view, params) } }
                        return true
                    }
                }
                return false
            }
        })
    }

    private fun remoteRow(vararg buttons: Button): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            buttons.forEach { addView(it, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }) }
        }

    private fun loadShortcutButtons(): List<Button> {
        val saved = getSharedPreferences("pollux_remote_layout", MODE_PRIVATE).getString("shortcuts", null)
            ?: return emptyList()
        return runCatching {
            val array = JSONArray(saved)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val label = item.optString("name", "Shortcut")
                val tap = item.optString("tap", "Not assigned")
                val hold = item.optString("hold", "Not assigned")
                Button(this).apply {
                    text = label
                    textSize = 10f
                    minHeight = dp(42)
                    remoteButtons.add(this)
                    setOnClickListener { runShortcut(tap) }
                    setOnLongClickListener { runShortcut(hold); true }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun runShortcut(action: String) {
        val provider = RemoteRuntime.get(applicationContext)
        serviceScope.launch {
            runCatching {
                when (action) {
                    "YouTube" -> provider.launchApp("com.google.android.youtube.tv")
                    "Netflix" -> provider.launchApp("com.netflix.ninja")
                    "Prime Video" -> provider.launchApp("com.amazon.amazonvideo.livingroom")
                    "Home" -> provider.send(RemoteCommand.HOME)
                    "Back" -> provider.send(RemoteCommand.BACK)
                    "Power" -> provider.send(RemoteCommand.POWER)
                    "Play / Pause" -> provider.send(RemoteCommand.PLAY_PAUSE)
                    "Rewind" -> provider.send(RemoteCommand.REWIND)
                    "Fast forward" -> provider.send(RemoteCommand.FAST_FORWARD)
                    "Volume Up" -> provider.send(RemoteCommand.VOLUME_UP)
                    "Volume Down" -> provider.send(RemoteCommand.VOLUME_DOWN)
                    "Mute" -> provider.send(RemoteCommand.MUTE)
                    else -> if (action.startsWith("App:")) provider.launchApp(action.removePrefix("App:"))
                }
            }
        }
    }

    private fun button(
        label: String,
        command: RemoteCommand? = null,
        onClick: (() -> Unit)? = null,
        trackRemote: Boolean = true
    ): Button =
        Button(this).apply {
            text = label
            textSize = 12f
            minHeight = dp(42)
            setPadding(dp(2), 0, dp(2), 0)
            if (trackRemote) remoteButtons.add(this)
            setOnClickListener {
                if (command != null) send(command) else onClick?.invoke()
            }
        }

    private fun smallButton(label: String, action: () -> Unit): Button =
        button(label, onClick = action, trackRemote = false)

    private fun renderConnectionState(state: TvConnectionState) {
        val connected = state is TvConnectionState.Connected
        statusText?.text = when (state) {
            is TvConnectionState.Connected -> "Connected · ${state.device.name}"
            is TvConnectionState.Connecting -> "Connecting to ${state.device.name}…"
            is TvConnectionState.Pairing -> "Pairing with ${state.device.name}"
            is TvConnectionState.Failed -> state.reason
            TvConnectionState.Disconnected -> "Not connected · open Pollux to connect"
            TvConnectionState.Discovering -> "Searching for TVs…"
        }
        remoteButtons.forEach { it.isEnabled = connected }
    }

    private fun observeConnection() {
        connectionObserver?.cancel()
        val provider = RemoteRuntime.get(applicationContext)
        connectionObserver = serviceScope.launch(Dispatchers.Main.immediate) {
            provider.connectionState.collect { state -> renderConnectionState(state) }
        }
    }

    private fun send(command: RemoteCommand) {
        val provider = RemoteRuntime.get(applicationContext)
        serviceScope.launch { runCatching { provider.send(command) } }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        overlay?.let { view -> runCatching { windowManager.removeView(view) } }
        overlay = null
        connectionObserver?.cancel()
        statusText = null
        remoteButtons.clear()
        serviceJob.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object {
        const val ACTION_SHOW = "io.github.vicariusagent.pollux.floating.SHOW"
        const val ACTION_STOP = "io.github.vicariusagent.pollux.floating.STOP"
        private const val CHANNEL_ID = "pollux_floating_remote"
        private const val NOTIFICATION_ID = 4201
    }
}
