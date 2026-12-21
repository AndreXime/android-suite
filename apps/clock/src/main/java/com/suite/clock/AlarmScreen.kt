package com.suite.clock

import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AlarmScreen(
    alarms: List<Alarm>,
    alarmDao: AlarmDao,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editor by remember { mutableStateOf<AlarmEditor?>(null) }
    var pendingDelete by remember { mutableStateOf<Alarm?>(null) }
    var permissionEpoch by remember { mutableIntStateOf(0) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permissionEpoch++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(alarms) {
        while (true) {
            now = System.currentTimeMillis()
            delay(15_000)
        }
    }

    val exactAlarmsAllowed = remember(permissionEpoch) {
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }
    val notificationsAllowed = remember(permissionEpoch) {
        NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 ||
                context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED)
    }

    LaunchedEffect(exactAlarmsAllowed, alarms) {
        if (!exactAlarmsAllowed) return@LaunchedEffect
        alarms.filter { it.enabled }.forEach { AlarmScheduler.schedule(context, it) }
    }

    val nextAt = nextEnabledAlarmAt(alarms, now, ZoneId.systemDefault())
    val status = when {
        alarms.isEmpty() -> stringResource(R.string.empty_alarms)
        nextAt == null -> stringResource(R.string.alarms_disabled)
        else -> stringResource(R.string.alarm_rings_in, formatPortugueseDuration(nextAt - now))
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!exactAlarmsAllowed) {
                Text(
                    text = stringResource(R.string.exact_alarm_warning),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                        .clickable {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                .setData(Uri.parse("package:${context.packageName}"))
                            runCatching { context.startActivity(intent) }
                        },
                )
            }
            if (!notificationsAllowed) {
                Text(
                    text = stringResource(R.string.notification_warning),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                        .clickable {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            runCatching { context.startActivity(intent) }
                        },
                )
            }
            Text(
                text = status,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 28.dp, end = 28.dp, top = 36.dp, bottom = 28.dp),
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(alarms, key = { it.id }) { alarm ->
                    AlarmCard(
                        alarm = alarm,
                        onToggle = { enabled ->
                            scope.launch {
                                val updated = alarm.copy(enabled = enabled)
                                alarmDao.upsert(updated)
                                if (enabled) AlarmScheduler.schedule(context, updated)
                                else AlarmScheduler.cancel(context, updated)
                            }
                        },
                        onEdit = { editor = AlarmEditor(alarm) },
                        onDelete = { pendingDelete = alarm },
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 22.dp, bottom = 22.dp)
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .combinedClickable(onClick = { editor = AlarmEditor(null) }),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.add_alarm),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
        }
    }

    val editing = editor
    if (editing != null) {
        val picker = rememberTimePickerState(
            initialHour = editing.alarm?.hour ?: 7,
            initialMinute = editing.alarm?.minute ?: 0,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { editor = null },
            title = {
                Text(stringResource(if (editing.alarm == null) R.string.new_alarm else R.string.edit_alarm))
            },
            text = { TimePicker(state = picker) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val hour = picker.hour
                        val minute = picker.minute
                        val existing = editing.alarm
                        editor = null
                        scope.launch {
                            if (existing == null) {
                                val id = alarmDao.upsert(Alarm(hour = hour, minute = minute, enabled = true))
                                AlarmScheduler.schedule(
                                    context,
                                    Alarm(id = id, hour = hour, minute = minute, enabled = true),
                                )
                            } else {
                                val updated = existing.copy(hour = hour, minute = minute)
                                alarmDao.upsert(updated)
                                if (updated.enabled) AlarmScheduler.schedule(context, updated)
                            }
                        }
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { editor = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    val deleting = pendingDelete
    if (deleting != null) {
        val label = "%02d:%02d".format(deleting.hour, deleting.minute)
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.delete_alarm_title)) },
            text = { Text(stringResource(R.string.delete_alarm_body, label)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        scope.launch {
                            AlarmScheduler.cancel(context, deleting)
                            alarmDao.delete(deleting)
                        }
                    },
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AlarmCard(
    alarm: Alarm,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(colors.surfaceContainerHigh)
            .combinedClickable(onClick = onEdit, onLongClick = onDelete)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .alpha(if (alarm.enabled) 1f else 0.55f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "%02d:%02d".format(alarm.hour, alarm.minute),
                color = colors.onSurface,
                fontSize = 40.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = stringResource(R.string.alarm_daily),
                color = colors.onSurfaceVariant,
                fontSize = 14.sp,
            )
        }
        Switch(checked = alarm.enabled, onCheckedChange = onToggle)
    }
}

private data class AlarmEditor(val alarm: Alarm?)
