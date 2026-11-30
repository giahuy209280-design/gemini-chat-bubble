package io.github.geminichatbubble.bubble

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.geminichatbubble.MainActivity
import io.github.geminichatbubble.R
import io.github.geminichatbubble.data.ApiKeyStore
import io.github.geminichatbubble.data.GeminiClient
import io.github.geminichatbubble.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Foreground service hosting the floating Gemini bubble, bottom drag-to-dismiss target,
 * and focusable mini chat overlay card.
 */
class BubbleService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var windowManager: WindowManager
    private var floatingBubble: FloatingBubble? = null
    private var dismissZone: DismissZone? = null
    private var miniChatWindow: MiniChatWindow? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForegroundWithType()

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        val apiKeyStore = ApiKeyStore(applicationContext)
        val settingsStore = SettingsStore(applicationContext)
        val geminiClient = GeminiClient()

        val dismiss = DismissZone(this, windowManager)
        dismissZone = dismiss

        lateinit var bubble: FloatingBubble
        val chat = MiniChatWindow(
            context = this,
            windowManager = windowManager,
            serviceScope = serviceScope,
            apiKeyStore = apiKeyStore,
            settingsStore = settingsStore,
            geminiClient = geminiClient,
            onVisibilityChanged = { visible ->
                bubble.setFadeSuspended(visible)
            }
        )
        miniChatWindow = chat

        bubble = FloatingBubble(
            context = this,
            windowManager = windowManager,
            settingsStore = settingsStore,
            onTap = { chat.toggle() },
            onDragStart = {
                chat.hide()
                dismiss.show()
            },
            onDragMove = { _ ->
                val inside = dismiss.isBubbleInside(bubble.centerOnScreen())
                dismiss.setHighlighted(inside, bubble.view)
            },
            onDragEnd = {
                val inside = dismiss.isBubbleInside(bubble.centerOnScreen())
                if (inside) {
                    val target = dismiss.targetCenterOnScreen()
                    bubble.animateIntoTarget(target.x, target.y) {
                        dismiss.hide()
                        stopSelf()
                    }
                } else {
                    dismiss.hide()
                    bubble.snapToEdge()
                }
            }
        )
        floatingBubble = bubble
        bubble.attach()
        running.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopSelf()
            ACTION_OPEN_CHAT -> miniChatWindow?.show()
        }
        return START_NOT_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        miniChatWindow?.hide()
        floatingBubble?.onConfigurationChanged()
    }

    override fun onDestroy() {
        super.onDestroy()
        miniChatWindow?.destroy()
        dismissZone?.hide()
        floatingBubble?.remove()
        serviceScope.cancel()
        running.value = false
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundWithType() {
        val notification = buildNotification()
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val openChatIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, BubbleService::class.java).apply { action = ACTION_OPEN_CHAT },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, BubbleService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bubble)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.notification_action_open_chat), openChatIntent)
            .addAction(0, getString(R.string.notification_action_stop), stopIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_STOP = "io.github.geminichatbubble.ACTION_STOP"
        const val ACTION_OPEN_CHAT = "io.github.geminichatbubble.ACTION_OPEN_CHAT"
        val running = MutableStateFlow(false)

        private const val CHANNEL_ID = "gemini_bubble_service"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, BubbleService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, BubbleService::class.java))
        }
    }
}
