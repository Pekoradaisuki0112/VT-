package com.streamtracker.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

data class Notif(val title: String, val message: String, val url: String, val icon: String?, val fallbackIcon: String? = null)

object Notifier {
    const val CH_ALERT = "streams"
    const val CH_WORK = "work"
    const val CH_MONITOR = "monitor"

    fun ensureChannels(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_ALERT, "直播通知", NotificationManager.IMPORTANCE_HIGH)
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_WORK, "背景檢查", NotificationManager.IMPORTANCE_LOW)
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_MONITOR, "常駐監控", NotificationManager.IMPORTANCE_LOW)
        )
    }

    @SuppressLint("MissingPermission")
    suspend fun send(ctx: Context, list: List<Notif>) {
        ensureChannels(ctx)
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val bitmaps: List<Bitmap?> = coroutineScope {
            list.map { n ->
                async(Dispatchers.IO) {
                    try {
                        (n.icon?.let { Http.bytes(it) } ?: n.fallbackIcon?.let { Http.bytes(it) })?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                    } catch (e: Exception) {
                        null
                    }
                }
            }.awaitAll()
        }

        val nm = NotificationManagerCompat.from(ctx)
        val base = (System.currentTimeMillis() % 100000000L).toInt()
        list.forEachIndexed { i, n ->
            val id = base + i
            val view = Links.viewIntent(ctx, n.url)
            val pi = PendingIntent.getActivity(ctx, id, view, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val b = NotificationCompat.Builder(ctx, CH_ALERT)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(n.title)
                .setContentText(n.message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(n.message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pi)
            bitmaps[i]?.let { b.setLargeIcon(it) }
            try {
                nm.notify(id, b.build())
            } catch (e: SecurityException) {
            }
        }
    }
}
