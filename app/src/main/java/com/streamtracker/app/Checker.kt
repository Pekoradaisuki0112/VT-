package com.streamtracker.app

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.time.OffsetDateTime
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** background.js 的 Kotlin 移植版 */
class Part {
    val notifs = mutableListOf<Notif>()
    val stats = mutableMapOf<String, Int>()
    val data = mutableMapOf<String, JSONArray>()
    var cache: JSONObject? = null
}

private const val TAG = "Checker"
private const val HOUR = 3600_000L

private fun JSONObject?.flag(k: String): Boolean = this?.optBoolean(k, true) ?: true

private fun parseTime(s: String?): Long? = try {
    if (s.isNullOrEmpty() || s == "null") null else OffsetDateTime.parse(s).toInstant().toEpochMilli()
} catch (e: Exception) {
    null
}

private fun JSONObject.timeOf(vararg ks: String): Long? {
    for (k in ks) {
        if (!isNull(k)) {
            val t = parseTime(optString(k))
            if (t != null) return t
        }
    }
    return null
}

private fun JSONArray.objs(): List<JSONObject> = (0 until length()).mapNotNull { optJSONObject(it) }

private fun JSONObject.toStrMap(): Map<String, String> {
    val m = LinkedHashMap<String, String>()
    val it = keys()
    while (it.hasNext()) {
        val k = it.next()
        m[k] = optString(k)
    }
    return m
}

private fun JSONObject.chId(): String = optJSONObject("channel")?.optString("id") ?: ""
private fun JSONObject.chName(): String = optJSONObject("channel")?.optString("name") ?: ""

private fun inRange(t: Long?, s: Long?, e: Long?): Boolean = t != null && s != null && e != null && t >= s && t <= e

private fun fmtTime(ms: Long): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ms))

private fun unescapeXml(s: String) = s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
    .replace("&quot;", "\"").replace("&#39;", "'")

private fun fetchArr(url: String, headers: Map<String, String>): List<JSONObject> = try {
    val r = Http.request(url, headers = headers)
    if (r.ok) JSONArray(r.body).objs() else emptyList()
} catch (e: Exception) {
    Log.e(TAG, "fetch failed: $url", e)
    emptyList()
}

object Checker {
    private val running = java.util.concurrent.atomic.AtomicBoolean(false)

    /** mode: hourly / tenmin / manual(清快取並通知) / refresh(只更新畫面,不通知) */
    suspend fun checkAll(ctx: Context, mode: String) {
        if (!running.compareAndSet(false, true)) return
        try {
            doCheck(ctx.applicationContext, mode)
        } finally {
            running.set(false)
        }
    }

