package com.music.bitchord

import com.music.bitchord.data.bestpart.UserBestPart
import com.music.bitchord.playback.BestPartLoopController
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BestPartLoopControllerTest {

    @After
    fun tearDown() {
        BestPartLoopController.clear()
    }

    @Test
    fun loopWrapsAtEndAndClearsOnTrackChangeOrManualSeekOutsideWindow() {
        val part = UserBestPart(id = "p1", startMs = 40_000L, endMs = 60_000L)
        val range = BestPartLoopController.toggle("songA", part, durationMs = 180_000L)
        assertNotNull(range)
        assertEquals(40_000L, range!!.startMs)
        assertEquals(60_000L, range.endMs)

        assertFalse(BestPartLoopController.shouldWrap(range, "songA", 59_000L, partyControlsLocked = false))
        assertTrue(BestPartLoopController.shouldWrap(range, "songA", 60_050L, partyControlsLocked = false))
        assertFalse(BestPartLoopController.shouldWrap(range, "songA", 60_050L, partyControlsLocked = true))

        // Internal wrap seek preserves active loop.
        BestPartLoopController.markInternalWrapSeek(40_000L)
        BestPartLoopController.onSeekDiscontinuity("songA", 40_120L)
        assertNotNull(BestPartLoopController.activeLoop.value)

        // Manual seek far outside [start..end] cancels the loop automatically.
        BestPartLoopController.onSeekDiscontinuity("songA", 120_000L)
        assertNull(BestPartLoopController.activeLoop.value)

        // Switching songs cancels any active loop.
        BestPartLoopController.toggle("songA", part, durationMs = 180_000L)
        BestPartLoopController.clearIfSongChanged("songB")
        assertNull(BestPartLoopController.activeLoop.value)
    }
}
