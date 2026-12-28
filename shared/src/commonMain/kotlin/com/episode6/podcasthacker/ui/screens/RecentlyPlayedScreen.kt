package com.episode6.podcasthacker.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import com.episode6.podcasthacker.data.model.DownloadState
import com.episode6.podcasthacker.inject.LocalAppGraph
import com.episode6.podcasthacker.store.DeleteDownload
import com.episode6.podcasthacker.store.DownloadEpisode
import com.episode6.podcasthacker.store.PlayEpisode
import com.episode6.podcasthacker.store.TogglePlayPause
import com.episode6.podcasthacker.ui.nav.EpisodeDetailRoute
import com.episode6.podcasthacker.ui.nowplaying.MiniPlayerSpacer
import com.episode6.podcasthacker.ui.util.formatShortDate
import com.episode6.podcasthacker.ui.util.stateOf

/**
 * Every episode ever played in the app, most recent play first. Rows resume playback
 * (pause, for the episode currently playing) or delete the downloaded file; deleting
 * keeps the episode's row (and its play history), it only frees the disk space. Without
 * a downloaded file the play button becomes a (re-)download button — kept in the accent
 * color while the rest of the row greys out. While a download runs the row shows the
 * same detail as the episode-list rows: a queued icon while waiting for a download
 * slot, then a progress bar — determinate with byte progress, indeterminate while
 * starting and while tacita is cutting ads. Long-pressing a downloaded episode offers to
 * export its file.
 */
@Composable
internal fun RecentlyPlayedScreen(navController: NavController) {
    val store = LocalAppGraph.current.appStore
    val played by store.stateOf {
        episodesByFeed.values.flatten()
            .filter { it.lastPlayed != null }
            .sortedByDescending { it.lastPlayed }
    }
    val podcastsByFeed by store.stateOf { subscriptions.associateBy { it.feedUrl } }

    val exportEpisode = rememberEpisodeExporter()

    ScreenScaffold(title = "Recently Played", navController = navController) {
        if (played.isEmpty()) {
            Text(
                "Nothing played yet",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(played, key = { it.guid }) { episode ->
                val isPlaying by store.stateOf {
                    nowPlaying?.episodeGuid == episode.guid && nowPlaying?.isPlaying == true
                }
                val downloadStatus by store.stateOf { downloads[episode.guid] }
                CrossShowEpisodeRow(
                    episode = episode,
                    subtitle = listOfNotNull(
                        podcastsByFeed[episode.feedUrl]?.title,
                        episode.lastPlayed?.let { "Played ${it.formatShortDate()}" },
                        "↓ downloaded".takeIf { episode.downloadState == DownloadState.Downloaded },
                    ).joinToString(" · "),
                    artworkUrl = podcastsByFeed[episode.feedUrl]?.artworkUrl,
                    isPlaying = isPlaying,
                    downloadStatus = downloadStatus,
                    onClick = {
                        navController.navigate(
                            EpisodeDetailRoute(feedUrl = episode.feedUrl, episodeGuid = episode.guid)
                        )
                    },
                    onResume = { store.dispatch(PlayEpisode(episode.guid)) },
                    onPause = { store.dispatch(TogglePlayPause) },
                    onDownload = { store.dispatch(DownloadEpisode(episode.guid)) },
                    onDeleteFile = { store.dispatch(DeleteDownload(episode.guid)) },
                    onExport = exportEpisode
                        ?.takeIf { episode.isExportable(downloadStatus) }
                        ?.let { export -> { export(episode, podcastsByFeed[episode.feedUrl]?.title) } },
                )
                HorizontalDivider()
            }
            item(key = "mini-player-spacer") { MiniPlayerSpacer() }
        }
    }
}
