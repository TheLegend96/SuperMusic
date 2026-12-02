package com.music.bitchord.playback

import com.music.bitchord.data.bestpart.BestPartLoopRange
import com.music.bitchord.data.bestpart.BestPartMath
import com.music.bitchord.data.bestpart.UserBestPart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Coordinates looping a listener-marked section ([BestPartLoopRange]) while
 * staying unobtrusive: automatically clears if the track changes, the loop's
 * section is deleted, or the listener seeks away from the section.
 */
object BestPartLoopController {
    private val _activeLoop = MutableStateFlow<BestPartLoopRange?>(null)
    val activeLoop: StateFlow<BestPartLoopRange?> = _activeLoop.asStateFlow()

    @Volatile
    private var wrapSeekPendingTargetMs: Long? = null

    fun toggle(songId: String, part: UserBestPart, durationMs: Long?): BestPartLoopRange? {
        val current = _activeLoop.value
        if (current != null && current.songId == songId && current.partId == part.id) {
            clear()
            return null
        }
        val (start, end) = BestPartMath.sanitizeBounds(part.startMs, part.endMs, durationMs)
        val validEnd = end ?: return null
        val range = BestPartLoopRange(
            songId = songId,
            partId = part.id,
            startMs = start,
            endMs = validEnd,
        )
        wrapSeekPendingTargetMs = null
        _activeLoop.value = range
        return range
    }

    fun updateIfActive(songId: String, part: UserBestPart, durationMs: Long?) {
        val current = _activeLoop.value ?: return
        if (current.songId != songId || current.partId != part.id) return
        val (start, end) = BestPartMath.sanitizeBounds(part.startMs, part.endMs, durationMs)
        val validEnd = end
        if (validEnd == null) {
            clear()
        } else {
            _activeLoop.value = current.copy(startMs = start, endMs = validEnd)
        }
    }

    fun clearIfDeleted(songId: String, partId: String) {
        val current = _activeLoop.value ?: return
        if (current.songId == songId && current.partId == partId) clear()
    }

    fun clearIfSongChanged(activeMediaId: String?) {
        val current = _activeLoop.value ?: return
        if (activeMediaId == null || current.songId != activeMediaId) clear()
    }

    fun markInternalWrapSeek(startMs: Long) {
        wrapSeekPendingTargetMs = startMs
    }

    fun onSeekDiscontinuity(newMediaId: String?, newPositionMs: Long) {
        val current = _activeLoop.value ?: return
        if (newMediaId != current.songId) {
            clear()
            return
        }
        val pending = wrapSeekPendingTargetMs
        if (pending != null && kotlin.math.abs(newPositionMs - pending) <= WRAP_SEEK_TOLERANCE_MS) {
            wrapSeekPendingTargetMs = null
            return
        }
        wrapSeekPendingTargetMs = null
        if (!isInsideLoopWindow(current, newPositionMs)) {
            clear()
        }
    }

    fun shouldWrap(
        loop: BestPartLoopRange?,
        activeMediaId: String?,
        positionMs: Long,
        partyControlsLocked: Boolean,
    ): Boolean {
        if (loop == null || partyControlsLocked) return false
        if (activeMediaId != loop.songId) return false
        return positionMs >= loop.endMs
    }

    fun clear() {
        wrapSeekPendingTargetMs = null
        _activeLoop.value = null
    }

    internal fun isInsideLoopWindow(loop: BestPartLoopRange, positionMs: Long): Boolean =
        positionMs in (loop.startMs - WINDOW_LEAD_GRACE_MS).coerceAtLeast(0L)..(loop.endMs + WINDOW_TAIL_GRACE_MS)

    private const val WINDOW_LEAD_GRACE_MS = 1_000L
    private const val WINDOW_TAIL_GRACE_MS = 500L
    private const val WRAP_SEEK_TOLERANCE_MS = 1_500L
}
