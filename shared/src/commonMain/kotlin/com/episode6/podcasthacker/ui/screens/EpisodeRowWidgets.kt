package com.episode6.podcasthacker.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.episode6.podcasthacker.data.model.DownloadState
import com.episode6.podcasthacker.data.model.Episode
import com.episode6.podcasthacker.store.EpisodeDownloadStatus
import com.episode6.podcasthacker.ui.util.AppIcons

internal val EPISODE_ROW_ICON_SIZE = 32.dp

/** Deliberately not a button: a queued episode has no action yet, the icon just marks
 * it as waiting for one of the download slots. Sized like the buttons so rows don't
 * jump as states change. */
@Composable
internal fun EpisodeRowQueuedIcon() {
    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = AppIcons.Schedule,
            contentDescription = "Queued",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(EPISODE_ROW_ICON_SIZE),
        )
    }
}

@Composable
internal fun EpisodeRowProgress(percentComplete: Float? = null) {
    // matches the buttons' min touch-target height so rows don't jump as states change
    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        if (percentComplete == null) {
            CircularProgressIndicator(Modifier.size(24.dp))
        } else {
            CircularProgressIndicator(
                progress = { percentComplete },
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/**
 * The row shared by the cross-show episode lists (Recently Played, Downloaded): artwork,
 * title, a caller-built subtitle, then a play/pause control (a download button without a
 * file, download progress while one runs) and a delete-file button.
 */
@Composable
internal fun CrossShowEpisodeRow(
    episode: Episode,
    subtitle: String,
    artworkUrl: String?,
    isPlaying: Boolean,
    downloadStatus: EpisodeDownloadStatus?,
    onClick: () -> Unit,
    onResume: () -> Unit,
    onPause: () -> Unit,
    onDownload: () -> Unit,
    onDeleteFile: () -> Unit,
    onExport: (() -> Unit)?,
) {
    val downloaded = episode.downloadState == DownloadState.Downloaded
    EpisodeRowContainer(onClick = onClick, onExport = onExport) {
        AsyncImage(
            model = artworkUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                episode.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        when (downloadStatus) {
            EpisodeDownloadStatus.Queued -> EpisodeRowQueuedIcon()
            EpisodeDownloadStatus.Starting,
            EpisodeDownloadStatus.CuttingAds,
            EpisodeDownloadStatus.Finishing -> EpisodeRowProgress()
            is EpisodeDownloadStatus.Downloading -> EpisodeRowProgress(downloadStatus.percentComplete)
            is EpisodeDownloadStatus.Failure, null ->
                if (downloaded) {
                    RowIconButton(
                        icon = if (isPlaying) AppIcons.Pause else AppIcons.Play,
                        contentDescription =
                            if (isPlaying) "Pause" else if (episode.lastPlayed != null) "Resume" else "Play",
                        enabled = true,
                        onClick = if (isPlaying) onPause else onResume,
                    )
                } else {
                    RowIconButton(
                        icon = AppIcons.Download,
                        contentDescription = "Download",
                        enabled = true,
                        onClick = onDownload,
                    )
                }
        }
        RowIconButton(
            icon = AppIcons.Delete,
            contentDescription = "Delete file",
            enabled = downloaded,
            onClick = onDeleteFile,
        )
    }
}

/** 32dp icon buttons matching the episode-list rows in PodcastDetailScreen. */
@Composable
private fun RowIconButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            },
            modifier = Modifier.size(EPISODE_ROW_ICON_SIZE),
        )
    }
}
