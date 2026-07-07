package com.lexar.vpn.vpn.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.lexar.vpn.R
import com.lexar.vpn.ui.MainActivity
import com.lexar.vpn.vpn.wireguard.WireGuardProvider
import com.lexar.vpn.vpn.amneziawg.AmneziaWGProvider
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class LexarVpnService : VpnService() {

    @Inject
    lateinit var wireGuardProvider: WireGuardProvider

    @Inject
    lateinit var amneziaWGProvider: AmneziaWGProvider

    private val NOTIFICATION_CHANNEL_ID = "vpn_connection"
    private val NOTIFICATION_ID = 1

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.getStringExtra(EXTRA_ACTION)

        when (action) {
            ACTION_CONNECT -> {
                val configId = intent.getStringExtra(EXTRA_CONFIG_ID) ?: return START_NOT_STICKY
                val config = intent.getStringExtra(EXTRA_CONFIG) ?: return START_NOT_STICKY
                val useAmneziaWG = intent.getBooleanExtra(EXTRA_USE_AMNEZIA_WG, false)

                startForeground(NOTIFICATION_ID, createNotification("Connecting…"))

                // Connection logic handled by providers
                // This service manages the VPN permission and notification
            }
            ACTION_DISCONNECT -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onRevoke() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        super.onRevoke()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                getString(R.string.vpn_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "VPN connection status"
                setShowBadge(false)
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(text: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_CONNECT = "com.lexar.vpn.CONNECT"
        const val ACTION_DISCONNECT = "com.lexar.vpn.DISCONNECT"
        const val EXTRA_CONFIG_ID = "config_id"
        const val EXTRA_CONFIG = "config"
        const val EXTRA_USE_AMNEZIA_WG = "use_amneziawg"

        fun start(context: Context, configId: String, config: String, useAmneziaWG: Boolean) {
            val intent = Intent(context, LexarVpnService::class.java).apply {
                action = ACTION_CONNECT
                putExtra(EXTRA_CONFIG_ID, configId)
                putExtra(EXTRA_CONFIG, config)
                putExtra(EXTRA_USE_AMNEZIA_WG, useAmneziaWG)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, LexarVpnService::class.java).apply {
                action = ACTION_DISCONNECT
            }
            context.startService(intent)
        }
    }
}
