package com.streamtracker.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Scheduler.scheduleNext(ctx)
        MonitorService.start(ctx)
        val mode = intent.getStringExtra("mode") ?: "hourly"
        try {
            ContextCompat.startForegroundService(ctx, Intent(ctx, CheckService::class.java).putExtra("mode", mode))
        } catch (e: Exception) {
            Log.e("AlarmReceiver", "start service failed", e)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Scheduler.scheduleNext(ctx)
        MonitorService.start(ctx)
    }
}
