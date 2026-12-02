package com.music.bitchord.data.bestpart

import kotlinx.serialization.Serializable
import kotlin.math.abs

/**
 * How an automatic best part was detected for a track.
 *
 * Kept distinct from user-saved [UserBestPart] entries so listeners always keep
 * both the app's suggestion and their own saved sections—even when both fall
 * in the same part of a song.
 */
enum class AutoBestPartSource {
    /** Derived from YouTube's "Most replayed" intensity curve. */
    HEATMAP,

    /** Derived from the earliest repeated chorus in synced lyrics. */
    LYRICS,
}

/** A read-only best part suggested automatically by the app. */
data class AutoBestPart(
    val startMs: Long,
    val source: AutoBestPartSource,
)

/**
 * A listener-saved moment or section inside a song.
 *
 * Identified by [id] rather than timestamp so multiple markers can coexist
 * even within the exact same section (or alongside [AutoBestPart]).
 */
@Serializable
data class UserBestPart(
    val id: String,
    val startMs: Long,
    val endMs: Long? = null,
    val label: String? = null,
    val createdAt: Long = 0L,
) {
    val hasRange: Boolean
        get() = endMs != null && endMs >= startMs + BestPartMath.MIN_SECTION_SPAN_MS

    /** Human-readable start timestamp or `start – end` section span in `m:ss` format. */
    fun formatRange(): String {
        val end = endMs
        return if (end != null && end >= startMs + BestPartMath.MIN_SECTION_SPAN_MS) {
            "${BestPartMath.formatTimestampMs(startMs)} – ${BestPartMath.formatTimestampMs(end)}"
        } else {
            BestPartMath.formatTimestampMs(startMs)
        }
    }
}

/** Combined best-part state for a song: app suggestion plus saved user markers. */
data class SongBestParts(
    val auto: AutoBestPart? = null,
    val user: List<UserBestPart> = emptyList(),
)

/** Active section loop while playing inside [songId]. */
data class BestPartLoopRange(
    val songId: String,
    val partId: String,
    val startMs: Long,
    val endMs: Long,
)

/** On-disk JSON wrapper for persisted user-saved best parts across tracks. */
@Serializable
data class StoredUserBestParts(
    val version: Int = 1,
    val songs: Map<String, List<UserBestPart>> = emptyMap(),
)

/** Pure cross-platform helpers for sorting, clamping, nudging, and formatting best parts. */
object BestPartMath {
    const val MIN_SECTION_SPAN_MS = 1_000L
    const val SEEK_END_GUARD_MS = 250L
    const val SAME_SECTION_THRESHOLD_MS = 10_000L

    /** Sorts custom markers chronologically, breaking ties by creation order then [UserBestPart.id]. */
    fun sortedUserParts(parts: List<UserBestPart>): List<UserBestPart> =
        parts.sortedWith(compareBy<UserBestPart>({ it.startMs }, { it.createdAt }, { it.id }))

    /**
     * Clamps [startMs] and optional [endMs] within a track of [durationMs] (when known).
     * Drops [endMs] if it does not span at least [MIN_SECTION_SPAN_MS] past the clamped start.
     */
    fun sanitizeBounds(
        startMs: Long,
        endMs: Long?,
        durationMs: Long?,
    ): Pair<Long, Long?> {
        val validDuration = durationMs?.takeIf { it > 0L }
        val maxStart = validDuration?.let { (it - SEEK_END_GUARD_MS).coerceAtLeast(0L) }
        val clampedStart = if (maxStart != null) startMs.coerceIn(0L, maxStart) else startMs.coerceAtLeast(0L)
        val rawEnd = endMs ?: return clampedStart to null
        val clampedEnd = if (validDuration != null) rawEnd.coerceAtMost(validDuration) else rawEnd
        return if (clampedEnd >= clampedStart + MIN_SECTION_SPAN_MS) {
            clampedStart to clampedEnd
        } else {
            clampedStart to null
        }
    }

    fun normalizeLabel(label: String?): String? =
        label?.trim()?.take(48)?.takeIf { it.isNotEmpty() }

    /** Moves [currentMs] by [deltaMs] while keeping it inside valid track bounds. */
    fun nudgeMs(currentMs: Long, deltaMs: Long, durationMs: Long?): Long {
        val (clamped, _) = sanitizeBounds(currentMs + deltaMs, null, durationMs)
        return clamped
    }

    /** True when [userStartMs] sits in the same neighborhood as [autoStartMs]. */
    fun isNearAuto(userStartMs: Long, autoStartMs: Long?): Boolean =
        autoStartMs != null && abs(userStartMs - autoStartMs) <= SAME_SECTION_THRESHOLD_MS

    /**
     * Picks the primary user best part to surface on the compact quick-jump pill:
     * prefers an active loop first, then the nearest upcoming marker after [positionMs],
     * falling back to the first saved marker so listeners can always replay earlier sections.
     */
    fun pickUserShortcut(
        userParts: List<UserBestPart>,
        positionMs: Long,
        aheadSlackMs: Long = 400L,
        activeLoopPartId: String? = null,
    ): UserBestPart? {
        if (userParts.isEmpty()) return null
        val sorted = sortedUserParts(userParts)
        if (activeLoopPartId != null) {
            sorted.firstOrNull { it.id == activeLoopPartId }?.let { return it }
        }
        return sorted.firstOrNull { positionMs < it.startMs - aheadSlackMs } ?: sorted.first()
    }

    /** Formats milliseconds as `m:ss` (or `h:mm:ss` for tracks >= 1 hour). */
    fun formatTimestampMs(ms: Long): String {
        val totalSeconds = ms.coerceAtLeast(0L) / 1_000L
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
        } else {
            "$minutes:${seconds.toString().padStart(2, '0')}"
        }
    }
}
