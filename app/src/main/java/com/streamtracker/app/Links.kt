package com.streamtracker.app

import android.content.Context
import android.content.Intent
import android.net.Uri

object Links {
    /** 依序尋找已安裝的 ReVanced YouTube(套件名稱) */
    private val youtubeCandidates = listOf(
        "app.revanced.android.youtube",
        "app.rvx.android.youtube"
    )

    fun viewIntent(ctx: Context, url: String): Intent {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val host = Uri.parse(url).host ?: ""
        if (host == "youtu.be" || host.endsWith("youtube.com")) {
            for (p in youtubeCandidates) {
                try {
                    ctx.packageManager.getPackageInfo(p, 0)
                    i.setPackage(p)
                    break
                } catch (e: Exception) {
                }
            }
        }
        return i
    }
}