    private suspend fun doCheck(ctx: Context, mode: String) {
        Defaults.seed(ctx)
        val is10 = mode == "tenmin"
        val silent = mode == "refresh"
        val settings = Store.settings(ctx)
        val enable10 = settings.optBoolean("enable10Min", false)
        if (is10 && !enable10) return

        if (mode == "manual") {
            Store.putString(ctx, "twitch_cache", "{}")
            Store.putString(ctx, "tc_cache", "{}")
            Store.putString(ctx, "youtube_rss_cache", "{}")
        }

        val notifyMode = settings.optString("notifyMode", "all")
        val nowDate = Date()
        val now = nowDate.time
        var ts: Long? = null
        var te: Long? = null
        if (is10) {
            te = now
            ts = now - 10 * 60 * 1000L
        } else if (notifyMode == "recent") {
            val c = Calendar.getInstance()
            c.set(Calendar.MINUTE, 59); c.set(Calendar.SECOND, 59); c.set(Calendar.MILLISECOND, 999)
            c.add(Calendar.HOUR_OF_DAY, 1)
            te = c.timeInMillis
            val c2 = Calendar.getInstance()
            c2.add(Calendar.MINUTE, -50)
            c2.set(Calendar.SECOND, 0); c2.set(Calendar.MILLISECOND, 0)
            ts = c2.timeInMillis
        }

        val notifs = mutableListOf<Notif>()
        val status = JSONObject()
        val streamData = JSONObject()
        for (k in listOf(
            "holodex_live", "holodex_mention", "holodex_upcoming", "holodex_upcoming_mention",
            "twitch_live", "tc_live", "youtube_rss_live", "youtube_rss_upcoming"
        )) {
            status.put(k, 0)
            streamData.put(k, JSONArray())
        }

        // Holodex
        val hKey = Store.getString(ctx, "holodex_key")
        val hCh = Store.getObj(ctx, "holodex_channels")
        if (!hKey.isNullOrEmpty() && hCh != null) {
            val r = checkHolodex(hKey, hCh.toStrMap(), settings.optJSONObject("holodex"), notifyMode, is10, ts, te, now)
            notifs += r.notifs
            status.put("holodex_live", r.stats["live"] ?: 0)
            status.put("holodex_mention", r.stats["mention"] ?: 0)
            status.put("holodex_upcoming", r.stats["upcoming"] ?: 0)
            status.put("holodex_upcoming_mention", r.stats["upcomingMention"] ?: 0)
            streamData.put("holodex_live", r.data["live"])
            streamData.put("holodex_mention", r.data["mention"])
            streamData.put("holodex_upcoming", r.data["upcoming"])
            streamData.put("holodex_upcoming_mention", r.data["upcomingMention"])
        }

        // Twitch
        val tId = Store.getString(ctx, "twitch_id")
        val tSecret = Store.getString(ctx, "twitch_secret")
        val tCh = Store.getObj(ctx, "twitch_channels")
        if (!tId.isNullOrEmpty() && !tSecret.isNullOrEmpty() && tCh != null) {
            val old = Store.getObj(ctx, "twitch_cache") ?: JSONObject()
            val r = checkTwitch(tId, tSecret, tCh.toStrMap(), old, settings.optJSONObject("twitch"), notifyMode, is10, ts, te)
            notifs += r.notifs
            status.put("twitch_live", r.stats["live"] ?: 0)
            if (!silent) Store.putString(ctx, "twitch_cache", (r.cache ?: JSONObject()).toString())
            streamData.put("twitch_live", r.data["live"])
        }

        // TwitCasting
        val cKey = Store.getString(ctx, "tc_key")
        val cCh = Store.getObj(ctx, "tc_channels")
        if (!cKey.isNullOrEmpty() && cCh != null) {
            val old = Store.getObj(ctx, "tc_cache") ?: JSONObject()
            val r = checkTwitCasting(cKey, cCh.toStrMap(), old, settings.optJSONObject("tc"))
            notifs += r.notifs
            status.put("tc_live", r.stats["live"] ?: 0)
            if (!silent) Store.putString(ctx, "tc_cache", (r.cache ?: JSONObject()).toString())
            streamData.put("tc_live", r.data["live"])
        }

        // YouTube RSS
        val yCh = Store.getObj(ctx, "youtube_rss_channels")
        if (yCh != null) {
            val old = Store.getObj(ctx, "youtube_rss_cache") ?: JSONObject()
            val r = checkYouTubeRSS(yCh.toStrMap(), old, settings.optJSONObject("youtubeRss"), notifyMode, is10, ts, te, now)
            notifs += r.notifs
            status.put("youtube_rss_live", r.stats["live"] ?: 0)
            status.put("youtube_rss_upcoming", r.stats["upcoming"] ?: 0)
            if (!silent) Store.putString(ctx, "youtube_rss_cache", (r.cache ?: JSONObject()).toString())
            streamData.put("youtube_rss_live", r.data["live"])
            streamData.put("youtube_rss_upcoming", r.data["upcoming"])
        }

        status.put("lastCheck", SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(nowDate))
        status.put("nextNotification", Scheduler.nextLabel(enable10))
        Store.putString(ctx, "status", status.toString())
        Store.putString(ctx, "stream_data", streamData.toString())

        try {
            WidgetUpdater.update(ctx)
        } catch (e: Exception) {
            Log.e(TAG, "widget update failed", e)
        }

        if (!silent && notifs.isNotEmpty()) {
            Log.i(TAG, "send ${notifs.size} notifications")
            Notifier.send(ctx, notifs)
        }
    }

