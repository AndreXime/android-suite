package com.suite.tube

import android.app.Application
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlin.concurrent.thread

class TubeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        thread(name = "yt-dlp-init") {
            runCatching {
                YoutubeDL.getInstance().init(this)
                FFmpeg.getInstance().init(this)
                Aria2c.getInstance().init(this)
            }.fold(
                onSuccess = { YoutubeReady.markReady() },
                onFailure = { YoutubeReady.markFailed(it.message) },
            )
        }
    }
}
