package com.suite.tube

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import android.os.SystemClock
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class DownloadService : LifecycleService() {
    @Volatile
    private var jobActive = false

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_CANCEL) {
            DirectDownloadControl.cancelRequested = true
            cancelDownload()
            val running = DownloadSession.state.value as? DownloadUiState.Running
            if (running?.direct == true && running.url.isNotBlank()) {
                directDir(filesDir, running.url).deleteRecursively()
            }
            DownloadSession.update(DownloadUiState.Failed(getString(R.string.download_canceled)))
            jobActive = false
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_PAUSE) {
            DirectDownloadControl.pauseRequested = true
            ensureChannel()
            val running = DownloadSession.state.value as? DownloadUiState.Running
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification(
                    running?.title ?: getString(R.string.app_name),
                    getString(R.string.download_paused),
                    running?.progress?.toInt() ?: 0,
                    ongoing = true,
                    direct = true,
                ),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
            return START_STICKY
        }
        if (jobActive) return START_REDELIVER_INTENT
        val url = intent?.getStringExtra(EXTRA_URL).orEmpty()
        val title = intent?.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { url }
        val kind = intent?.getStringExtra(EXTRA_KIND)?.let(DownloadKind::valueOf) ?: DownloadKind.Video
        val quality = intent?.getStringExtra(EXTRA_QUALITY)?.let(VideoQuality::valueOf) ?: VideoQuality.Best
        val source = intent?.getStringExtra(EXTRA_SOURCE)?.let(DownloadSource::valueOf)
            ?: sourceForUrl(url)
        if (url.isBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }
        val direct = source == DownloadSource.Direct
        ensureChannel()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification(
                title,
                getString(R.string.download_running),
                0,
                ongoing = true,
                direct = direct,
            ),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
        jobActive = true
        DirectDownloadControl.reset()
        DownloadSession.update(
            DownloadUiState.Running(
                title,
                0f,
                getString(R.string.download_running),
                url = url,
                direct = direct,
            ),
        )
        var lastNotifyAt = SystemClock.elapsedRealtime()
        lifecycleScope.launch(Dispatchers.IO) {
            val workDir = File(cacheDir, "tube")
            val extractorCache = ytDlpCacheDir(filesDir)
            try {
                val file = if (direct) {
                    runDirectDownload(url, filesDir) { progress, line ->
                        val now = SystemClock.elapsedRealtime()
                        if (shouldRefreshNotification(now, lastNotifyAt)) {
                            lastNotifyAt = now
                            notify(title, line, progress.toInt().coerceIn(0, 100), ongoing = true, direct = true)
                        }
                        DownloadSession.update(
                            DownloadUiState.Running(title, progress, line, url = url, direct = true),
                        )
                    }
                } else {
                    runDownload(url, kind, quality, workDir, extractorCache) { progress, line ->
                        val now = SystemClock.elapsedRealtime()
                        if (shouldRefreshNotification(now, lastNotifyAt)) {
                            lastNotifyAt = now
                            notify(title, line, progress.toInt().coerceIn(0, 100), ongoing = true)
                        }
                        DownloadSession.update(DownloadUiState.Running(title, progress, line, url = url))
                    }
                    newestFile(workDir)
                }
                if (file == null) {
                    fail(getString(R.string.download_failed))
                } else {
                    val uri = saveToDownloads(this@DownloadService, file)
                    if (uri == null) {
                        fail(getString(R.string.download_failed))
                    } else {
                        file.delete()
                        withContext(Dispatchers.Main) {
                            DownloadSession.update(DownloadUiState.Done(title, uri))
                        }
                        notify(title, getString(R.string.download_done), 100, ongoing = false, uri = uri)
                    }
                }
            } catch (_: PauseException) {
                handlePause(title, url)
            } catch (_: kotlinx.coroutines.CancellationException) {
                if (DirectDownloadControl.pauseRequested) {
                    handlePause(title, url)
                } else {
                    if (direct) directDir(filesDir, url).deleteRecursively()
                    fail(getString(R.string.download_canceled))
                }
            } catch (_: InterruptedException) {
                if (direct) directDir(filesDir, url).deleteRecursively()
                fail(getString(R.string.download_canceled))
            } catch (error: Exception) {
                fail(error.message ?: getString(R.string.download_failed))
            } finally {
                jobActive = false
                stopSelf()
            }
        }
        return START_REDELIVER_INTENT
    }

    private fun handlePause(title: String, url: String) {
        val progress = (DownloadSession.state.value as? DownloadUiState.Running)?.progress ?: 0f
        DownloadSession.update(
            DownloadUiState.Running(
                title,
                progress,
                getString(R.string.download_paused),
                url = url,
                paused = true,
                direct = true,
            ),
        )
        notify(
            title,
            getString(R.string.download_paused),
            progress.toInt(),
            ongoing = false,
            paused = true,
            url = url,
        )
    }

    private fun fail(message: String) {
        DownloadSession.update(DownloadUiState.Failed(message))
        notify(getString(R.string.app_name), message, 0, ongoing = false)
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW),
        )
    }

    private fun notify(
        title: String,
        text: String,
        progress: Int,
        ongoing: Boolean,
        uri: Uri? = null,
        paused: Boolean = false,
        url: String = "",
        direct: Boolean = false,
    ) {
        getSystemService(NotificationManager::class.java)
            .notify(
                NOTIFICATION_ID,
                notification(title, text, progress, ongoing, uri, paused, url, direct),
            )
    }

    private fun notification(
        title: String,
        text: String,
        progress: Int,
        ongoing: Boolean,
        uri: Uri? = null,
        paused: Boolean = false,
        url: String = "",
        direct: Boolean = false,
    ): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp)
            .setOnlyAlertOnce(true)
            .setOngoing(ongoing)
            .setSilent(true)
        if (ongoing) {
            builder.setProgress(100, progress, progress <= 0)
            val cancel = PendingIntent.getService(
                this,
                1,
                Intent(this, DownloadService::class.java).setAction(ACTION_CANCEL),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, getString(R.string.cancel), cancel)
            if (direct) {
                val pause = PendingIntent.getService(
                    this,
                    3,
                    Intent(this, DownloadService::class.java).setAction(ACTION_PAUSE),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                builder.addAction(0, getString(R.string.pause), pause)
            }
        } else if (paused) {
            builder.setProgress(100, progress, false)
            builder.setAutoCancel(false)
            val resume = PendingIntent.getService(
                this,
                4,
                Intent(this, DownloadService::class.java)
                    .putExtra(EXTRA_URL, url)
                    .putExtra(EXTRA_TITLE, title)
                    .putExtra(EXTRA_SOURCE, DownloadSource.Direct.name),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, getString(R.string.resume), resume)
        } else {
            builder.setProgress(0, 0, false)
            builder.setAutoCancel(true)
            if (uri != null) {
                val view = Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, contentResolver.getType(uri) ?: "video/*")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                view.clipData = android.content.ClipData.newUri(contentResolver, "download", uri)
                val openFile = PendingIntent.getActivity(
                    this,
                    2,
                    view,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                builder.addAction(0, getString(R.string.open), openFile)
            }
        }
        return builder.build()
    }

    companion object {
        private const val CHANNEL_ID = "downloads"
        private const val NOTIFICATION_ID = 41
        const val EXTRA_URL = "url"
        const val EXTRA_TITLE = "title"
        const val EXTRA_KIND = "kind"
        const val EXTRA_QUALITY = "quality"
        const val EXTRA_SOURCE = "source"
        const val ACTION_CANCEL = "com.suite.tube.CANCEL"
        const val ACTION_PAUSE = "com.suite.tube.PAUSE"

        fun start(
            context: Context,
            url: String,
            title: String,
            kind: DownloadKind,
            quality: VideoQuality,
            source: DownloadSource,
        ) {
            val intent = Intent(context, DownloadService::class.java)
                .putExtra(EXTRA_URL, url)
                .putExtra(EXTRA_TITLE, title)
                .putExtra(EXTRA_KIND, kind.name)
                .putExtra(EXTRA_QUALITY, quality.name)
                .putExtra(EXTRA_SOURCE, source.name)
            context.startForegroundService(intent)
        }
    }
}
