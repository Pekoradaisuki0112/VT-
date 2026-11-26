package com.streamtracker.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Callable
import java.util.concurrent.Executors

object ImageCache {
    private const val SIZE = 96

    private fun circle(src: Bitmap): Bitmap {
        val scaled = Bitmap.createScaledBitmap(src, SIZE, SIZE, true)
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        Canvas(out).drawCircle(SIZE / 2f, SIZE / 2f, SIZE / 2f, paint)
        return out
    }

    fun get(ctx: Context, url: String): Bitmap? {
        val f = File(ctx.cacheDir, "av_" + Integer.toHexString(url.hashCode()) + "_" + url.length + ".png")
        if (f.exists()) {
            BitmapFactory.decodeFile(f.path)?.let { return it }
        }
        val bytes = Http.bytes(url) ?: return null
        val src = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val out = circle(src)
        try {
            FileOutputStream(f).use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } catch (e: Exception) {
        }
        return out
    }
}

object WidgetUpdater {
    private const val SLOTS = 5
    private val keys = listOf("live", "mention", "twitch", "tc", "upcoming", "upcomingMention")

    private class Item(val avatar: String, val url: String)

    private fun arr(d: JSONObject, k: String): List<JSONObject> {
        val a = d.optJSONArray(k) ?: JSONArray()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }
    }

    private fun holodex(list: List<JSONObject>) = list.map {
        Item(
            "https://holodex.net/statics/channelImg/${it.optString("channelId")}/100.png",
            "https://youtu.be/${it.optString("videoId")}"
        )
    }

    private fun rss(list: List<JSONObject>) = list.map {
        Item(it.optString("avatar"), "https://youtu.be/${it.optString("videoId")}")
    }

    private fun load(ctx: Context): Map<String, List<Item>> {
        val d = Store.getString(ctx, "stream_data")?.let { try { JSONObject(it) } catch (e: Exception) { null } } ?: JSONObject()
        return mapOf(
            "live" to holodex(arr(d, "holodex_live")) + rss(arr(d, "youtube_rss_live")),
            "mention" to holodex(arr(d, "holodex_mention")),
            "twitch" to arr(d, "twitch_live").map {
                Item(it.optString("avatar"), "https://twitch.tv/${it.optString("login")}")
            },
            "tc" to arr(d, "tc_live").map {
                Item(it.optString("image"), "https://twitcasting.tv/${it.optString("userId")}")
            },
            "upcoming" to holodex(arr(d, "holodex_upcoming")) + rss(arr(d, "youtube_rss_upcoming")),
            "upcomingMention" to holodex(arr(d, "holodex_upcoming_mention"))
        )
    }

    fun update(ctx: Context) {
        val app = ctx.applicationContext
        val mgr = AppWidgetManager.getInstance(app)
        val ids = mgr.getAppWidgetIds(ComponentName(app, StreamWidget::class.java))
        if (ids.isEmpty()) return

        val rows = load(app)
        val urls = rows.values.flatMap { l -> l.take(SLOTS).map { it.avatar } }.filter { it.isNotEmpty() }.distinct()
        val pool = Executors.newFixedThreadPool(6)
        val futures = urls.associateWith { u -> pool.submit(Callable<Bitmap?> { ImageCache.get(app, u) }) }
        val bmps = futures.mapValues { e -> try { e.value.get() } catch (ex: Exception) { null } }
        pool.shutdown()

        val rv = RemoteViews(app.packageName, R.layout.widget)
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        rv.setOnClickPendingIntent(
            R.id.widget_open,
            PendingIntent.getActivity(app, 1, Intent(app, MainActivity::class.java), flags)
        )

        fun id(name: String) = app.resources.getIdentifier(name, "id", app.packageName)

        val st = Store.settings(app)
        val wr = st.optJSONObject("widgetRows")
        val legacy = st.optBoolean("widgetUpcoming", true)
        for (key in keys) {
            val def = if (key == "upcoming" || key == "upcomingMention") legacy else true
            val show = wr?.optBoolean(key, def) ?: def
            rv.setViewVisibility(id("row_$key"), if (show) View.VISIBLE else View.GONE)
        }

        for (key in keys) {
            val items = rows[key] ?: emptyList()
            rv.setViewVisibility(id("${key}_empty"), if (items.isEmpty()) View.VISIBLE else View.GONE)
            for (i in 0 until SLOTS) {
                val vid = id("${key}_$i")
                if (i < items.size) {
                    val it = items[i]
                    rv.setViewVisibility(vid, View.VISIBLE)
                    val bmp = bmps[it.avatar]
                    if (bmp != null) rv.setImageViewBitmap(vid, bmp)
                    else rv.setImageViewResource(vid, R.drawable.avatar_placeholder)
                    val view = Intent(Intent.ACTION_VIEW, Uri.parse(it.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    rv.setOnClickPendingIntent(vid, PendingIntent.getActivity(app, ("$key$i").hashCode(), view, flags))
                } else {
                    rv.setViewVisibility(vid, View.GONE)
                }
            }
            val more = id("${key}_more")
            if (items.size > SLOTS) {
                rv.setViewVisibility(more, View.VISIBLE)
                rv.setTextViewText(more, "+${items.size - SLOTS}")
            } else {
                rv.setViewVisibility(more, View.GONE)
            }
        }
        mgr.updateAppWidget(ids, rv)
    }
}
