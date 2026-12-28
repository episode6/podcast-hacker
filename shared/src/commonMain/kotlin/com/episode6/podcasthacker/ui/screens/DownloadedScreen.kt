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
import com.episode6.podcasthacker.inject.LocalAppGraph
import com.episode6.podcasthacker.store.DeleteDownload
import com.episode6.podcasthacker.store.DownloadEpisode
import com.episode6.podcasthacker.store.PlayEpisode
import com.episode6.podcasthacker.store.TogglePlayPause
import com.episode6.podcasthacker.ui.nav.EpisodeDetailRoute
import com.episode6.podcasthacker.ui.nowplaying.MiniPlayerSpacer
import com.episode6.podcasthacker.ui.util.episodeSubtitle
import com.episode6.podcasthacker.ui.util.stateOf

/**
 * Every downloaded episode from every show, newest release first. Rows play (pause, for
 * the episode currently playing) or delete the downloaded file; a deleted episode leaves
 * the list, since the list is exactly the files on disk. Long-pressing a row offers to
 * export its file.
 */
@Composable
internal fun DownloadedScreen(navController: NavController) {
    val store = LocalAppGraph.current.appStore
    val downloaded by store.stateOf { downloadedEpisodes() }
    val podcastsByFeed by store.stateOf { subscriptions.associateBy { it.feedUrl } }

    val exportEpisode = rememberEpisodeExporter()

    ScreenScaffold(title = "Downloaded", navController = navController) {
        if (downloaded.isEmpty()) {
            Text(
                "No downloaded episodes",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(downloaded, key = { it.guid }) { episode ->
                val isPlaying by store.stateOf {
                    nowPlaying?.episodeGuid == episode.guid && nowPlaying?.isPlaying == true
                }
                val downloadStatus by store.stateOf { downloads[episode.guid] }
                CrossShowEpisodeRow(
                    episode = episode,
                    subtitle = listOfNotNull(
                        podcastsByFeed[episode.feedUrl]?.title,
                        episodeSubtitle(episode.pubDate, episode.duration),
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
