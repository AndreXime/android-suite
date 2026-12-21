package com.suite.clock

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun StopwatchScreen() {
    var running by rememberSaveable { mutableStateOf(false) }
    var accumulated by rememberSaveable { mutableLongStateOf(0L) }
    var startedAt by rememberSaveable { mutableLongStateOf(0L) }
    var laps by rememberSaveable { mutableStateOf(longArrayOf()) }
    var now by rememberSaveable { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(running) {
        now = SystemClock.elapsedRealtime()
        while (running) {
            now = SystemClock.elapsedRealtime()
            delay(30)
        }
    }

    val elapsed = if (running) accumulated + (now - startedAt) else accumulated
    val idle = !running && accumulated == 0L && laps.isEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = if (laps.isEmpty()) Alignment.Center else Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = formatStopwatch(elapsed),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 64.sp,
                    lineHeight = 72.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = if (laps.isEmpty()) 0.dp else 36.dp, bottom = 12.dp),
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                ) {
                    itemsIndexed(laps.toList()) { index, lap ->
                        val previous = laps.getOrNull(index + 1) ?: 0L
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.lap) + " ${laps.size - index}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 16.sp,
                            )
                            Text(
                                text = formatStopwatch(lap - previous),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 16.sp,
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(72.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!idle) {
                RoundControl(
                    icon = if (running) Icons.Filled.Flag else Icons.Filled.Replay,
                    contentDescription = stringResource(if (running) R.string.lap else R.string.reset),
                    onClick = {
                        if (running) {
                            val marked = accumulated + (SystemClock.elapsedRealtime() - startedAt)
                            laps = longArrayOf(marked) + laps
                        } else {
                            accumulated = 0L
                            startedAt = 0L
                            laps = longArrayOf()
                        }
                    },
                )
            }
            RoundControl(
                icon = if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = stringResource(
                    when {
                        running -> R.string.pause
                        accumulated > 0L -> R.string.resume
                        else -> R.string.start
                    },
                ),
                onClick = {
                    val current = SystemClock.elapsedRealtime()
                    if (running) {
                        accumulated += current - startedAt
                        running = false
                        now = current
                    } else {
                        startedAt = current
                        now = current
                        running = true
                    }
                },
            )
        }
    }
}