    // ───────────── Holodex ─────────────
    private suspend fun checkHolodex(
        apiKey: String, channels: Map<String, String>, st: JSONObject?, notifyMode: String,
        is10: Boolean, ts: Long?, te: Long?, now: Long
    ): Part = coroutineScope {
        val p = Part()
        val live = JSONArray(); val mention = JSONArray(); val upcoming = JSONArray(); val upMention = JSONArray()
        p.data["live"] = live; p.data["mention"] = mention
        p.data["upcoming"] = upcoming; p.data["upcomingMention"] = upMention
        p.stats["live"] = 0; p.stats["mention"] = 0; p.stats["upcoming"] = 0; p.stats["upcomingMention"] = 0
        val filtering = is10 || notifyMode == "recent"
        val oneHourLater = now + HOUR
        val h = mapOf("X-APIKEY" to apiKey)

        try {
            val liveD = async(Dispatchers.IO) { fetchArr("https://holodex.net/api/v2/live?status=live", h) }
            val upD = async(Dispatchers.IO) { fetchArr("https://holodex.net/api/v2/live?status=upcoming", h) }
            val liveStreams = liveD.await()
            val upcomingStreams = upD.await()

            // 直播中
            if (st.flag("live")) {
                var my = liveStreams.filter { channels.containsKey(it.chId()) }
                p.stats["live"] = my.size
                my.forEach {
                    live.put(JSONObject().put("name", it.chName()).put("channelId", it.chId()).put("videoId", it.optString("id")))
                }
                if (filtering) my = my.filter { inRange(it.timeOf("start_actual", "start_scheduled"), ts, te) }
                my.forEach {
                    p.notifs += Notif(
                        "🔴 ${it.optString("title")}", it.chName(),
                        "https://youtu.be/${it.optString("id")}",
                        "https://holodex.net/statics/channelImg/${it.chId()}/100.png"
                    )
                }
            }

            // 聯動中
            if (st.flag("mention")) {
                val map = LinkedHashMap<String, JSONObject>()
                val results = channels.entries.map { e ->
                    async(Dispatchers.IO) {
                        val arr = fetchArr(
                            "https://holodex.net/api/v2/live?status=live&mentioned_channel_id=${e.key}", h
                        ).filter { !channels.containsKey(it.chId()) }
                        Pair(e.value, arr)
                    }
                }.awaitAll()
                for ((name, mentions) in results) {
                    mentions.forEach {
                        val id = it.optString("id")
                        if (!map.containsKey(id)) {
                            map[id] = JSONObject().put("name", it.chName()).put("channelId", it.chId()).put("videoId", id)
                        }
                    }
                    p.stats["mention"] = (p.stats["mention"] ?: 0) + mentions.size
                    val f = if (filtering) mentions.filter { inRange(it.timeOf("start_actual", "start_scheduled"), ts, te) } else mentions
                    f.forEach {
                        p.notifs += Notif(
                            "🔴 ${it.optString("title")}", "${it.chName()} 💥 $name",
                            "https://youtu.be/${it.optString("id")}",
                            "https://holodex.net/statics/channelImg/${it.chId()}/100.png"
                        )
                    }
                }
                map.values.forEach { mention.put(it) }
            }

            // 即將開始
            if (st.flag("upcoming")) {
                var my = upcomingStreams.filter {
                    if (!channels.containsKey(it.chId())) false
                    else {
                        val t = it.timeOf("start_scheduled")
                        t != null && t >= now && t <= oneHourLater
                    }
                }
                p.stats["upcoming"] = my.size
                my.forEach {
                    upcoming.put(JSONObject().put("name", it.chName()).put("channelId", it.chId()).put("videoId", it.optString("id")))
                }
                if (filtering) my = my.filter { inRange(it.timeOf("start_scheduled"), ts, te) }
                my.forEach {
                    val t = it.timeOf("start_scheduled") ?: now
                    p.notifs += Notif(
                        "⏰ ${it.chName()}", fmtTime(t),
                        "https://youtu.be/${it.optString("id")}",
                        "https://img.youtube.com/vi/${it.optString("id")}/mqdefault.jpg"
                    )
                }
            }

            // 即將聯動
            if (st.flag("upcomingMention")) {
                val map = LinkedHashMap<String, JSONObject>()
                val results = channels.entries.map { e ->
                    async(Dispatchers.IO) {
                        val arr = fetchArr(
                            "https://holodex.net/api/v2/live?status=upcoming&mentioned_channel_id=${e.key}", h
                        ).filter {
                            if (channels.containsKey(it.chId())) false
                            else {
                                val t = it.timeOf("start_scheduled")
                                t != null && t >= now && t <= oneHourLater
                            }
                        }
                        Pair(e.value, arr)
                    }
                }.awaitAll()
                for ((name, mentions) in results) {
                    mentions.forEach {
                        val id = it.optString("id")
                        if (!map.containsKey(id)) {
                            map[id] = JSONObject().put("name", it.chName()).put("channelId", it.chId()).put("videoId", id)
                        }
                    }
                    p.stats["upcomingMention"] = (p.stats["upcomingMention"] ?: 0) + mentions.size
                    val f = if (filtering) mentions.filter { inRange(it.timeOf("start_scheduled"), ts, te) } else mentions
                    f.forEach {
                        val t = it.timeOf("start_scheduled") ?: now
                        p.notifs += Notif(
                            "⏰ ${it.chName()} 💥 $name", fmtTime(t),
                            "https://youtu.be/${it.optString("id")}",
                            "https://img.youtube.com/vi/${it.optString("id")}/mqdefault.jpg"
                        )
                    }
                }
                map.values.forEach { upMention.put(it) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Holodex error", e)
        }
        p
    }

    // ───────────── Twitch ─────────────
    private suspend fun checkTwitch(
        clientId: String, secret: String, channels: Map<String, String>, old: JSONObject, st: JSONObject?,
        notifyMode: String, is10: Boolean, ts: Long?, te: Long?
    ): Part = coroutineScope {
        val p = Part()
        val newCache = JSONObject()
        val live = JSONArray()
        p.cache = newCache; p.data["live"] = live; p.stats["live"] = 0
        try {
            val tokenRes = Http.request(
                "https://id.twitch.tv/oauth2/token", "POST",
                mapOf("Content-Type" to "application/x-www-form-urlencoded"),
                "client_id=$clientId&client_secret=$secret&grant_type=client_credentials"
            )
            if (!tokenRes.ok) {
                Log.e(TAG, "Twitch token failed ${tokenRes.code}")
                return@coroutineScope p
            }
            val token = JSONObject(tokenRes.body).getString("access_token")
            val logins = channels.keys.toList()
            if (logins.isEmpty()) return@coroutineScope p
            val hdr = mapOf("Client-ID" to clientId, "Authorization" to "Bearer $token")

            val sRes = Http.request("https://api.twitch.tv/helix/streams?" + logins.joinToString("&") { "user_login=$it" }, headers = hdr)
            if (!sRes.ok) {
                Log.e(TAG, "Twitch streams failed ${sRes.code}")
                return@coroutineScope p
            }
            val streams = JSONObject(sRes.body).getJSONArray("data").objs()
            p.stats["live"] = streams.size

            if (st.flag("live") && streams.isNotEmpty()) {
                val uRes = Http.request(
                    "https://api.twitch.tv/helix/users?" + streams.joinToString("&") { "id=${it.optString("user_id")}" }, headers = hdr
                )
                val avatars = HashMap<String, String>()
                if (uRes.ok) {
                    JSONObject(uRes.body).getJSONArray("data").objs().forEach {
                        avatars[it.optString("id")] = it.optString("profile_image_url")
                    }
                }
                val filtering = is10 || notifyMode == "recent"
                for (s in streams) {
                    val login = s.optString("user_login")
                    val sid = s.optString("id")
                    newCache.put(login, sid)
                    val avatar = avatars[s.optString("user_id")]
                    live.put(
                        JSONObject().put("name", s.optString("user_name")).put("login", login)
                            .put("thumbnail", s.optString("thumbnail_url")).put("avatar", avatar ?: JSONObject.NULL)
                    )
                    val changed = !old.has(login) || old.optString(login) != sid
                    val should = if (filtering) inRange(parseTime(s.optString("started_at")), ts, te) && changed else changed
                    if (should) {
                        p.notifs += Notif(
                            "🟣 ${s.optString("title")}",
                            "${channels[login] ?: s.optString("user_name")} (Twitch)",
                            "https://twitch.tv/$login", avatar
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Twitch error", e)
        }
        p
    }

    // ───────────── TwitCasting ─────────────
    private suspend fun checkTwitCasting(
        apiKey: String, channels: Map<String, String>, old: JSONObject, st: JSONObject?
    ): Part = coroutineScope {
        val p = Part()
        val newCache = JSONObject()
        val live = JSONArray()
        p.cache = newCache; p.data["live"] = live; p.stats["live"] = 0
        try {
            val results = channels.entries.map { e ->
                async(Dispatchers.IO) {
                    try {
                        val r = Http.request(
                            "https://apiv2.twitcasting.tv/users/${e.key}",
                            headers = mapOf("Authorization" to "Bearer $apiKey", "Accept" to "application/json")
                        )
                        if (!r.ok) {
                            Log.e(TAG, "TwitCasting ${e.key}: ${r.code}")
                            null
                        } else Triple(e.key, e.value, JSONObject(r.body).optJSONObject("user"))
                    } catch (ex: Exception) {
                        Log.e(TAG, "TwitCasting ${e.key} failed", ex)
                        null
                    }
                }
            }.awaitAll()

            for (r in results) {
                if (r == null) continue
                val (userId, displayName, user) = r
                if (user == null || !user.optBoolean("is_live", false)) continue
                p.stats["live"] = (p.stats["live"] ?: 0) + 1
                val movieId = user.optString("last_movie_id")
                newCache.put(userId, movieId)
                val image = user.optString("image")
                val name = if (displayName.isNotEmpty()) displayName else user.optString("name")
                live.put(JSONObject().put("userId", userId).put("name", name).put("image", image))
                val should = !old.has(userId) || old.optString(userId) != movieId
                if (st.flag("live") && should) {
                    p.notifs += Notif(
                        "🔵 $name", "正在 TwitCasting 直播中",
                        "https://twitcasting.tv/$userId", image.ifEmpty { null }
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "TwitCasting error", e)
        }
        p
    }

    // ───────────── YouTube RSS ─────────────
    private class Rss(
        val channelId: String, val channelName: String, val videoId: String, val title: String,
        val avatar: String, val type: String, val scheduled: Long, val link: String
    )

    private const val DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
    private const val DEFAULT_AVATAR = "https://www.youtube.com/favicon.ico"
    private val linkRe = Regex("<entry>[\\s\\S]*?<link[^>]*href=\"([^\"]+)\"")
    private val titleRe = Regex("<entry>[\\s\\S]*?<title>([^<]+)</title>")
    private val schedRe = Regex("\"scheduledStartTime\":\"(\\d+)\"")
    private val avatarRes = listOf(
        Regex("\"videoOwnerRenderer\":\\{\"thumbnail\":\\{\"thumbnails\":\\[\\{\"url\":\"([^\"]+)\""),
        Regex("\"shortBylineRenderer\":\\{\"thumbnail\":\\{\"thumbnails\":\\[\\{\"url\":\"([^\"]+)\""),
        Regex("\"channelThumbnail\":\\{\"thumbnails\":\\[\\{\"url\":\"([^\"]+)\""),
        Regex("\"channelThumbnailWithLinkRenderer\":\\{\"thumbnail\":\\{\"thumbnails\":\\[\\{\"url\":\"([^\"]+)\""),
        Regex("\"avatar\":\\{\"thumbnails\":\\[\\{\"url\":\"(https:[^\"]+)\""),
        Regex("\"ownerProfileUrl\"[\\s\\S]{0,3000}?\"(https://yt3\\.(?:ggpht|googleusercontent)\\.com/[^\"]+)\"")
    )
    private val ogImageRe = Regex("<meta[^>]+property=\"og:image\"[^>]+content=\"([^\"]+)\"")
    private val imageSrcRe = Regex("<link[^>]+rel=\"image_src\"[^>]+href=\"([^\"]+)\"")
    private val avatarCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    private fun channelAvatar(channelId: String): String? {
        avatarCache[channelId]?.let { return it }
        return try {
            val h = Http.request(
                "https://www.youtube.com/channel/$channelId",
                headers = mapOf("User-Agent" to DESKTOP_UA, "Accept-Language" to "zh-TW,zh;q=0.9,en;q=0.8")
            ).body
            val m = (ogImageRe.find(h) ?: imageSrcRe.find(h))?.groupValues?.get(1)
            if (m.isNullOrEmpty() || !m.contains("yt3.")) null
            else {
                val url = sizeRe.replaceFirst(m.replace("&amp;", "&"), "=s240-c-k-c0x00ffffff-no-rj")
                avatarCache[channelId] = url
                url
            }
        } catch (e: Exception) {
            null
        }
    }

    private val sizeRe = Regex("=s\\d+[^\"]*")

    private fun fetchRss(channelId: String, channelName: String, now: Long): Rss? {
        return try {
            val feed = Http.request("https://www.youtube.com/feeds/videos.xml?channel_id=$channelId").body
            val link = linkRe.find(feed)?.groupValues?.get(1) ?: return null
            val videoId = link.substringAfter("v=")
            val title = titleRe.find(feed)?.groupValues?.get(1)?.let { unescapeXml(it) } ?: "未知標題"

            val html = Http.request(
                link,
                headers = mapOf(
                    "User-Agent" to DESKTOP_UA,
                    "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
                    "Accept-Language" to "zh-TW,zh;q=0.9,en;q=0.8",
                    "Cookie" to "CONSENT=YES+1"
                )
            ).body

            var avatar = DEFAULT_AVATAR
            for (re in avatarRes) {
                val m = re.find(html)?.groupValues?.get(1)
                if (!m.isNullOrEmpty()) {
                    avatar = sizeRe.replaceFirst(m.replace("\\u0026", "&"), "=s240-c-k-c0x00ffffff-no-rj")
                    break
                }
            }


            if (avatar == DEFAULT_AVATAR) {
                channelAvatar(channelId)?.let { avatar = it }
            }

            if (html.contains("isLiveNow\":true")) {
                return Rss(channelId, channelName, videoId, title, avatar, "live", 0L, link)
            }
            if (html.contains("scheduledStartTime")) {
                val m = schedRe.find(html)?.groupValues?.get(1)?.toLongOrNull()
                if (m != null) {
                    val t = m * 1000L
                    if (t >= now && t <= now + HOUR) {
                        return Rss(channelId, channelName, videoId, title, avatar, "upcoming", t, link)
                    }
                }
            }
            null
        } catch (e: Exception) {
            Log.e(TAG, "RSS $channelName failed", e)
            null
        }
    }

    private suspend fun checkYouTubeRSS(
        channels: Map<String, String>, old: JSONObject, st: JSONObject?, notifyMode: String,
        is10: Boolean, ts: Long?, te: Long?, now: Long
    ): Part = coroutineScope {
        val p = Part()
        val newCache = JSONObject()
        val live = JSONArray(); val upcoming = JSONArray()
        p.cache = newCache; p.data["live"] = live; p.data["upcoming"] = upcoming
        p.stats["live"] = 0; p.stats["upcoming"] = 0
        try {
            val results = channels.entries.map { e ->
                async(Dispatchers.IO) { fetchRss(e.key, e.value, now) }
            }.awaitAll()
            val filtering = is10 || notifyMode == "recent"

            for (r in results) {
                if (r == null) continue
                val prev = old.optJSONObject(r.channelId)
                val differs = prev == null || prev.optString("videoId") != r.videoId
                if (r.type == "live" && st.flag("live")) {
                    p.stats["live"] = (p.stats["live"] ?: 0) + 1
                    newCache.put(r.channelId, JSONObject().put("videoId", r.videoId).put("type", "live"))
                    live.put(JSONObject().put("channelId", r.channelId).put("name", r.channelName).put("videoId", r.videoId).put("avatar", r.avatar))
                    if (differs || prev?.optString("type") != "live") {
                        p.notifs += Notif(
                            "🔴 ${r.title}", r.channelName, r.link,
                            if (r.avatar != DEFAULT_AVATAR) r.avatar else null
                        )
                    }
                } else if (r.type == "upcoming" && st.flag("upcoming")) {
                    p.stats["upcoming"] = (p.stats["upcoming"] ?: 0) + 1
                    newCache.put(r.channelId, JSONObject().put("videoId", r.videoId).put("type", "upcoming"))
                    upcoming.put(JSONObject().put("channelId", r.channelId).put("name", r.channelName).put("videoId", r.videoId).put("avatar", r.avatar))
                    val should = if (filtering) inRange(r.scheduled, ts, te) && differs else differs
                    if (should) {
                        p.notifs += Notif(
                            "⏰ ${r.channelName}", fmtTime(r.scheduled), r.link,
                            "https://img.youtube.com/vi/${r.videoId}/mqdefault.jpg"
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "YouTube RSS error", e)
        }
        p
    }
}
