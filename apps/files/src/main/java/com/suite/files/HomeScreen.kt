package com.suite.files

import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.automirrored.filled.TextSnippet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class ClipboardItem(
    val files: List<File>,
    val cut: Boolean,
)

private enum class NameDialog { Folder, Rename }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    storageGranted: Boolean,
    onRequestAccess: () -> Unit,
) {
    if (!storageGranted) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.storage_needed),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRequestAccess) {
                Text(stringResource(R.string.allow_storage))
            }
        }
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val root = remember { storageRoot() }
    var current by remember { mutableStateOf(root) }
    var entries by remember { mutableStateOf<List<FileEntry>>(emptyList()) }
    var selectedPaths by remember { mutableStateOf(emptySet<String>()) }
    var clipboard by remember { mutableStateOf<ClipboardItem?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf<String?>(null) }
    var nameDialog by remember { mutableStateOf<NameDialog?>(null) }
    var draftName by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(loadFileSettings(context)) }

    fun updateSettings(next: FileSettings) {
        settings = next
        saveFileSettings(context, next)
    }

    fun refresh() {
        reload += 1
    }

    fun runAction(afterSuccess: () -> Unit = {}, block: () -> Unit) {
        scope.launch {
            val error = withContext(Dispatchers.IO) {
                runCatching(block).exceptionOrNull()?.message
            }
            status = error
            selectedPaths = emptySet()
            if (error == null) afterSuccess()
            refresh()
        }
    }

    LaunchedEffect(current, reload, storageGranted, settings) {
        entries = withContext(Dispatchers.IO) {
            listEntries(current, settings.showHidden, settings.sort)
        }
    }

    val selectedEntries = entries.filter { it.file.absolutePath in selectedPaths }

    fun toggleSelection(entry: FileEntry) {
        val path = entry.file.absolutePath
        selectedPaths = if (path in selectedPaths) selectedPaths - path else selectedPaths + path
    }

    BackHandler(enabled = settingsOpen || selectedPaths.isNotEmpty() || current != root) {
        when {
            settingsOpen -> settingsOpen = false
            selectedPaths.isNotEmpty() -> selectedPaths = emptySet()
            else -> parentWithinRoot(current, root)?.let {
                current = it
                selectedPaths = emptySet()
            }
        }
    }

    val shortcuts = remember {
        listOf(
            R.string.storage_root to root,
            R.string.folder_download to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            R.string.folder_documents to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
            R.string.folder_dcim to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
            R.string.folder_pictures to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
        ).filter { it.second.exists() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when {
                            selectedEntries.isNotEmpty() -> pluralStringResource(
                                R.plurals.selected_count,
                                selectedEntries.size,
                                selectedEntries.size,
                            )
                            current == root -> stringResource(R.string.storage_root)
                            else -> current.name
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (current != root) {
                        IconButton(
                            onClick = {
                                current = parentWithinRoot(current, root) ?: root
                                selectedPaths = emptySet()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                            )
                        }
                    }
                },
                actions = {
                    if (clipboard != null) {
                        IconButton(
                            onClick = {
                                val item = clipboard ?: return@IconButton
                                runAction(afterSuccess = { clipboard = null }) {
                                    item.files.forEach { file ->
                                        if (item.cut) moveEntry(file, current) else copyEntry(file, current)
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentPaste,
                                contentDescription = stringResource(R.string.paste),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            draftName = ""
                            nameDialog = NameDialog.Folder
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CreateNewFolder,
                            contentDescription = stringResource(R.string.new_folder),
                        )
                    }
                    IconButton(onClick = { settingsOpen = true }) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = stringResource(R.string.settings),
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (selectedEntries.isNotEmpty()) {
                val single = selectedEntries.singleOrNull()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .navigationBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    IconButton(
                        onClick = {
                            clipboard = ClipboardItem(selectedEntries.map { it.file }, cut = false)
                            selectedPaths = emptySet()
                        },
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.copy))
                    }
                    IconButton(
                        onClick = {
                            clipboard = ClipboardItem(selectedEntries.map { it.file }, cut = true)
                            selectedPaths = emptySet()
                        },
                    ) {
                        Icon(Icons.Filled.ContentCut, contentDescription = stringResource(R.string.cut))
                    }
                    IconButton(
                        enabled = single != null,
                        onClick = {
                            draftName = single?.name.orEmpty()
                            nameDialog = NameDialog.Rename
                        },
                    ) {
                        Icon(Icons.Filled.DriveFileRenameOutline, contentDescription = stringResource(R.string.rename))
                    }
                    IconButton(onClick = { pendingDelete = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                shortcuts.forEach { (label, folder) ->
                    FilterChip(
                        selected = current.canonicalFile == folder.canonicalFile,
                        onClick = {
                            current = folder.canonicalFile
                            selectedPaths = emptySet()
                        },
                        label = { Text(stringResource(label)) },
                    )
                }
            }
            if (status != null) {
                Text(
                    text = status ?: stringResource(R.string.action_failed),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            if (entries.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.empty_folder))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(entries, key = { it.file.absolutePath }) { entry ->
                        val chosen = entry.file.absolutePath in selectedPaths
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (chosen) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                )
                                .combinedClickable(
                                    onClick = {
                                        status = null
                                        when {
                                            selectedPaths.isNotEmpty() -> toggleSelection(entry)
                                            entry.directory -> {
                                                current = entry.file
                                                selectedPaths = emptySet()
                                            }
                                            else -> {
                                                runCatching { openFile(context, entry.file) }
                                                    .onFailure { status = it.message }
                                            }
                                        }
                                    },
                                    onLongClick = { toggleSelection(entry) },
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            EntryLeading(entry)
                            Column(modifier = Modifier.padding(start = 14.dp)) {
                                Text(
                                    text = entry.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (entry.directory) {
                                        formatModified(entry.modified)
                                    } else {
                                        "${formatSize(entry.size)}  ${formatModified(entry.modified)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val dialog = nameDialog
    if (dialog != null) {
        AlertDialog(
            onDismissRequest = { nameDialog = null },
            title = {
                Text(stringResource(if (dialog == NameDialog.Folder) R.string.new_folder else R.string.rename))
            },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    label = {
                        Text(stringResource(if (dialog == NameDialog.Folder) R.string.folder_name else R.string.new_name))
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = draftName
                        nameDialog = null
                        if (dialog == NameDialog.Folder) {
                            runAction { createFolder(current, name) }
                        } else {
                            val target = selectedEntries.singleOrNull()?.file
                            if (target != null) runAction { renameEntry(target, name) }
                        }
                    },
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { nameDialog = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (pendingDelete && selectedEntries.isNotEmpty()) {
        val deleting = selectedEntries
        AlertDialog(
            onDismissRequest = { pendingDelete = false },
            title = {
                Text(
                    if (deleting.size == 1) {
                        stringResource(R.string.delete_title, deleting.first().name)
                    } else {
                        stringResource(R.string.delete_many, deleting.size)
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = false
                        runAction { deleting.forEach { deleteEntry(it.file) } }
                    },
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    SettingsDrawer(
        open = settingsOpen,
        settings = settings,
        onSettings = { updateSettings(it) },
        onClose = { settingsOpen = false },
    )
    }
}

@Composable
private fun SettingsDrawer(
    open: Boolean,
    settings: FileSettings,
    onSettings: (FileSettings) -> Unit,
    onClose: () -> Unit,
) {
    if (!open) return
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
                .clickable(onClick = onClose),
        )
        Surface(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(300.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.settings),
                style = MaterialTheme.typography.headlineSmall,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.show_hidden),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = settings.showHidden,
                    onCheckedChange = { onSettings(settings.copy(showHidden = it)) },
                )
            }
            Text(
                text = stringResource(R.string.sort_by),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SortChip(
                    label = stringResource(R.string.sort_name),
                    selected = settings.sort.field == SortField.Name,
                    onClick = { onSettings(settings.copy(sort = settings.sort.copy(field = SortField.Name))) },
                )
                SortChip(
                    label = stringResource(R.string.sort_date),
                    selected = settings.sort.field == SortField.Date,
                    onClick = { onSettings(settings.copy(sort = settings.sort.copy(field = SortField.Date))) },
                )
                SortChip(
                    label = stringResource(R.string.sort_size),
                    selected = settings.sort.field == SortField.Size,
                    onClick = { onSettings(settings.copy(sort = settings.sort.copy(field = SortField.Size))) },
                )
            }
            Text(
                text = stringResource(R.string.sort_order),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SortChip(
                    label = stringResource(R.string.sort_ascending),
                    selected = settings.sort.ascending,
                    onClick = { onSettings(settings.copy(sort = settings.sort.copy(ascending = true))) },
                )
                SortChip(
                    label = stringResource(R.string.sort_descending),
                    selected = !settings.sort.ascending,
                    onClick = { onSettings(settings.copy(sort = settings.sort.copy(ascending = false))) },
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.folders_first),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = settings.sort.foldersFirst,
                    onCheckedChange = {
                        onSettings(settings.copy(sort = settings.sort.copy(foldersFirst = it)))
                    },
                )
            }
            TextButton(
                onClick = onClose,
                modifier = Modifier.padding(top = 16.dp),
            ) {
                Text(stringResource(R.string.close_settings))
            }
        }
        }
    }
}

@Composable
private fun EntryLeading(entry: FileEntry) {
    val kind = fileKind(entry.name, entry.directory)
    val context = LocalContext.current
    if (kind == FileKind.Image || kind == FileKind.Apk) {
        var preview by remember(entry.file.absolutePath, entry.modified) {
            mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
        }
        LaunchedEffect(entry.file.absolutePath, entry.modified) {
            preview = withContext(Dispatchers.IO) {
                val bitmap = if (kind == FileKind.Image) {
                    loadImagePreview(entry.file)
                } else {
                    loadApkIcon(context, entry.file)
                }
                bitmap?.asImageBitmap()
            }
        }
        val bitmap = preview
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = entry.name,
                contentScale = if (kind == FileKind.Image) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp)),
            )
            return
        }
    }
    Icon(
        imageVector = iconFor(kind),
        contentDescription = if (entry.directory) stringResource(R.string.folder) else entry.name,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(28.dp),
    )
}

private fun iconFor(kind: FileKind) = when (kind) {
    FileKind.Folder -> Icons.Filled.Folder
    FileKind.Image -> Icons.Filled.Image
    FileKind.Video -> Icons.Filled.Movie
    FileKind.Audio -> Icons.Filled.AudioFile
    FileKind.Pdf -> Icons.Filled.PictureAsPdf
    FileKind.Text -> Icons.AutoMirrored.Filled.TextSnippet
    FileKind.Document -> Icons.Filled.Description
    FileKind.Spreadsheet -> Icons.Filled.TableChart
    FileKind.Archive -> Icons.Filled.FolderZip
    FileKind.Apk -> Icons.Filled.Android
    FileKind.Code -> Icons.Filled.Code
    FileKind.Other -> Icons.AutoMirrored.Filled.InsertDriveFile
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
    )
}
