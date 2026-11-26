package com.streamtracker.app

import android.content.Context
import org.json.JSONObject
import org.json.JSONTokener

/** 等同 chrome.storage.local:每個值都以 JSON 文字存放 */
object Store {
    @Volatile
    var listener: ((String) -> Unit)? = null

    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences("store", Context.MODE_PRIVATE)

    fun getRaw(ctx: Context, key: String): String? = sp(ctx).getString(key, null)

    fun putRaw(ctx: Context, key: String, rawJson: String) {
        sp(ctx).edit().putString(key, rawJson).apply()
        listener?.invoke("{" + JSONObject.quote(key) + ":" + rawJson + "}")
    }

    fun putString(ctx: Context, key: String, value: String) = putRaw(ctx, key, JSONObject.quote(value))

    fun getString(ctx: Context, key: String): String? {
        val raw = getRaw(ctx, key) ?: return null
        return try {
            val v = JSONTokener(raw).nextValue()
            if (v == null || v == JSONObject.NULL) null else v.toString()
        } catch (e: Exception) {
            null
        }
    }

    fun getObj(ctx: Context, key: String): JSONObject? {
        val raw = getRaw(ctx, key) ?: return null
        return try {
            when (val v = JSONTokener(raw).nextValue()) {
                is JSONObject -> v
                is String -> JSONObject(v)
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    fun settings(ctx: Context): JSONObject = getObj(ctx, "settings") ?: JSONObject(
        "{\"holodex\":{\"live\":true,\"mention\":true,\"upcoming\":true,\"upcomingMention\":true}," +
            "\"twitch\":{\"live\":true},\"tc\":{\"live\":true}," +
            "\"youtubeRss\":{\"live\":true,\"upcoming\":true}," +
            "\"notifyMode\":\"all\",\"enable10Min\":false}"
    )
}

/** 第一次啟動時寫入固定名單(與 settings.js 邏輯相同) */
object Defaults {
    fun seed(ctx: Context) {
        try {
            val json = JSONObject(ctx.assets.open("defaults.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
            val pairs = listOf(
                "holodex" to "holodex_channels",
                "twitch" to "twitch_channels",
                "tc" to "tc_channels",
                "youtube_rss" to "youtube_rss_channels"
            )
            for ((k, storeKey) in pairs) {
                val fixed = json.getJSONObject(k)
                val existing = Store.getObj(ctx, storeKey)
                val cur = existing ?: JSONObject()
                var changed = existing == null
                val it = fixed.keys()
                while (it.hasNext()) {
                    val id = it.next()
                    if (!cur.has(id)) {
                        cur.put(id, fixed.getString(id))
                        changed = true
                    }
                }
                if (changed) Store.putString(ctx, storeKey, cur.toString())
            }
        } catch (e: Exception) {
            android.util.Log.e("Defaults", "seed failed", e)
        }
    }
}
