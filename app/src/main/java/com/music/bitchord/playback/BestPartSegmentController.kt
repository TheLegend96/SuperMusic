package com.music.bitchord.playback

import androidx.media3.common.MediaItem
import com.music.bitchord.data.bestpart.ActiveBestPartSegment
import com.music.bitchord.data.bestpart.BestPartMath
import com.music.bitchord.data.bestpart.UserBestPart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks segment-only playback for items queued from Library → Best parts.
 *
 * Every new track with a saved Best Part starts in segment mode
 * (`playFullSong = false`) and automatically advances once playback reaches
 * [ActiveBestPartSegment.endMs], unless the listener toggles full-song mode for
 * the current track or scrubs past `endMs`.
 */
object BestPartSegmentController {
    private val _activeSegment = MutableStateFlow<ActiveBestPartSegment?>(null)
    val activeSegment: StateFlow<ActiveBestPartSegment?> = _activeSegment.asStateFlow()

    @Volatile
    private var completedInstanceKey: String? = null

    fun syncFromMediaItem(mediaItem: MediaItem?) {
        val songId = mediaItem?.mediaId?.takeIf { it.isNotBlank() }
        val partId = mediaItem?.bestPartId
        val startMs = mediaItem?.bestPartStartMs
        if (songId == null || partId == null || startMs == null) {
            completedInstanceKey = null
            _activeSegment.value = null
            return
        }
        val normalizedStart = startMs.coerceAtLeast(0L)
        val normalizedEnd = mediaItem.bestPartEndMs?.takeIf { it > normalizedStart }
        val next = ActiveBestPartSegment(
            queueEntryId = mediaItem.queueEntryId,
            songId = songId,
            partId = partId,
            label = mediaItem.bestPartLabel,
            startMs = normalizedStart,
            endMs = normalizedEnd,
            playFullSong = false,
        )
        val current = _activeSegment.value
        if (current != null &&
            current.instanceKey == next.instanceKey &&
            current.startMs == next.startMs &&
            current.endMs == next.endMs
        ) {
            return
        }
        completedInstanceKey = null
        _activeSegment.value = next
    }

    fun setPlayFullSong(playFullSong: Boolean): ActiveBestPartSegment? {
        val current = _activeSegment.value ?: return null
        val updated = current.copy(playFullSong = playFullSong)
        completedInstanceKey = null
        _activeSegment.value = updated
        return updated
    }

    fun isFullSongActiveFor(mediaItem: MediaItem?): Boolean {
        val current = _activeSegment.value ?: return false
        return mediaItem?.mediaId == current.songId && current.playFullSong
    }

    fun markCompletedIfMatching(segment: ActiveBestPartSegment): Boolean {
        if (completedInstanceKey == segment.instanceKey) return false
        completedInstanceKey = segment.instanceKey
        return true
    }

    fun clearCompletedMarker() {
        completedInstanceKey = null
    }

    fun onSeekDiscontinuity(activeMediaId: String?, positionMs: Long) {
        val current = _activeSegment.value ?: return
        if (activeMediaId != current.songId) return
        if (BestPartMath.shouldSwitchToFullSongOnSeek(current, activeMediaId, positionMs)) {
            _activeSegment.value = current.copy(playFullSong = true)
            completedInstanceKey = null
        }
    }

    fun refreshIfUpdated(songId: String, part: UserBestPart, durationMs: Long?) {
        val current = _activeSegment.value ?: return
        if (current.songId != songId || current.partId != part.id) return
        val (start, end) = BestPartMath.sanitizeBounds(part.startMs, part.endMs, durationMs)
        _activeSegment.value = current.copy(
            label = part.label,
            startMs = start,
            endMs = end,
        )
        completedInstanceKey = null
    }

    fun clearIfDeleted(songId: String, partId: String) {
        val current = _activeSegment.value ?: return
        if (current.songId == songId && current.partId == partId) {
            clear()
        }
    }

    fun clear() {
        completedInstanceKey = null
        _activeSegment.value = null
    }
}
