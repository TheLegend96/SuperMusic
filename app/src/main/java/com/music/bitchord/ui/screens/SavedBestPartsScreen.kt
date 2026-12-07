package com.music.bitchord.ui.screens

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.OfflinePlaylists
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.bestpart.ActiveBestPartSegment
import com.music.bitchord.data.bestpart.BestPartLibrary
import com.music.bitchord.data.bestpart.BestPartMath
import com.music.bitchord.data.bestpart.SavedBestPartEntry
import com.music.bitchord.data.bestpart.UserBestPartsStore
import com.music.bitchord.data.listentogether.ListenTogether
import com.music.bitchord.data.listentogether.partyQueueIndexOf
import com.music.bitchord.data.model.PlaybackSourceType
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.spotify.LocalPlaylistStore
import com.music.bitchord.download.Downloads
import com.music.bitchord.playback.BestPartSegmentController
import com.music.bitchord.playback.LastPlayed
import com.music.bitchord.playback.QueueCoordinator
import com.music.bitchord.playback.QueueSource
import com.music.bitchord.playback.bestPartId
import com.music.bitchord.playback.playBestParts
import com.music.bitchord.playback.playSongs
import com.music.bitchord.ui.components.PAGE_GUTTER
import com.music.bitchord.ui.components.SearchPlayingBars
import com.music.bitchord.ui.components.thumbnailBorder
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun rememberActiveBestPartSegment(): ActiveBestPartSegment? {
    val activeSegment by BestPartSegmentController.activeSegment.collectAsStateWithLifecycle()
    return activeSegment
}

fun toggleBestPartFullSongPlayback(
    controller: MediaController?,
    songId: String,
) {
    val c = controller ?: return
    val current = BestPartSegmentController.activeSegment.value ?: return
    if (current.songId != songId) return
    val nextFullSong = !current.playFullSong
    val updated = BestPartSegmentController.setPlayFullSong(nextFullSong) ?: return
    if (!nextFullSong) {
        val pos = c.currentPosition
        val endMs = updated.endMs
        if (pos < updated.startMs || (endMs != null && pos >= endMs)) {
            c.seekTo(updated.startMs)
        }
        if (!c.isPlaying) c.play()
    }
}

@Composable
fun rememberActiveBestPartId(controller: MediaController?): String? {
    var activeBestPartId by remember(controller) { mutableStateOf(controller?.currentMediaItem?.bestPartId) }
    DisposableEffect(controller) {
        val listener = controller?.let { ctrl ->
            object : Player.Listener {
                override fun onEvents(p: Player, events: Player.Events) {
                    activeBestPartId = p.currentMediaItem?.bestPartId
                }
            }.also {
                activeBestPartId = ctrl.currentMediaItem?.bestPartId
                ctrl.addListener(it)
            }
        }
        onDispose {
            listener?.let { controller?.removeListener(it) }
        }
    }
    return activeBestPartId
}

@Composable
fun rememberSavedBestParts(
    currentSong: Song?,
    queueSongs: List<Song>,
    historySongs: List<Song>,
): List<SavedBestPartEntry> {
    val context = LocalContext.current
    val userBestParts by UserBestPartsStore.all.collectAsStateWithLifecycle()
    val userBestPartMetadata by UserBestPartsStore.metadata.collectAsStateWithLifecycle()
    val localPlaylists by LocalPlaylistStore.playlists.collectAsStateWithLifecycle()
    val offlinePlaylists by OfflinePlaylists.playlists.collectAsStateWithLifecycle()
    var hydratedSongs by remember { mutableStateOf<Map<String, Song>>(emptyMap()) }
    val attemptedIds = remember { mutableSetOf<String>() }

    val fallbackSongs = remember(
        userBestParts.keys,
        userBestPartMetadata,
        currentSong,
        queueSongs,
        localPlaylists,
        offlinePlaylists,
        historySongs,
        hydratedSongs,
    ) {
        val neededIds = userBestParts.keys - userBestPartMetadata.keys
        if (neededIds.isEmpty()) {
            emptyMap()
        } else {
            val found = HashMap<String, Song>(neededIds.size)
            currentSong?.takeIf { it.videoId in neededIds }?.let { found[it.videoId] = it }
            for (song in queueSongs) {
                if (song.videoId in neededIds && song.videoId !in found) found[song.videoId] = song
            }
            for (playlist in localPlaylists) {
                for (song in playlist.songs) {
                    if (song.videoId in neededIds && song.videoId !in found) found[song.videoId] = song
                }
            }
            for (playlist in offlinePlaylists) {
                for (song in playlist.songs) {
                    if (song.videoId in neededIds && song.videoId !in found) found[song.videoId] = song
                }
            }
            for (song in historySongs) {
                if (song.videoId in neededIds && song.videoId !in found) found[song.videoId] = song
            }
            for ((id, song) in hydratedSongs) {
                if (id in neededIds && id !in found) found[id] = song
            }
            found
        }
    }

    LaunchedEffect(userBestParts.keys, userBestPartMetadata) {
        val missingIds = userBestParts.keys.filter { id ->
            id !in userBestPartMetadata && id !in fallbackSongs && id !in attemptedIds
        }
        if (missingIds.isEmpty()) return@LaunchedEffect
        val resolved = resolveLegacyBestPartSongs(context, missingIds)
        attemptedIds += missingIds
        if (resolved.isNotEmpty()) {
            hydratedSongs = hydratedSongs + resolved
        }
    }

    return remember(userBestParts, userBestPartMetadata, fallbackSongs) {
        BestPartLibrary.buildEntries(userBestParts) { id ->
            userBestPartMetadata[id]?.toSong() ?: fallbackSongs[id]
        }
    }
}

