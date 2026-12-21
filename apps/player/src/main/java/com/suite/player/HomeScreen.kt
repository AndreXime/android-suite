package com.suite.player

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    incomingUri: Uri?,
    onIncomingConsumed: () -> Unit,
) {
    val context = LocalContext.current
    var saved by remember { mutableStateOf(loadSaved(context)) }
    var current by remember { mutableStateOf<MediaEntry?>(null) }
    var sessionPlayer by remember { mutableStateOf<Player?>(null) }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) openMedia(context, uri) { entry ->
            current = entry
        }
    }

    LaunchedEffect(incomingUri) {
        val uri = incomingUri ?: return@LaunchedEffect
        openMedia(context, uri) { entry ->
            current = entry
        }
        onIncomingConsumed()
    }

    DisposableEffect(Unit) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                runCatching { future.get() }.getOrNull()?.let { sessionPlayer = it }
            },
            ContextCompat.getMainExecutor(context),
        )
        onDispose {
            sessionPlayer = null
            MediaController.releaseFuture(future)
        }
    }

    LaunchedEffect(sessionPlayer) {
        val bound = sessionPlayer ?: return@LaunchedEffect
        if (current == null && bound.mediaItemCount > 0 && bound.playbackState != Player.STATE_IDLE) {
            bound.currentMediaItem?.let { current = entryFrom(it) }
        }
    }

    LaunchedEffect(current) {
        if (current != null && Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(current?.uri, sessionPlayer) {
        val bound = sessionPlayer ?: return@LaunchedEffect
        val entry = current ?: return@LaunchedEffect
        if (bound.currentMediaItem?.mediaId != entry.uri) {
            bound.setMediaItem(mediaItemFor(entry))
            bound.prepare()
            bound.play()
        }
    }

    fun leavePlayer() {
        current = null
    }

    BackHandler(enabled = current != null) {
        leavePlayer()
    }

    val playingNow = current
    if (playingNow == null) {
        HomePane(
            saved = saved,
            onOpen = { entry ->
                current = entry
            },
            onPick = { picker.launch(arrayOf("audio/*")) },
            onUnsave = { entry ->
                forgetSaved(context, entry.uri)
                saved = loadSaved(context)
            },
        )
    } else {
        val bound = sessionPlayer
        if (bound != null) {
            PlayerPane(
            entry = playingNow,
            player = bound,
            savedOnHome = isSaved(saved, playingNow.uri),
            onBack = { leavePlayer() },
            onToggleSave = {
                if (isSaved(saved, playingNow.uri)) {
                    forgetSaved(context, playingNow.uri)
                } else {
                    persistReadAccess(context, Uri.parse(playingNow.uri))
                    rememberSaved(context, playingNow)
                }
                saved = loadSaved(context)
            },
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    }
}

private fun openMedia(
    context: android.content.Context,
    uri: Uri,
    onReady: (MediaEntry) -> Unit,
) {
    persistReadAccess(context, uri)
    val mime = mimeFor(context, uri)
    val title = displayName(context, uri, uri.lastPathSegment.orEmpty())
    if (mediaKind(mime, title) == MediaKind.Video) return
    val entry = MediaEntry(uri.toString(), title, mime, System.currentTimeMillis())
    onReady(entry)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomePane(
    saved: List<MediaEntry>,
    onOpen: (MediaEntry) -> Unit,
    onPick: () -> Unit,
    onUnsave: (MediaEntry) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onPick) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.open_file),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (saved.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.empty_saved), style = MaterialTheme.typography.titleMedium)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(saved, key = { it.uri }) { entry ->
                    MediaRow(entry = entry, onOpen = onOpen, onUnsave = { onUnsave(entry) })
                }
            }
        }
    }
}

@Composable
private fun MediaRow(
    entry: MediaEntry,
    onOpen: (MediaEntry) -> Unit,
    onUnsave: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable { onOpen(entry) }
            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.AudioFile,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Column(modifier = Modifier.padding(start = 14.dp).weight(1f)) {
            Text(entry.title.ifBlank { entry.uri }, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.audio),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (onUnsave != null) {
            IconButton(onClick = onUnsave) {
                Icon(
                    imageVector = Icons.Filled.Bookmark,
                    contentDescription = stringResource(R.string.unpin_home),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerPane(
    entry: MediaEntry,
    player: Player,
    savedOnHome: Boolean,
    onBack: () -> Unit,
    onToggleSave: () -> Unit,
) {
    var playing by remember { mutableStateOf(player.isPlaying) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var slider by remember { mutableFloatStateOf(0f) }
    var error by remember { mutableStateOf<String?>(null) }
    val view = LocalView.current

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }

            override fun onPlayerError(exception: PlaybackException) {
                error = exception.localizedMessage
                    ?: view.context.getString(R.string.playback_error)
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.coerceAtLeast(0L)
            slider = if (duration > 0) position.toFloat() / duration.toFloat() else 0f
            delay(200)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(entry.title.ifBlank { stringResource(R.string.app_name) }) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = onToggleSave) {
                        Icon(
                            imageVector = if (savedOnHome) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = stringResource(
                                if (savedOnHome) R.string.unpin_home else R.string.pin_home,
                            ),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            if (error != null) {
                Text(
                    text = error ?: stringResource(R.string.playback_error),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.AudioFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(72.dp),
                )
            }
            Spacer(Modifier.height(20.dp))
            Slider(
                value = slider.coerceIn(0f, 1f),
                onValueChange = { value ->
                    slider = value
                    if (duration > 0) player.seekTo((value * duration).toLong())
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(formatClock(position), style = MaterialTheme.typography.bodySmall)
                Text(formatClock(duration), style = MaterialTheme.typography.bodySmall)
            }
            TransportRow(
                playing = playing,
                tint = MaterialTheme.colorScheme.onSurface,
                onRewind = { player.seekBack() },
                onTogglePlay = { if (playing) player.pause() else player.play() },
                onForward = { player.seekForward() },
            )
        }
    }
}

@Composable
private fun TransportRow(
    playing: Boolean,
    tint: Color,
    onRewind: () -> Unit,
    onTogglePlay: () -> Unit,
    onForward: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onRewind) {
            Icon(
                imageVector = Icons.Filled.Replay10,
                contentDescription = stringResource(R.string.rewind_10),
                tint = tint,
            )
        }
        IconButton(onClick = onTogglePlay) {
            Icon(
                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = stringResource(if (playing) R.string.pause else R.string.play),
                tint = tint,
            )
        }
        IconButton(onClick = onForward) {
            Icon(
                imageVector = Icons.Filled.Forward10,
                contentDescription = stringResource(R.string.forward_10),
                tint = tint,
            )
        }
    }
}

private fun formatClock(millis: Long): String {
    val total = (millis / 1000).toInt()
    val minutes = total / 60
    val seconds = total % 60
    return "%d:%02d".format(minutes, seconds)
}
