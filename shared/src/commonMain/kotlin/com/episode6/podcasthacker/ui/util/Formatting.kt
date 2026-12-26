package com.episode6.podcasthacker.ui.util

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Instant

private val shortDateFormat = LocalDate.Format {
    monthName(MonthNames.ENGLISH_ABBREVIATED)
    char(' ')
    day(padding = Padding.NONE)
    char(',')
    char(' ')
    year()
}

/** e.g. `Jun 2, 2026` in the device's time zone. */
internal fun Instant.formatShortDate(): String =
    shortDateFormat.format(toLocalDateTime(TimeZone.currentSystemDefault()).date)

/** e.g. `1h 2m`, `42m`, or `55s` for sub-minute runtimes. */
internal fun Duration.formatRuntime(): String = when {
    inWholeHours > 0 -> "${inWholeHours}h ${inWholeMinutes % 60}m"
    inWholeMinutes > 0 -> "${inWholeMinutes}m"
    else -> "${inWholeSeconds}s"
}

/** Seek-bar style timestamp: `1:02:33` with hours, `12:33` without. */
internal fun Duration.formatTimestamp(): String {
    val hours = inWholeHours
    val minutes = inWholeMinutes % 60
    val seconds = inWholeSeconds % 60
    return when {
        hours > 0 -> "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
        else -> "$minutes:${seconds.toString().padStart(2, '0')}"
    }
}

/** `Jun 2, 2026 · 1h 2m` — either side optional; null when both are missing. */
internal fun episodeSubtitle(pubDate: Instant?, duration: Duration?): String? =
    listOfNotNull(pubDate?.formatShortDate(), duration?.formatRuntime())
        .takeIf { it.isNotEmpty() }
        ?.joinToString(" · ")

private val fileNameUnsafeChars = Regex("""[\\/:*?"<>|\p{Cc}]+""")
private val whitespaceRuns = Regex("""\s+""")

/** Most filesystems cap names at 255 bytes; leaves room for a picker's " (1)" suffix. */
private const val MAX_FILE_NAME_BYTES = 200

/**
 * Human-readable name for an exported episode file, e.g. `My Podcast - Episode 1.mp3`,
 * with characters that any supported platform's filesystem rejects replaced.
 */
internal fun episodeFileName(podcastTitle: String?, episodeTitle: String): String {
    val name = listOfNotNull(podcastTitle, episodeTitle)
        .map { it.replace(whitespaceRuns, " ").replace(fileNameUnsafeChars, "_").trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" - ")
        .truncateToUtf8Bytes(MAX_FILE_NAME_BYTES)
        .trim(' ', '.') // leading dots hide files
        .ifEmpty { "episode" }
    return "$name.mp3"
}

private fun String.truncateToUtf8Bytes(maxBytes: Int): String {
    var result = this
    while (result.encodeToByteArray().size > maxBytes) {
        // never split a surrogate pair
        result = result.dropLast(if (result.last().isLowSurrogate()) 2 else 1)
    }
    return result
}