private suspend fun resolveLegacyBestPartSongs(
    context: Context,
    missingIds: List<String>,
): Map<String, Song> = withContext(Dispatchers.IO) {
    val found = LinkedHashMap<String, Song>()
    val wanted = missingIds.toMutableSet()
    Downloads.getDownloadedSongs(context).forEach { song ->
        if (song.videoId in wanted) {
            found[song.videoId] = song
            wanted.remove(song.videoId)
        }
    }
    LastPlayed.load()?.songs?.forEach { song ->
        if (song.videoId in wanted) {
            found[song.videoId] = song
            wanted.remove(song.videoId)
        }
    }
    for (id in wanted.toList()) {
        if (id.startsWith("local:") || id.startsWith("webdav:") || id.startsWith("smb:")) continue
        val fetched = runCatching { YtMusicRepository.trackLinks(id).getOrNull() }.getOrNull()
        if (fetched != null && fetched.title.isNotBlank()) {
            found[id] = fetched.copy(videoId = id)
        }
    }
    found.values.forEach { song -> UserBestPartsStore.ensureMetadata(song) }
    found
}

fun launchBestPartsPlayback(
    scope: CoroutineScope,
    controller: MediaController?,
    refusedByHost: () -> Boolean,
    bestPartsLabel: String,
    entries: List<SavedBestPartEntry>,
    startIndex: Int,
) {
    val target = entries.getOrNull(startIndex) ?: return
    scope.launch {
        if (refusedByHost()) return@launch
        val c = controller ?: return@launch
        val source = QueueSource(bestPartsLabel, PlaybackSourceType.BEST_PARTS)
        if (ListenTogether.state.value.inParty) {
            val party = ListenTogether.state.value
            val partyQueue = party.queue.items
            val partyIndex = partyQueueIndexOf(party.queue, party.playback, party.playback.track?.videoId)
            val upcomingPartyTracks = if (partyIndex >= 0) {
                partyQueue.drop(partyIndex + 1)
            } else {
                emptyList()
            }
            val timeline = QueueCoordinator.buildPartyPlaybackQueue(
                tappedSong = target.song,
                source = source,
                upcomingPartyTracks = upcomingPartyTracks,
            )
            c.playSongs(timeline, 0, startPositionMs = target.part.startMs.coerceAtLeast(0L))
        } else {
            c.playBestParts(entries, startIndex, source = source)
        }
    }
}

private data class IndexedBestPartEntry(
    val flatIndex: Int,
    val entry: SavedBestPartEntry,
)

private data class GroupedBestPartSong(
    val song: Song,
    val items: List<IndexedBestPartEntry>,
)

