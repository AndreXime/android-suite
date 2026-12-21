package com.suite.gallery

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlin.math.hypot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    mediaGranted: Boolean,
    incomingUri: Uri? = null,
    onIncomingConsumed: () -> Unit = {},
    onRequestMedia: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    var items by remember { mutableStateOf<List<GalleryItem>>(emptyList()) }
    var album by remember { mutableStateOf(ALL_ALBUMS) }
    var viewingIndex by remember { mutableStateOf<Int?>(null) }
    var reload by remember { mutableStateOf(0) }
    var confirmDelete by remember { mutableStateOf<GalleryItem?>(null) }

    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { reload += 1 }

    LaunchedEffect(mediaGranted, reload, incomingUri) {
        var listed = if (mediaGranted) {
            withContext(Dispatchers.IO) { listMedia(context) }
        } else {
            items
        }
        val uri = incomingUri
        if (uri != null) {
            val match = listed.indexOfFirst { it.uri == uri }
            if (match >= 0) {
                viewingIndex = match
            } else {
                listed = listOf(itemFromUri(context, uri)) + listed
                viewingIndex = 0
            }
            album = ALL_ALBUMS
            onIncomingConsumed()
        }
        items = listed
    }

    if (!mediaGranted) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.media_needed), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRequestMedia) { Text(stringResource(R.string.allow_media)) }
            Spacer(Modifier.height(8.dp))
            FilledTonalButton(onClick = onOpenSettings) { Text(stringResource(R.string.open_settings)) }
        }
        return
    }

    val visible = itemsInAlbum(items, album)
    val albums = albumsFrom(items)
    val openIndex = viewingIndex

    if (openIndex != null && visible.isNotEmpty()) {
        ViewerScreen(
            items = visible,
            startIndex = openIndex.coerceIn(0, visible.lastIndex),
            onClose = { viewingIndex = null },
            onShare = { item -> share(context, item) },
            onDelete = { confirmDelete = it },
        )
    } else {
        Scaffold(
            topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = album == ALL_ALBUMS,
                        onClick = { album = ALL_ALBUMS },
                        label = { Text("${stringResource(R.string.all_albums)} (${items.size})") },
                    )
                    albums.forEach { entry ->
                        FilterChip(
                            selected = album == entry.name,
                            onClick = { album = entry.name },
                            label = { Text("${entry.name} (${entry.count})") },
                        )
                    }
                }
                if (visible.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.empty))
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(2.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(visible, key = { "${it.video}:${it.id}" }) { item ->
                            MediaThumb(
                                item = item,
                                onOpen = { viewingIndex = visible.indexOf(item) },
                            )
                        }
                    }
                }
            }
        }
    }

    val pending = confirmDelete
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text(stringResource(R.string.delete_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val request = MediaStore.createDeleteRequest(context.contentResolver, listOf(pending.uri))
                        deleteLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
                        confirmDelete = null
                        viewingIndex = null
                    },
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun MediaThumb(item: GalleryItem, onOpen: () -> Unit) {
    val context = LocalContext.current
    var bitmap by remember(item.uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item.uri) {
        bitmap = withContext(Dispatchers.IO) { loadThumbnail(context, item) }
    }
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .padding(1.dp)
            .clickable(onClick = onOpen)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.BottomEnd,
    ) {
        val preview = bitmap
        if (preview != null) {
            Image(
                bitmap = preview.asImageBitmap(),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (item.video) {
            Text(
                text = formatDuration(item.durationMs),
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .background(Color(0x99000000))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ViewerScreen(
    items: List<GalleryItem>,
    startIndex: Int,
    onClose: () -> Unit,
    onShare: (GalleryItem) -> Unit,
    onDelete: (GalleryItem) -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { items.size })
    val current = items.getOrNull(pagerState.currentPage) ?: return
    BackHandler { onClose() }
    Scaffold(
        containerColor = Color.Black,
        topBar = {
            TopAppBar(
                title = { Text(current.name, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { onShare(current) }) {
                        Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.share))
                    }
                    IconButton(onClick = { onDelete(current) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
                    }
                },
            )
        },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !current.video,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { page ->
            val item = items[page]
            if (item.video) {
                VideoPage(uri = item.uri, active = page == pagerState.currentPage)
            } else {
                PhotoPage(uri = item.uri)
            }
        }
    }
}

@Composable
private fun PhotoPage(uri: Uri) {
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var zoom by remember(uri) { mutableFloatStateOf(1f) }
    LaunchedEffect(uri) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val source = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
                android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val largest = maxOf(info.size.width, info.size.height).coerceAtLeast(1)
                    decoder.setTargetSampleSize(Integer.highestOneBit((largest / 2048).coerceAtLeast(1)))
                }
            }.getOrNull()
        }
        zoom = 1f
    }
    val page = bitmap
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(uri) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var gesture = zoom
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        if (pressed.size >= 2) {
                            val a = pressed[0].position
                            val b = pressed[1].position
                            val previousA = pressed[0].previousPosition
                            val previousB = pressed[1].previousPosition
                            val currentSpan = hypot(a.x - b.x, a.y - b.y)
                            val previousSpan = hypot(previousA.x - previousB.x, previousA.y - previousB.y)
                            if (previousSpan > 0f) {
                                gesture = (gesture * (currentSpan / previousSpan)).coerceIn(1f, 4f)
                                zoom = gesture
                            }
                            pressed.forEach { it.consume() }
                        } else if (pressed.any { it.positionChanged() }) {
                            pressed.forEach { it.consume() }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (page != null) {
            Image(
                bitmap = page.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { scaleX = zoom; scaleY = zoom },
            )
        }
    }
}

