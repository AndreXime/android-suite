package com.suite.tube

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    initialUrl: String,
    onSharedConsumed: () -> Unit,
) {
    val context = LocalContext.current
    var url by remember { mutableStateOf("") }
    var source by remember { mutableStateOf(DownloadSource.Youtube) }
    var kind by remember { mutableStateOf(DownloadKind.Video) }
    var quality by remember { mutableStateOf(VideoQuality.Hd) }
    var status by remember { mutableStateOf<String?>(null) }
    val download by DownloadSession.state.collectAsStateWithLifecycle()
    val engineReady by YoutubeReady.ready.collectAsStateWithLifecycle()
    val engineError by YoutubeReady.error.collectAsStateWithLifecycle()

    LaunchedEffect(initialUrl) {
        if (initialUrl.isNotBlank()) {
            url = initialUrl
            source = sourceForUrl(initialUrl)
            onSharedConsumed()
        }
    }

    val running = download is DownloadUiState.Running && !(download as DownloadUiState.Running).paused
    val parsedUrl = extractMediaUrl(url)
    val youtubeMode = source == DownloadSource.Youtube
    val canStart = parsedUrl != null && !running && (
        !youtubeMode || (engineReady && engineError == null)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.url_label)) },
                placeholder = {
                    Text(
                        stringResource(
                            if (youtubeMode) R.string.url_hint_youtube else R.string.url_hint_link,
                        ),
                    )
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = source == DownloadSource.Direct,
                    onClick = { source = DownloadSource.Direct },
                    label = { Text(stringResource(R.string.source_link)) },
                )
                FilterChip(
                    selected = source == DownloadSource.Youtube,
                    onClick = { source = DownloadSource.Youtube },
                    label = { Text(stringResource(R.string.source_youtube)) },
                )
            }
            if (youtubeMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = kind == DownloadKind.Video,
                        onClick = { kind = DownloadKind.Video },
                        label = { Text(stringResource(R.string.kind_video)) },
                    )
                    FilterChip(
                        selected = kind == DownloadKind.Audio,
                        onClick = { kind = DownloadKind.Audio },
                        label = { Text(stringResource(R.string.kind_audio)) },
                    )
                }
                if (kind == DownloadKind.Video) {
                    Text(stringResource(R.string.quality), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QualityChip(VideoQuality.Best, quality) { quality = it }
                        QualityChip(VideoQuality.FullHd, quality) { quality = it }
                        QualityChip(VideoQuality.Hd, quality) { quality = it }
                        QualityChip(VideoQuality.Sd, quality) { quality = it }
                    }
                }
            }
            Button(
                enabled = canStart,
                onClick = {
                    val media = extractMediaUrl(url)
                    if (media == null) {
                        status = context.getString(R.string.need_url)
                        return@Button
                    }
                    url = media
                    status = null
                    DownloadService.start(
                        context,
                        media,
                        media,
                        kind,
                        quality,
                        source,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(
                        if (youtubeMode && !engineReady) R.string.download_loading else R.string.download,
                    ),
                )
            }
            if (youtubeMode && engineError != null) {
                Text(
                    engineError ?: stringResource(R.string.fetch_failed),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            when (val current = download) {
                is DownloadUiState.Running -> {
                    LinearProgressIndicator(
                        progress = { (current.progress / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(current.line.ifBlank { stringResource(R.string.download_running) })
                    if (current.direct && !current.paused) {
                        TextButton(
                            onClick = {
                                context.startService(
                                    Intent(context, DownloadService::class.java)
                                        .setAction(DownloadService.ACTION_PAUSE),
                                )
                            },
                        ) {
                            Text(stringResource(R.string.pause))
                        }
                    }
                    if (current.direct && current.paused) {
                        TextButton(
                            onClick = {
                                DownloadService.start(
                                    context,
                                    current.url,
                                    current.title,
                                    DownloadKind.Video,
                                    VideoQuality.Best,
                                    DownloadSource.Direct,
                                )
                            },
                        ) {
                            Text(stringResource(R.string.resume))
                        }
                    }
                    TextButton(
                        onClick = {
                            context.startService(
                                Intent(context, DownloadService::class.java)
                                    .setAction(DownloadService.ACTION_CANCEL),
                            )
                        },
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                }
                is DownloadUiState.Done -> {
                    Text(stringResource(R.string.download_done))
                    if (current.uri != null) {
                        TextButton(
                            onClick = {
                                val view = Intent(Intent.ACTION_VIEW)
                                    .setDataAndType(
                                        current.uri,
                                        context.contentResolver.getType(current.uri) ?: "video/*",
                                    )
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                runCatching { context.startActivity(view) }
                            },
                        ) {
                            Text(stringResource(R.string.open))
                        }
                    }
                }
                is DownloadUiState.Failed -> Text(
                    current.message,
                    color = MaterialTheme.colorScheme.error,
                )
                DownloadUiState.Idle -> Unit
            }
            if (status != null) {
                Text(status ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun QualityChip(
    value: VideoQuality,
    selected: VideoQuality,
    onSelect: (VideoQuality) -> Unit,
) {
    val label = when (value) {
        VideoQuality.Best -> stringResource(R.string.quality_best)
        VideoQuality.FullHd -> stringResource(R.string.quality_1080)
        VideoQuality.Hd -> stringResource(R.string.quality_720)
        VideoQuality.Sd -> stringResource(R.string.quality_480)
    }
    FilterChip(
        selected = selected == value,
        onClick = { onSelect(value) },
        label = { Text(label) },
    )
}