@Composable
fun SavedBestPartsScreen(
    entries: List<SavedBestPartEntry>,
    listState: LazyListState,
    activeSongId: String?,
    activeBestPartId: String?,
    isPlaying: Boolean,
    onPlayFromIndex: (Int) -> Unit,
    onShuffleAll: () -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onRemovePart: (SavedBestPartEntry) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val groupedSongs = remember(entries) {
        val groups = LinkedHashMap<String, Pair<Song, MutableList<IndexedBestPartEntry>>>()
        entries.forEachIndexed { flatIndex, entry ->
            val bucket = groups.getOrPut(entry.song.videoId) { entry.song to mutableListOf() }
            bucket.second += IndexedBestPartEntry(flatIndex = flatIndex, entry = entry)
        }
        groups.values.map { (song, items) -> GroupedBestPartSong(song = song, items = items) }
    }

    if (entries.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(horizontal = PAGE_GUTTER),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(36.dp),
                )
                Text(
                    text = stringResource(R.string.saved_best_parts_empty),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.saved_best_parts_empty_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        item(key = "summary_header") {
            val songCount = groupedSongs.size
            val partCount = entries.size
            val summaryText = when {
                partCount == 1 && songCount == 1 -> stringResource(R.string.saved_best_parts_summary_single)
                songCount == 1 -> stringResource(R.string.saved_best_parts_summary_one_song, partCount)
                else -> stringResource(R.string.saved_best_parts_summary, partCount, songCount)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PAGE_GUTTER, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BestPartActionPill(
                        icon = Icons.Rounded.PlayArrow,
                        label = stringResource(R.string.play),
                        filled = true,
                        onClick = { onPlayFromIndex(0) },
                        modifier = Modifier.weight(1f),
                    )
                    BestPartActionPill(
                        icon = Icons.Rounded.Shuffle,
                        label = stringResource(R.string.shuffle),
                        filled = false,
                        onClick = onShuffleAll,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        items(
            items = groupedSongs,
            key = { group -> "group:${group.song.videoId}" },
        ) { group ->
            SavedBestPartSongCard(
                group = group,
                activeSongId = activeSongId,
                activeBestPartId = activeBestPartId,
                isPlaying = isPlaying,
                onPlayFromIndex = onPlayFromIndex,
                onSongMoreClick = { onSongMoreClick(group.song) },
                onRemovePart = onRemovePart,
                modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun BestPartActionPill(
    icon: ImageVector,
    label: String,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val containerColor = if (filled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    val contentColor = if (filled) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderModifier = if (filled) {
        Modifier
    } else {
        Modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f),
            shape = CircleShape,
        )
    }
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(containerColor)
            .then(borderModifier)
            .clickable {
                haptics.play(Haptic.Resume)
                onClick()
            }
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SavedBestPartSongCard(
    group: GroupedBestPartSong,
    activeSongId: String?,
    activeBestPartId: String?,
    isPlaying: Boolean,
    onPlayFromIndex: (Int) -> Unit,
    onSongMoreClick: () -> Unit,
    onRemovePart: (SavedBestPartEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = group.song
    val firstIndex = group.items.first().flatIndex
    val isSongCurrent = song.videoId == activeSongId
    val defaultPartLabel = stringResource(R.string.best_part_my_part_default)
    val numberedPartFormat = stringResource(R.string.best_part_my_part_numbered)
    val cardShape = RoundedCornerShape(16.dp)
    val artShape = RoundedCornerShape(8.dp)
    val borderColor = if (isSongCurrent) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
            .border(width = 0.5.dp, color = borderColor, shape = cardShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { onPlayFromIndex(firstIndex) },
                    onLongClick = onSongMoreClick,
                )
                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(artShape)
                    .thumbnailBorder(artShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                AsyncImage(
                    model = song.thumbnailUrl.artworkAt(ROW_ART_PX),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (isSongCurrent && isPlaying) {
                    SearchPlayingBars(Modifier.align(Alignment.Center))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isSongCurrent) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onBackground
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = buildString {
                    if (song.artist.isNotBlank()) append(song.artist)
                    val duration = song.durationText?.takeIf { it.isNotBlank() }
                    if (duration != null) {
                        if (isNotEmpty()) append(" · ")
                        append(duration)
                    }
                }
                if (subtitle.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onSongMoreClick) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = stringResource(R.string.saved_best_parts_song_actions),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.10f),
        )

        group.items.forEachIndexed { idx, item ->
            val entry = item.entry
            val label = entry.displayLabel(defaultPartLabel) { number ->
                numberedPartFormat.replace("%1\$d", number.toString())
            }
            val timeRange = BestPartMath.formatRangeMs(entry.part.startMs, entry.part.endMs)
            val startText = BestPartMath.formatTimestampMs(entry.part.startMs)
            val isPartCurrent = if (activeBestPartId != null) {
                entry.part.id == activeBestPartId
            } else {
                isSongCurrent && entry.partNumberInSong == 1
            }

            SavedVerseRow(
                label = label,
                timeRange = timeRange,
                startText = startText,
                isCurrent = isPartCurrent,
                isPlaying = isPlaying && isPartCurrent,
                onPlay = { onPlayFromIndex(item.flatIndex) },
                onRemove = { onRemovePart(entry) },
            )

            if (idx < group.items.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 48.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SavedVerseRow(
    label: String,
    timeRange: String,
    startText: String,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val activeColor = MaterialTheme.colorScheme.primary
    val leadingIcon = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .combinedClickable(
                onClick = onPlay,
                onLongClick = { menuExpanded = true },
            )
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (isCurrent) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = if (isCurrent) activeColor else MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (isCurrent) {
                        activeColor.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = timeRange,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = if (isCurrent) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.more),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.saved_best_parts_play_verse, startText)) },
                    leadingIcon = {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    },
                    onClick = {
                        menuExpanded = false
                        onPlay()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.saved_best_parts_remove_part)) },
                    leadingIcon = {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                    },
                    onClick = {
                        menuExpanded = false
                        onRemove()
                    },
                )
            }
        }
    }
}
