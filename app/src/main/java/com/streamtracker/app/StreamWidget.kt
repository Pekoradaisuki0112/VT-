package com.streamtracker.app

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlin.concurrent.thread

class StreamWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        thread {
            try {
                WidgetUpdater.update(context)
            } catch (e: Exception) {
            } finally {
                pending.finish()
            }
        }
    }

    override fun onEnabled(context: Context) {
        MonitorService.start(context)
        try {
            ContextCompat.startForegroundService(
                context, Intent(context, CheckService::class.java).putExtra("mode", "refresh")
            )
        } catch (e: Exception) {
        }
    }
}
