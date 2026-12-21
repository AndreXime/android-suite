package com.suite.recorder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.net.Uri
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class RecordingService : LifecycleService() {
    private var recorder: MediaRecorder? = null
    private var descriptor: ParcelFileDescriptor? = null
    private var outputUri: Uri? = null
    private var title: String = ""
    private var startedElapsedRealtime: Long = 0L
    private var accumulatedPausedMs: Long = 0L
    private var pauseBeganAt: Long = 0L
    private var paused: Boolean = false

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_PAUSE -> pause()
            ACTION_RESUME -> resume()
            ACTION_STOP -> stopRecording(save = true)
            ACTION_CANCEL -> stopRecording(save = false)
            else -> startRecording(intent?.getStringExtra(EXTRA_TITLE).orEmpty())
        }
        return START_STICKY
    }

    private fun startRecording(requestedTitle: String) {
        if (recorder != null) return
        title = requestedTitle.ifBlank { defaultRecordingTitle() }
        val created = createPendingRecording(this, title)
        if (created == null) {
            RecordingSession.update(RecordingUi.Failed(getString(R.string.record_failed)))
            stopSelf()
            return
        }
        outputUri = created.first
        descriptor = created.second
        val mediaRecorder = MediaRecorder(this).apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(128_000)
            setAudioSamplingRate(44_100)
            setOutputFile(created.second.fileDescriptor)
        }
        try {
            mediaRecorder.prepare()
            mediaRecorder.start()
        } catch (_: Exception) {
            mediaRecorder.release()
            created.second.close()
            abandonPendingRecording(this, created.first)
            RecordingSession.update(RecordingUi.Failed(getString(R.string.record_failed)))
            stopSelf()
            return
        }
        recorder = mediaRecorder
        startedElapsedRealtime = SystemClock.elapsedRealtime()
        accumulatedPausedMs = 0L
        paused = false
        ensureChannel()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification(getString(R.string.recording), 0L, paused = false),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
        )
        publish(0L)
        lifecycleScope.launch {
            while (recorder != null) {
                delay(250)
                val elapsed = elapsedNow()
                publish(elapsed)
                getSystemService(NotificationManager::class.java)
                    .notify(NOTIFICATION_ID, notification(statusText(), elapsed, paused))
            }
        }
    }

    private fun pause() {
        val active = recorder ?: return
        if (paused) return
        runCatching { active.pause() }
        paused = true
        pauseBeganAt = SystemClock.elapsedRealtime()
        publish(elapsedNow())
    }

    private fun resume() {
        val active = recorder ?: return
        if (!paused) return
        runCatching { active.resume() }
        accumulatedPausedMs += SystemClock.elapsedRealtime() - pauseBeganAt
        paused = false
        publish(elapsedNow())
    }

    private fun stopRecording(save: Boolean) {
        val elapsed = elapsedNow()
        val active = recorder
        recorder = null
        runCatching {
            active?.stop()
            active?.release()
        }
        descriptor?.close()
        descriptor = null
        val uri = outputUri
        outputUri = null
        if (uri != null) {
            if (save) finishPendingRecording(this, uri, elapsed) else abandonPendingRecording(this, uri)
        }
        RecordingSession.update(RecordingUi.Idle)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun elapsedNow(): Long {
        val frozenPause = if (paused) SystemClock.elapsedRealtime() - pauseBeganAt else 0L
        return (SystemClock.elapsedRealtime() - startedElapsedRealtime - accumulatedPausedMs - frozenPause)
            .coerceAtLeast(0L)
    }

    private fun publish(elapsed: Long) {
        RecordingSession.update(
            RecordingUi.Active(
                title = title,
                startedAt = startedElapsedRealtime,
                elapsedMs = elapsed,
                paused = paused,
            ),
        )
    }

    private fun statusText(): String {
        return getString(if (paused) R.string.paused else R.string.recording)
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW),
        )
    }

    private fun notification(text: String, elapsed: Long, paused: Boolean): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, RecordingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(title)
            .setContentText("$text · ${formatElapsed(elapsed)}")
            .setContentIntent(open)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, getString(R.string.stop), stop)
        val toggle = PendingIntent.getService(
            this,
            2,
            Intent(this, RecordingService::class.java).setAction(if (paused) ACTION_RESUME else ACTION_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        builder.addAction(0, getString(if (paused) R.string.resume else R.string.pause), toggle)
        return builder.build()
    }

    companion object {
        private const val CHANNEL_ID = "recording"
        private const val NOTIFICATION_ID = 71
        const val EXTRA_TITLE = "title"
        const val ACTION_PAUSE = "com.suite.recorder.PAUSE"
        const val ACTION_RESUME = "com.suite.recorder.RESUME"
        const val ACTION_STOP = "com.suite.recorder.STOP"
        const val ACTION_CANCEL = "com.suite.recorder.CANCEL"

        fun start(context: Context, title: String) {
            context.startForegroundService(
                Intent(context, RecordingService::class.java).putExtra(EXTRA_TITLE, title),
            )
        }

        fun send(context: Context, action: String) {
            context.startService(Intent(context, RecordingService::class.java).setAction(action))
        }
    }
}
