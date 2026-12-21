package com.suite.clock

import android.app.AlarmManager
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun TimerScreen() {
    val context = LocalContext.current
    var hours by rememberSaveable { mutableIntStateOf(0) }
    var minutes by rememberSaveable { mutableIntStateOf(1) }
    var seconds by rememberSaveable { mutableIntStateOf(0) }
    var running by rememberSaveable { mutableStateOf(false) }
    var paused by rememberSaveable { mutableStateOf(false) }
    var remainingWhenPaused by rememberSaveable { mutableLongStateOf(0L) }
    var endsAt by rememberSaveable { mutableLongStateOf(0L) }
    var now by rememberSaveable { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var finishedNotified by rememberSaveable { mutableStateOf(false) }

    val configured = ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L
    val remaining = when {
        running -> (endsAt - now).coerceAtLeast(0L)
        paused -> remainingWhenPaused
        else -> configured
    }
    val active = running || paused

    LaunchedEffect(running) {
        now = SystemClock.elapsedRealtime()
        while (running) {
            now = SystemClock.elapsedRealtime()
            if (now >= endsAt) {
                running = false
                paused = false
                remainingWhenPaused = 0L
                TimerScheduler.cancel(context)
                if (!finishedNotified) {
                    ClockNotifications.showTimerDone(context)
                    finishedNotified = true
                }
                break
            }
            delay(30)
        }
    }

    fun startTimer() {
        val startRemaining = if (paused) remainingWhenPaused else configured
        if (startRemaining <= 0L) return
        val start = SystemClock.elapsedRealtime()
        remainingWhenPaused = startRemaining
        endsAt = start + startRemaining
        now = start
        running = true
        paused = false
        finishedNotified = false
        val exact = context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        if (exact) {
            TimerScheduler.schedule(context, System.currentTimeMillis() + startRemaining)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (!active) {
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DurationWheel(value = hours, range = 0..23, onValue = { hours = it })
                Text(":", color = MaterialTheme.colorScheme.onSurface, fontSize = 32.sp)
                DurationWheel(value = minutes, range = 0..59, onValue = { minutes = it })
                Text(":", color = MaterialTheme.colorScheme.onSurface, fontSize = 32.sp)
                DurationWheel(value = seconds, range = 0..59, onValue = { seconds = it })
            }
            Spacer(Modifier.weight(1f))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                RoundControl(
                    icon = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.start),
                    enabled = configured > 0L,
                    onClick = { startTimer() },
                )
            }
        } else {
            Spacer(Modifier.weight(1f))
            TimerDial(
                remaining = remaining,
                total = configured.coerceAtLeast(remaining),
                caption = stringResource(R.string.timer_total, formatPortugueseDuration(configured)),
            )
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(72.dp, Alignment.CenterHorizontally),
            ) {
                RoundControl(
                    icon = Icons.Filled.Stop,
                    contentDescription = stringResource(R.string.stop),
                    onClick = {
                        running = false
                        paused = false
                        remainingWhenPaused = 0L
                        endsAt = 0L
                        finishedNotified = false
                        TimerScheduler.cancel(context)
                    },
                )
                RoundControl(
                    icon = if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (running) R.string.pause else R.string.resume),
                    onClick = {
                        if (running) {
                            remainingWhenPaused = (endsAt - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                            running = false
                            paused = remainingWhenPaused > 0L
                            TimerScheduler.cancel(context)
                        } else {
                            startTimer()
                        }
                    },
                )
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun TimerDial(remaining: Long, total: Long, caption: String) {
    val colors = MaterialTheme.colorScheme
    val progress = if (total <= 0L) 0f else (remaining.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(280.dp)) {
            val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(color = colors.surfaceContainerHighest)
            drawArc(
                color = colors.outlineVariant,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke,
            )
            drawArc(
                color = colors.primary,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = stroke,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatTimerClock(remaining),
                color = colors.onSurface,
                fontSize = 48.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = caption,
                color = colors.onSurfaceVariant,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
