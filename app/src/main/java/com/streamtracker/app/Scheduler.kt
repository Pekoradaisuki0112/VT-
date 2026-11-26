package com.streamtracker.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Scheduler {
    private fun minutes(enable10: Boolean) = if (enable10) listOf(5, 15, 25, 35, 45, 55) else listOf(5)

    private fun nextCalendar(enable10: Boolean): Calendar {
        val c = Calendar.getInstance()
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        val allowed = minutes(enable10)
        for (i in 0..70) {
            c.add(Calendar.MINUTE, 1)
            if (allowed.contains(c.get(Calendar.MINUTE))) break
        }
        return c
    }

    /** 顯示在畫面上的「下次通知」時間 */
    fun nextLabel(enable10: Boolean): String =
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(nextCalendar(enable10).timeInMillis))

    fun scheduleNext(ctx: Context) {
        val app = ctx.applicationContext
        val enable10 = Store.settings(app).optBoolean("enable10Min", false)
        val next = nextCalendar(enable10)
        val mode = if (next.get(Calendar.MINUTE) == 5) "hourly" else "tenmin"
        val intent = Intent(app, AlarmReceiver::class.java).putExtra("mode", mode)
        val pi = PendingIntent.getBroadcast(app, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val am = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pi)
        }
    }
}
