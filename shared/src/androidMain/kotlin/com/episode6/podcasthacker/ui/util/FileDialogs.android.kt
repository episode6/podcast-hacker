package com.episode6.podcasthacker.ui.util

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.episode6.podcasthacker.coroutines.ioDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.Path
import java.io.File
import java.io.IOException

// Storage Access Framework pickers: no storage permissions needed, and the user chooses
// the location. SAF dialogs are system ui with no title of ours, so [title] is unused.
// Stream io hops to the io dispatcher; callbacks land back on Main.

@Composable
internal actual fun rememberFileImportLauncher(title: String, onImport: (String) -> Unit): (() -> Unit)? {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnImport by rememberUpdatedState(onImport)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult // user cancelled
        scope.launch {
            val text = withContext(ioDispatcher) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                }.getOrNull()
            }
            text?.let { currentOnImport(it) }
        }
    }
    // no type filter: exported files (.opml especially) rarely carry a mime type the
    // picker could match on
    return { launcher.launch(arrayOf("*/*")) }
}

@Composable
internal actual fun rememberFileExportLauncher(
    title: String,
    fileName: String,
    mimeType: String,
    content: () -> String,
): (() -> Unit)? {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentContent by rememberUpdatedState(content)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mimeType)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult // user cancelled
        val text = currentContent()
        scope.launch {
            withContext(ioDispatcher) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(text.encodeToByteArray()) }
                }
            }
        }
    }
    return { launcher.launch(fileName) }
}

@Composable
internal actual fun rememberFileCopyLauncher(
    title: String,
    mimeType: String,
    onFailure: () -> Unit,
): ((source: Path, fileName: String) -> Unit)? {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnFailure by rememberUpdatedState(onFailure)
    // saveable: the activity can be recreated while the picker is in front of it
    var pendingSource by rememberSaveable { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mimeType)) { uri ->
        val source = pendingSource
        pendingSource = null
        if (uri == null || source == null) return@rememberLauncherForActivityResult // user cancelled
        scope.launch {
            // the copy is blocking io, so leaving the screen doesn't cut it short
            val result = withContext(ioDispatcher) {
                runCatching { context.copyToDocument(File(source), uri) }
            }
            if (result.isFailure) currentOnFailure()
        }
    }
    return { source, fileName ->
        pendingSource = source.toString()
        launcher.launch(fileName)
    }
}

private fun Context.copyToDocument(source: File, uri: Uri) {
    var outputOpened = false
    try {
        source.inputStream().use { input ->
            // "wt" truncates: the user may have picked an existing, longer file
            val output = contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Can't open $uri")
            outputOpened = true
            output.use { input.copyTo(it) }
        }
    } catch (e: Exception) {
        // remove the partial copy, or the empty document the picker created — but not an
        // existing file the user picked, if we failed before touching it
        runCatching {
            if (outputOpened || isEmptyDocument(uri)) DocumentsContract.deleteDocument(contentResolver, uri)
        }
        throw e
    }
}

private fun Context.isEmptyDocument(uri: Uri): Boolean =
    contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize == 0L } ?: false
