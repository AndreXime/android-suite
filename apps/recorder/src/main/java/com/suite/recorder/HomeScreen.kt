package com.suite.recorder

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    micGranted: Boolean,
    onRequestMic: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val session by RecordingSession.state.collectAsStateWithLifecycle()
    var recordings by remember { mutableStateOf<List<Recording>>(emptyList()) }
    var playingUri by remember { mutableStateOf<Uri?>(null) }
    var renameTarget by remember { mutableStateOf<Recording?>(null) }
    var deleteTarget by remember { mutableStateOf<Recording?>(null) }
    var draftName by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload, session) {
        if (session is RecordingUi.Idle || session is RecordingUi.Failed) {
            recordings = withContext(Dispatchers.IO) { listRecordings(context) }
        }
    }

    if (!micGranted) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.mic_needed), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRequestMic) { Text(stringResource(R.string.allow_mic)) }
            Spacer(Modifier.height(8.dp))
            FilledTonalButton(onClick = onOpenSettings) { Text(stringResource(R.string.open_settings)) }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    if (session !is RecordingUi.Active) {
                        IconButton(onClick = { RecordingService.start(context, defaultRecordingTitle()) }) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = stringResource(R.string.record),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (val current = session) {
                is RecordingUi.Active -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            current.title,
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            formatElapsed(current.elapsedMs),
                            style = MaterialTheme.typography.displaySmall,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                        Text(stringResource(if (current.paused) R.string.paused else R.string.recording))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 16.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    RecordingService.send(
                                        context,
                                        if (current.paused) RecordingService.ACTION_RESUME else RecordingService.ACTION_PAUSE,
                                    )
                                },
                            ) {
                                Text(stringResource(if (current.paused) R.string.resume else R.string.pause))
                            }
                            Button(onClick = { RecordingService.send(context, RecordingService.ACTION_STOP) }) {
                                Text(stringResource(R.string.stop))
                            }
                        }
                    }
                }
                is RecordingUi.Failed -> {
                    Text(
                        current.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                RecordingUi.Idle -> Unit
            }
            if (recordings.isEmpty() && session is RecordingUi.Idle) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.empty))
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(recordings, key = { it.id }) { item ->
                        RecordingRow(
                            recording = item,
                            playing = playingUri == item.uri,
                            onTogglePlay = {
                                playingUri = if (playingUri == item.uri) null else item.uri
                            },
                            onRename = {
                                renameTarget = item
                                draftName = item.title
                            },
                            onDelete = { deleteTarget = item },
                        )
                    }
                }
            }
        }
    }

    val playbackUri = playingUri
    if (playbackUri != null) {
        PlaybackEffect(context = context, uri = playbackUri, onEnded = { playingUri = null })
    }

    val renaming = renameTarget
    if (renaming != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(stringResource(R.string.rename)) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text(stringResource(R.string.name_label)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        renameRecording(context, renaming.uri, draftName)
                        renameTarget = null
                        reload += 1
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    val deleting = deleteTarget
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.delete_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (playingUri == deleting.uri) playingUri = null
                        deleteRecording(context, deleting.uri)
                        deleteTarget = null
                        reload += 1
                    },
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun RecordingRow(
    recording: Recording,
    playing: Boolean,
    onTogglePlay: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val added = DateFormat.getDateTimeInstance(
        DateFormat.SHORT,
        DateFormat.SHORT,
        Locale.forLanguageTag("pt-BR"),
    ).format(Date(recording.addedAt))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTogglePlay)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onTogglePlay) {
            Icon(
                imageVector = if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                contentDescription = stringResource(if (playing) R.string.stop else R.string.play),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(recording.title, style = MaterialTheme.typography.titleMedium)
            Text(
                "${formatElapsed(recording.durationMs)} · $added",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onRename) {
            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.rename))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
        }
    }
}

@Composable
private fun PlaybackEffect(context: Context, uri: Uri, onEnded: () -> Unit) {
    DisposableEffect(uri) {
        val player = MediaPlayer().apply {
            setDataSource(context, uri)
            setOnCompletionListener { onEnded() }
            prepare()
            start()
        }
        onDispose {
            runCatching {
                player.stop()
                player.release()
            }
        }
    }
}
