package com.suite.pdf

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(
    incomingUri: Uri?,
    onIncomingConsumed: () -> Unit,
) {
    val context = LocalContext.current
    var session by remember { mutableStateOf<PdfSession?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingUri = uri
    }

    LaunchedEffect(incomingUri) {
        if (incomingUri != null) {
            pendingUri = incomingUri
            onIncomingConsumed()
        }
    }

    LaunchedEffect(pendingUri) {
        val uri = pendingUri ?: return@LaunchedEffect
        loading = true
        error = null
        val opened = runCatching {
            withContext(Dispatchers.IO) { PdfSession.open(context, uri) }
        }
        opened.onSuccess {
            session = it
            loading = false
        }.onFailure {
            session = null
            loading = false
            error = context.getString(R.string.open_failed)
        }
        pendingUri = null
    }

    DisposableEffect(session) {
        onDispose { session?.close() }
    }

    val current = session
    if (current == null) {
        PickerScreen(
            loading = loading,
            error = error,
            onOpen = { picker.launch(arrayOf("application/pdf")) },
        )
    } else {
        BackHandler { session = null }
        ReaderScreen(session = current)
    }
}

@Composable
private fun PickerScreen(
    loading: Boolean,
    error: String?,
    onOpen: () -> Unit,
) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 48.dp, bottom = 24.dp),
            )
            Button(onClick = onOpen, enabled = !loading) {
                Text(stringResource(if (loading) R.string.opening else R.string.open_pdf))
            }
            if (error != null) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun ReaderScreen(session: PdfSession) {
    val pagerState = rememberPagerState(pageCount = { session.pageCount })
    var pageZoomed by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage) {
        pageZoomed = false
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .systemBarsPadding(),
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !pageZoomed,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            PdfPage(
                session = session,
                index = page,
                active = page == pagerState.currentPage,
                onZoomed = { zoomed ->
                    if (page == pagerState.currentPage) pageZoomed = zoomed
                },
            )
        }
        Text(
            text = stringResource(R.string.page_counter, pagerState.currentPage + 1, session.pageCount),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp),
        )
    }
}

@Composable
private fun PdfPage(
    session: PdfSession,
    index: Int,
    active: Boolean,
    onZoomed: (Boolean) -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        val widthPx = constraints.maxWidth
        val heightPx = constraints.maxHeight
        var zoom by remember(index) { mutableFloatStateOf(1f) }
        var renderedZoom by remember(index) { mutableFloatStateOf(1f) }
        var offset by remember(index) { mutableStateOf(Offset.Zero) }
        var bitmap by remember(index, widthPx) { mutableStateOf<android.graphics.Bitmap?>(null) }
        val zoomedNow by rememberUpdatedState(zoom > 1.01f)
        val latestZoom by rememberUpdatedState(zoom)
        val latestOffset by rememberUpdatedState(offset)

        LaunchedEffect(active) {
            if (!active) {
                zoom = 1f
                renderedZoom = 1f
                offset = Offset.Zero
                onZoomed(false)
            }
        }
        LaunchedEffect(index, widthPx, renderedZoom) {
            if (widthPx > 0) {
                val renderWidth = (widthPx * renderedZoom).toInt().coerceIn(widthPx.coerceAtLeast(1), 2048)
                bitmap = withContext(Dispatchers.Default) { session.render(index, renderWidth) }
            }
        }

        val page = bitmap
        if (page != null) {
            val contentHeight = page.height * (widthPx.toFloat() / page.width.toFloat())
            val tallerThanScreen = contentHeight > heightPx && zoom <= 1.01f
            val image = @Composable {
                Image(
                    bitmap = page.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = offset.x
                            translationY = offset.y
                        },
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(index, widthPx, heightPx) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var gestureZoom = latestZoom
                            var gestureOffset = latestOffset
                            var previousDistance = 0f
                            var previousCentroid = Offset.Zero
                            var pinching = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) {
                                    if (pinching || gestureZoom > 1.01f) {
                                        val settled = if (gestureZoom < 1.02f) 1f else gestureZoom
                                        zoom = settled
                                        offset = if (settled == 1f) Offset.Zero else gestureOffset
                                        renderedZoom = settled.coerceAtMost(2.5f)
                                        onZoomed(settled > 1.01f)
                                    }
                                    break
                                }
                                if (pressed.size >= 2) {
                                    val first = pressed[0].position
                                    val second = pressed[1].position
                                    val distance = hypot(first.x - second.x, first.y - second.y)
                                    val centroid = Offset((first.x + second.x) / 2f, (first.y + second.y) / 2f)
                                    if (previousDistance > 0f && distance > 0f) {
                                        gestureZoom = (gestureZoom * (distance / previousDistance)).coerceIn(1f, 4f)
                                        gestureOffset = clampOffset(
                                            offset = gestureOffset + (centroid - previousCentroid),
                                            zoom = gestureZoom,
                                            viewWidth = widthPx.toFloat(),
                                            viewHeight = heightPx.toFloat(),
                                            contentWidth = widthPx.toFloat(),
                                            contentHeight = contentHeight,
                                        )
                                        zoom = gestureZoom
                                        offset = gestureOffset
                                        onZoomed(gestureZoom > 1.01f)
                                    }
                                    previousDistance = distance
                                    previousCentroid = centroid
                                    pinching = true
                                    pressed.forEach { it.consume() }
                                } else if (zoomedNow || pinching || gestureZoom > 1.01f) {
                                    val change = pressed.first()
                                    if (change.positionChanged()) {
                                        gestureOffset = clampOffset(
                                            offset = gestureOffset + (change.position - change.previousPosition),
                                            zoom = gestureZoom,
                                            viewWidth = widthPx.toFloat(),
                                            viewHeight = heightPx.toFloat(),
                                            contentWidth = widthPx.toFloat(),
                                            contentHeight = contentHeight,
                                        )
                                        offset = gestureOffset
                                        change.consume()
                                    }
                                } else {
                                    previousDistance = 0f
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (tallerThanScreen) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        image()
                    }
                } else {
                    image()
                }
            }
        }
    }
}

private fun clampOffset(
    offset: Offset,
    zoom: Float,
    viewWidth: Float,
    viewHeight: Float,
    contentWidth: Float,
    contentHeight: Float,
): Offset {
    if (zoom <= 1.01f) return Offset.Zero
    val maxX = ((contentWidth * zoom) - viewWidth).coerceAtLeast(0f) / 2f
    val maxY = ((contentHeight * zoom) - viewHeight).coerceAtLeast(0f) / 2f
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY),
    )
}
