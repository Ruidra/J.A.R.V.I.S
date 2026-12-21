package com.example.service

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.FocusGuardState
import com.example.domain.JarvisAutomationBridge
import com.example.domain.JarvisRuntimeCore
import com.example.ui.components.JarvisState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs

class JarvisBackgroundService : Service() {

    companion object {
        const val CHANNEL_ID = "jarvis_always_on_channel"
        const val NOTIFICATION_ID = 8501

        const val ACTION_START_ORB = "ACTION_START_ORB"
        const val ACTION_HIDE_ORB = "ACTION_HIDE_ORB"
        const val ACTION_LISTEN_NOW = "ACTION_LISTEN_NOW"
        const val ACTION_TOGGLE_FOCUS = "ACTION_TOGGLE_FOCUS"
        const val ACTION_STOP_SERVICE = "ACTION_STOP_SERVICE"

        private const val PREFS_NAME = "jarvis_background_prefs"
        private const val KEY_ORB_X = "orb_pos_x"
        private const val KEY_ORB_Y = "orb_pos_y"

        fun start(context: Context, showOrb: Boolean = true) {
            val intent = Intent(context, JarvisBackgroundService::class.java).apply {
                action = if (showOrb) ACTION_START_ORB else ACTION_HIDE_ORB
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, JarvisBackgroundService::class.java))
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var runtimeCore: JarvisRuntimeCore
    private lateinit var windowManager: WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var overlayRoot: LinearLayout? = null
    private var orbView: FrameLayout? = null
    private var orbCoreLabel: TextView? = null
    private var orbBgDrawable: GradientDrawable? = null
    private var sideColumn: LinearLayout? = null
    private var statusBubble: LinearLayout? = null
    private var statusTitleText: TextView? = null
    private var statusDetailText: TextView? = null
    private var quickMenuBar: LinearLayout? = null
    private var pulseAnimator: ObjectAnimator? = null
    private var snapAnimator: ValueAnimator? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var isAnchoredRight: Boolean = false

    private var hideBubbleRunnable: Runnable? = null

    override fun onCreate() {
        super.onCreate()
        runtimeCore = JarvisRuntimeCore.getInstance(applicationContext)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        createNotificationChannel()
        startForegroundSafely()

        observeRuntimeState()
        observeVoiceVolume()
    }

    private fun startForegroundSafely() {
        val notification = buildNotification("J.A.R.V.I.S. Active", "One-click floating orb ready • বাংলা + EN")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SERVICE -> {
                removeFloatingOverlay()
                JarvisAutomationBridge.setBackgroundServiceState(running = false, floatingOrbVisible = false)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_HIDE_ORB -> {
                removeFloatingOverlay()
                JarvisAutomationBridge.setBackgroundServiceState(running = true, floatingOrbVisible = false)
            }
            ACTION_LISTEN_NOW -> {
                showFloatingOverlayIfPermitted()
                triggerOneClickListen()
            }
            ACTION_TOGGLE_FOCUS -> {
                val fg = runtimeCore.focusGuardManager
                if (fg.state.value.isActive) {
                    fg.stopFocusSession()
                } else {
                    fg.startFocusSession(25)
                }
            }
            else -> {
                showFloatingOverlayIfPermitted()
            }
        }
        return START_STICKY
    }

    private fun observeRuntimeState() {
        serviceScope.launch {
            combine(
                runtimeCore.jarvisState,
                runtimeCore.latestResponse,
                runtimeCore.voiceEngine.partialSpeech,
                runtimeCore.focusGuardManager.state
            ) { state, response, partial, focusState ->
                QuadState(state, response, partial, focusState)
            }.collect { (state, response, partial, focusState) ->
                updateOrbVisuals(state, focusState.isActive)

                if (state == JarvisState.LISTENING) {
                    val liveText = if (partial.isNotBlank()) partial else "শুনছি... বলো বস!"
                    showStatusBubble("🎙️ J.A.R.V.I.S. Listening", liveText, autoHideMs = 0L)
                } else if (state == JarvisState.PROCESSING) {
                    showStatusBubble("⚡ প্রসেসিং...", response.take(80), autoHideMs = 0L)
                } else if (state == JarvisState.SPEAKING && response.isNotBlank()) {
                    showStatusBubble("💖 J.A.R.V.I.S.", response, autoHideMs = 5500L)
                }

                val notifTitle = if (focusState.isActive) {
                    val m = focusState.remainingSeconds / 60
                    val s = focusState.remainingSeconds % 60
                    "🛡️ Focus Guard Active (%02d:%02d)".format(m, s)
                } else {
                    "J.A.R.V.I.S. • ${runtimeCore.voiceEngine.appLanguage.value.shortBadge}"
                }
                val notifBody = when (state) {
                    JarvisState.LISTENING -> "🎙️ Listening to your voice..."
                    JarvisState.PROCESSING -> "⚡ Executing command..."
                    else -> response.take(65)
                }
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIFICATION_ID, buildNotification(notifTitle, notifBody))
            }
        }
    }

