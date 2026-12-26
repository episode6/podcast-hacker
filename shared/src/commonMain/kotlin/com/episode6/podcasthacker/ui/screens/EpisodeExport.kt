package com.episode6.podcasthacker.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.episode6.podcasthacker.data.model.DownloadState
import com.episode6.podcasthacker.data.model.Episode
import com.episode6.podcasthacker.inject.LocalAppGraph
import com.episode6.podcasthacker.store.EpisodeDownloadStatus
import com.episode6.podcasthacker.ui.util.episodeFileName
import com.episode6.podcasthacker.ui.util.rememberFileCopyLauncher

/**
 * Saves a copy of a downloaded episode's file wherever the user picks, or null on
 * platforms without file dialogs. Call at screen level, not per row: the picker's result
 * has to find its way back even if the row has scrolled out of composition. Failures
 * surface in an alert dialog.
 */
@Composable
internal fun rememberEpisodeExporter(): ((episode: Episode, podcastTitle: String?) -> Unit)? {
    val downloads = LocalAppGraph.current.downloadsRepository
    var showFailure by remember { mutableStateOf(false) }
    val copyFile = rememberFileCopyLauncher(
        title = "Export episode",
        mimeType = "audio/mpeg",
        onFailure = { showFailure = true },
    )
    if (showFailure) {
        AlertDialog(
            onDismissRequest = { showFailure = false },
            title = { Text("Export failed") },
            text = { Text("The episode file couldn't be saved.") },
            confirmButton = { TextButton(onClick = { showFailure = false }) { Text("OK") } },
        )
    }
    if (copyFile == null) return null
    return { episode, podcastTitle ->
        if (downloads.downloadedFileExists(episode.guid)) {
            copyFile(
                downloads.downloadFilePath(episode.guid),
                episodeFileName(podcastTitle = podcastTitle, episodeTitle = episode.title),
            )
        } else {
            showFailure = true
        }
    }
}

/** Only a settled download is exportable: a re-download may be rewriting the file. */
internal fun Episode.isExportable(downloadStatus: EpisodeDownloadStatus?): Boolean =
    downloadState == DownloadState.Downloaded &&
        (downloadStatus == null || downloadStatus is EpisodeDownloadStatus.Failure)

/**
 * The clickable row shared by the episode lists. A non-null [onExport] adds a long-press
 * menu offering to export the episode's file.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EpisodeRowContainer(
    onClick: () -> Unit,
    onExport: (() -> Unit)?,
    content: @Composable RowScope.() -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClickLabel = "More options".takeIf { onExport != null },
                    onLongClick = if (onExport != null) ({ menuOpen = true }) else null,
                )
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
        DropdownMenu(
            expanded = menuOpen && onExport != null,
            onDismissRequest = { menuOpen = false },
        ) {
            DropdownMenuItem(
                text = { Text("Export file") },
                onClick = {
                    menuOpen = false
                    onExport?.invoke()
                },
            )
        }
    }
}
