package com.streamtracker.app

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.runBlocking
import kotlin.concurrent.thread

class CheckService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Notifier.ensureChannels(this)
        val n = NotificationCompat.Builder(this, Notifier.CH_WORK)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("正在檢查直播…")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(1, n)
        }

        val mode = intent?.getStringExtra("mode") ?: "hourly"
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "streamtracker:check")
        wl.acquire(3 * 60 * 1000L)

        thread {
            try {
                runBlocking { Checker.checkAll(applicationContext, mode) }
            } catch (e: Throwable) {
                Log.e("CheckService", "check failed", e)
            } finally {
                if (wl.isHeld) wl.release()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }
}