    private fun observeVoiceVolume() {
        serviceScope.launch {
            runtimeCore.voiceEngine.audioVolumeLevel.collect { rms ->
                val orb = orbView ?: return@collect
                if (runtimeCore.jarvisState.value == JarvisState.LISTENING) {
                    val scale = 1.0f + (rms.coerceIn(0f, 1f) * 0.24f)
                    orb.scaleX = scale
                    orb.scaleY = scale
                }
            }
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    @SuppressLint("ClickableViewAccessibility")
    private fun showFloatingOverlayIfPermitted() {
        if (!Settings.canDrawOverlays(this)) {
            JarvisAutomationBridge.setBackgroundServiceState(running = true, floatingOrbVisible = false)
            return
        }
        if (overlayRoot != null) {
            JarvisAutomationBridge.setBackgroundServiceState(running = true, floatingOrbVisible = true)
            return
        }

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val screenWidth = resources.displayMetrics.widthPixels
        val screenHeight = resources.displayMetrics.heightPixels
        val orbSize = dp(58)
        val margin = dp(12)

        val savedX = prefs.getInt(KEY_ORB_X, margin)
        val savedY = prefs.getInt(KEY_ORB_Y, dp(220)).coerceIn(dp(48), (screenHeight - orbSize - dp(80)).coerceAtLeast(dp(60)))
        isAnchoredRight = savedX > (screenWidth / 2)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = if (isAnchoredRight) (screenWidth - orbSize - margin).coerceAtLeast(0) else margin
            y = savedY
        }
        overlayParams = params

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        // 1. Floating Arc Reactor Action Button (58dp)
        val drawable = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#FF00E5FF"), Color.parseColor("#FFFF2E93"))
        ).apply {
            shape = GradientDrawable.OVAL
            setStroke(dp(2), Color.WHITE)
        }
        orbBgDrawable = drawable

        val label = TextView(this).apply {
            text = "J"
            setTextColor(Color.WHITE)
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        orbCoreLabel = label

        val orb = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(orbSize, orbSize)
            background = drawable
            elevation = dp(10).toFloat()
            contentDescription = "J.A.R.V.I.S. Floating Voice Action Button"
            addView(
                label,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
        }
        orbView = orb

        // 2. Status & Quick Controls Container
        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), 0, dp(8), 0)
        }
        sideColumn = side

        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EE090E1B"))
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.parseColor("#FF00E5FF"))
            }
            setPadding(dp(12), dp(8), dp(12), dp(8))
            layoutParams = LinearLayout.LayoutParams(dp(220), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val titleTv = TextView(this).apply {
            setTextColor(Color.parseColor("#FF00E5FF"))
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
        }
        val detailTv = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 12f
            maxLines = 3
            ellipsize = TextUtils.TruncateAt.END
        }
        bubble.addView(titleTv)
        bubble.addView(detailTv)
        statusBubble = bubble
        statusTitleText = titleTv
        statusDetailText = detailTv

        // 3. Expandable Quick Mini Bar (shown on long press)
        val menuBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            visibility = View.GONE
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EE0F172A"))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.parseColor("#FFFF2E93"))
            }
            setPadding(dp(8), dp(6), dp(8), dp(6))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(4)
            }
        }

        fun addMiniBtn(emoji: String, contentDesc: String, onClick: () -> Unit) {
            val btn = TextView(this).apply {
                text = emoji
                contentDescription = contentDesc
                textSize = 15f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(6), dp(8), dp(6))
                setOnClickListener {
                    onClick()
                    menuBar.visibility = View.GONE
                }
            }
            menuBar.addView(btn)
        }

        addMiniBtn("বাং", "Switch Language") {
            val next = runtimeCore.voiceEngine.cycleLanguage()
            showStatusBubble("🌐 Language", next.displayName, 2500L)
        }
        addMiniBtn("🛡️", "Toggle Focus Guard") {
            val fg = runtimeCore.focusGuardManager
            if (fg.state.value.isActive) {
                val stopped = fg.stopFocusSession()
                showStatusBubble("🛡️ Focus Guard", if (stopped) "Stopped" else "Strict Mode Locked", 2500L)
            } else {
                fg.startFocusSession(25)
                showStatusBubble("🛡️ Focus Guard", "25m Focus Active!", 2500L)
            }
        }
        addMiniBtn("🔦", "Toggle Flashlight") {
            val res = runtimeCore.controller.toggleFlashlight(null)
            showStatusBubble("🔦 Flashlight", res, 2000L)
        }
        addMiniBtn("🔇", "Mute Sound") {
            runtimeCore.controller.setVolume(0)
            showStatusBubble("🔇 Volume", "Sound Muted", 2000L)
        }
        addMiniBtn("📝", "Quick Note") {
            runtimeCore.controller.saveTacticalNote("Quick floating note at ${java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(java.util.Date())}")
            showStatusBubble("📝 Quick Note", "Saved to tactical logs!", 2500L)
        }
        addMiniBtn("📞", "Call Assistant") {
            runtimeCore.contactController.placeCall("Assistant", runtimeCore.voiceEngine.isBanglaPreferred())
            showStatusBubble("📞 Call", "Placing emergency call", 2500L)
        }
        addMiniBtn("🏠", "Go Home") {
            JarvisAutomationBridge.humanController?.performGlobalHome()
        }
        addMiniBtn("◀️", "Go Back") {
            JarvisAutomationBridge.humanController?.performGlobalBack()
        }
        addMiniBtn("📱", "Open J.A.R.V.I.S.") {
            val openApp = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(openApp)
        }
        addMiniBtn("✕", "Hide Floating Button") {
            removeFloatingOverlay()
            JarvisAutomationBridge.setBackgroundServiceState(running = true, floatingOrbVisible = false)
        }

        quickMenuBar = menuBar
        side.addView(bubble)
        side.addView(menuBar)

        layoutOverlayOrder(root, orb, side, isAnchoredRight)

        // Touch handling: Smooth Drag + Edge Snap, Single Click (Listen!), Long Press (Quick Menu!)
        var initialX = 0
        var initialY = 0
        var touchStartX = 0f
        var touchStartY = 0f
        var isDragging = false
        var longPressTriggered = false
        val longPressRunnable = Runnable {
            if (!isDragging) {
                longPressTriggered = true
                orb.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                menuBar.visibility = if (menuBar.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }
        }

        orb.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    snapAnimator?.cancel()
                    initialX = params.x
                    initialY = params.y
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    isDragging = false
                    longPressTriggered = false
                    mainHandler.postDelayed(longPressRunnable, 480L)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchStartX).toInt()
                    val dy = (event.rawY - touchStartY).toInt()
                    if (abs(dx) > 12 || abs(dy) > 12) {
                        isDragging = true
                        mainHandler.removeCallbacks(longPressRunnable)
                        val curWidth = resources.displayMetrics.widthPixels
                        val curHeight = resources.displayMetrics.heightPixels
                        params.x = (initialX + dx).coerceIn(0, (curWidth - orbSize).coerceAtLeast(0))
                        params.y = (initialY + dy).coerceIn(dp(24), (curHeight - orbSize - dp(48)).coerceAtLeast(dp(48)))
                        try {
                            windowManager.updateViewLayout(root, params)
                        } catch (_: Exception) {}
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    mainHandler.removeCallbacks(longPressRunnable)
                    if (isDragging) {
                        snapOrbToNearestEdge(root, orb, side, params, orbSize, margin, prefs)
                    } else if (!longPressTriggered && event.action == MotionEvent.ACTION_UP) {
                        orb.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        triggerOneClickListen()
                    }
                    true
                }
                else -> false
            }
        }

        try {
            windowManager.addView(root, params)
            overlayRoot = root
            JarvisAutomationBridge.setBackgroundServiceState(running = true, floatingOrbVisible = true)
            startPulseAnimation()
        } catch (_: Exception) {
            JarvisAutomationBridge.setBackgroundServiceState(running = true, floatingOrbVisible = false)
        }
    }

    private fun layoutOverlayOrder(
        root: LinearLayout,
        orb: FrameLayout,
        side: LinearLayout,
        anchorRight: Boolean
    ) {
        root.removeAllViews()
        if (anchorRight) {
            root.addView(side)
            root.addView(orb)
        } else {
            root.addView(orb)
            root.addView(side)
        }
    }

    private fun snapOrbToNearestEdge(
        root: LinearLayout,
        orb: FrameLayout,
        side: LinearLayout,
        params: WindowManager.LayoutParams,
        orbSize: Int,
        margin: Int,
        prefs: android.content.SharedPreferences
    ) {
        val screenWidth = resources.displayMetrics.widthPixels
        val center = params.x + orbSize / 2
        val snapRight = center > screenWidth / 2
        val targetX = if (snapRight) (screenWidth - orbSize - margin).coerceAtLeast(0) else margin

        if (snapRight != isAnchoredRight) {
            isAnchoredRight = snapRight
            layoutOverlayOrder(root, orb, side, snapRight)
        }

        prefs.edit()
            .putInt(KEY_ORB_X, targetX)
            .putInt(KEY_ORB_Y, params.y)
            .apply()

        snapAnimator?.cancel()
        snapAnimator = ValueAnimator.ofInt(params.x, targetX).apply {
            duration = 220L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                params.x = anim.animatedValue as Int
                try {
                    windowManager.updateViewLayout(root, params)
                } catch (_: Exception) {}
            }
            start()
        }
    }

    private fun triggerOneClickListen() {
        quickMenuBar?.visibility = View.GONE
        val hasAudioPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasAudioPermission) {
            showStatusBubble(
                "🎙️ Microphone Permission",
                "মাইক্রোফোন পারমিশন দিন — অ্যাপ খুলছি!",
                autoHideMs = 3500L
            )
            val openApp = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(openApp)
            return
        }

        runtimeCore.toggleListening()
    }

    private fun showStatusBubble(title: String, message: String, autoHideMs: Long) {
        mainHandler.post {
            hideBubbleRunnable?.let { mainHandler.removeCallbacks(it) }
            statusTitleText?.text = title
            statusDetailText?.text = message
            statusBubble?.visibility = View.VISIBLE
            if (autoHideMs > 0L) {
                val r = Runnable {
                    statusBubble?.visibility = View.GONE
                }
                hideBubbleRunnable = r
                mainHandler.postDelayed(r, autoHideMs)
            }
        }
    }

    private fun updateOrbVisuals(state: JarvisState, focusActive: Boolean) {
        mainHandler.post {
            val colors = when (state) {
                JarvisState.LISTENING -> intArrayOf(Color.parseColor("#FFFFD700"), Color.parseColor("#FFFF2E93"))
                JarvisState.PROCESSING -> intArrayOf(Color.parseColor("#FF7C4DFF"), Color.parseColor("#FF00E5FF"))
                JarvisState.SPEAKING -> intArrayOf(Color.parseColor("#FF00E676"), Color.parseColor("#FF00E5FF"))
                JarvisState.IDLE -> if (focusActive) {
                    intArrayOf(Color.parseColor("#FF10B981"), Color.parseColor("#FF00B0FF"))
                } else {
                    intArrayOf(Color.parseColor("#FF00E5FF"), Color.parseColor("#FFFF2E93"))
                }
            }
            orbBgDrawable?.colors = colors
            orbCoreLabel?.text = when (state) {
                JarvisState.LISTENING -> "🎙️"
                JarvisState.PROCESSING -> "⚡"
                JarvisState.SPEAKING -> "💖"
                JarvisState.IDLE -> if (focusActive) "🛡️" else "J"
            }
            if (state != JarvisState.LISTENING) {
                orbView?.scaleX = 1f
                orbView?.scaleY = 1f
            }
        }
    }

    private fun startPulseAnimation() {
        val target = orbView ?: return
        pulseAnimator?.cancel()
        val scaleX = PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.07f)
        val scaleY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.07f)
        pulseAnimator = ObjectAnimator.ofPropertyValuesHolder(target, scaleX, scaleY).apply {
            duration = 950L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }
    }

    private fun removeFloatingOverlay() {
        snapAnimator?.cancel()
        snapAnimator = null
        pulseAnimator?.cancel()
        pulseAnimator = null
        overlayRoot?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {}
        }
        overlayRoot = null
        orbView = null
        sideColumn = null
        statusBubble = null
        quickMenuBar = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.background_service_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Persistent background neural core & one-click floating orb"
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(title: String, body: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val listenIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, JarvisBackgroundService::class.java).apply { action = ACTION_LISTEN_NOW },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val focusIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, JarvisBackgroundService::class.java).apply { action = ACTION_TOGGLE_FOCUS },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            3,
            Intent(this, JarvisBackgroundService::class.java).apply { action = ACTION_STOP_SERVICE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, "Listen", listenIntent)
            .addAction(0, "Focus 25m", focusIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        removeFloatingOverlay()
        JarvisAutomationBridge.setBackgroundServiceState(running = false, floatingOrbVisible = false)
        serviceScope.cancel()
        super.onDestroy()
    }
}

private data class QuadState(
    val jarvisState: JarvisState,
    val response: String,
    val partial: String,
    val focusState: FocusGuardState
)