@Composable
private fun VideoPage(uri: Uri, active: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    val player = remember(uri) {
        ExoPlayer.Builder(context)
            .setSeekBackIncrementMs(10_000)
            .setSeekForwardIncrementMs(10_000)
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(uri))
                prepare()
            }
    }
    DisposableEffect(uri) {
        onDispose { player.release() }
    }
    DisposableEffect(active) {
        if (active) player.play() else player.pause()
        onDispose { player.pause() }
    }
    DisposableEffect(active) {
        val window = (view.context as Activity).window
        if (active) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            view.keepScreenOn = true
        }
        onDispose {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            view.keepScreenOn = false
        }
    }
    var playing by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var slider by remember { mutableFloatStateOf(0f) }
    var showControls by remember { mutableStateOf(true) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player, active) {
        while (active) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.coerceAtLeast(0L)
            slider = if (duration > 0) position.toFloat() / duration.toFloat() else 0f
            delay(200)
        }
    }
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    this.player = player
                    setBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            update = { it.player = player },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable { showControls = !showControls },
        )
        if (showControls) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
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
                    Text(formatDuration(position), color = Color.White, style = MaterialTheme.typography.bodySmall)
                    Text(formatDuration(duration), color = Color.White, style = MaterialTheme.typography.bodySmall)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { player.seekBack() }) {
                        Icon(
                            Icons.Filled.Replay10,
                            contentDescription = stringResource(R.string.rewind_10),
                            tint = Color.White,
                        )
                    }
                    IconButton(onClick = { if (playing) player.pause() else player.play() }) {
                        Icon(
                            imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(if (playing) R.string.pause else R.string.play),
                            tint = Color.White,
                        )
                    }
                    IconButton(onClick = { player.seekForward() }) {
                        Icon(
                            Icons.Filled.Forward10,
                            contentDescription = stringResource(R.string.forward_10),
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }
}

private fun share(context: android.content.Context, item: GalleryItem) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = item.mime.ifBlank { if (item.video) "video/*" else "image/*" }
        putExtra(Intent.EXTRA_STREAM, item.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = android.content.ClipData.newUri(context.contentResolver, item.name, item.uri)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, context.getString(R.string.share))) }
}
