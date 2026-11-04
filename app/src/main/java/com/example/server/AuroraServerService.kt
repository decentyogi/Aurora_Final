package com.example.server

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.storage.StorageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AuroraServerService : Service() {

    companion object {
        const val CHANNEL_ID = "aurora_server_channel"
        const val NOTIFICATION_ID = 4001
        const val ACTION_START = "com.example.aurora.START_SERVER"
        const val ACTION_STOP = "com.example.aurora.STOP_SERVER"

        private val _isRunning = MutableStateFlow(false)
        val isRunning = _isRunning.asStateFlow()

        private val _serverUrl = MutableStateFlow<String?>(null)
        val serverUrl = _serverUrl.asStateFlow()

        var activeServer: AuroraHttpServer? = null
            private set
    }

    private var storageManager: StorageManager? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START

        if (action == ACTION_STOP) {
            stopServer()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        if (action == ACTION_START) {
            startServer()
        }

        return START_STICKY
    }

    private fun startServer() {
        if (activeServer?.isServerRunning() == true) return

        val storage = StorageManager(applicationContext)
        storageManager = storage
        val server = AuroraHttpServer(applicationContext, storage, port = 8080)
        val started = server.start()

        if (started) {
            activeServer = server
            _isRunning.value = true
            val ip = NetworkUtils.getLocalIpAddress(applicationContext)
            val url = "http://$ip:${server.activePort}"
            _serverUrl.value = url

            val notification = buildNotification(url)
            startForeground(NOTIFICATION_ID, notification)
        } else {
            stopSelf()
        }
    }

    private fun stopServer() {
        activeServer?.stop()
        activeServer = null
        _isRunning.value = false
        _serverUrl.value = null
    }

    private fun buildNotification(url: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, AuroraServerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("AURORA Music Server Active")
            .setContentText("Access player at $url")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .setContentIntent(openPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Server", stopPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Aurora Server Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows the active local Wi-Fi music server status"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopServer()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
