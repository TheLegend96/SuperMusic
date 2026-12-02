package com.music.bitchord.ui.player

import com.music.bitchord.data.bestpart.AutoBestPart
import com.music.bitchord.data.bestpart.AutoBestPartSource
import com.music.bitchord.data.bestpart.BestPartLoopRange
import com.music.bitchord.data.bestpart.UserBestPart
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SongBestPartsStateTest {

    @Test
    fun scrubberMarkersPreserveCoexistingAutoAndUserAtSameTimestamp() {
        val state = SongBestPartsState(
            auto = AutoBestPart(startMs = 60_000L, source = AutoBestPartSource.HEATMAP),
            userParts = listOf(
                UserBestPart(id = "u1", startMs = 60_000L, endMs = 90_000L, label = "Chorus"),
                UserBestPart(id = "u2", startMs = 60_000L, label = "Vocal drop"),
            ),
            activeLoop = BestPartLoopRange(songId = "song", partId = "u1", startMs = 60_000L, endMs = 90_000L),
        )

        val markers = state.scrubberMarkers(durationMs = 180_000L)
        assertEquals(3, markers.size)

        val autoMarker = markers[0]
        assertFalse(autoMarker.isUser)
        assertEquals(1f / 3f, autoMarker.startFraction, 0.001f)
        assertNull(autoMarker.endFraction)

        val userRangeMarker = markers[1]
        assertTrue(userRangeMarker.isUser)
        assertTrue(userRangeMarker.activeLoop)
        assertEquals(1f / 3f, userRangeMarker.startFraction, 0.001f)
        assertEquals(0.5f, userRangeMarker.endFraction!!, 0.001f)

        val userPointMarker = markers[2]
        assertTrue(userPointMarker.isUser)
        assertFalse(userPointMarker.activeLoop)
        assertEquals(1f / 3f, userPointMarker.startFraction, 0.001f)
        assertNull(userPointMarker.endFraction)
    }

    @Test
    fun scrubberMarkersEmptyWhenDurationUnknown() {
        val state = SongBestPartsState(
            auto = AutoBestPart(startMs = 30_000L, source = AutoBestPartSource.LYRICS),
            userParts = listOf(UserBestPart(id = "u1", startMs = 45_000L)),
        )
        assertTrue(state.scrubberMarkers(durationMs = 0L).isEmpty())
    }
}
