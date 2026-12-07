package com.music.bitchord.data.bestpart

import com.music.bitchord.data.model.Song
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BestPartMathTest {

    @Test
    fun sanitizeBoundsClampsStartAndDropsTooShortEnd() {
        val (start1, end1) = BestPartMath.sanitizeBounds(-500L, 400L, 180_000L)
        assertEquals(0L, start1)
        assertNull(end1)

        val (start2, end2) = BestPartMath.sanitizeBounds(60_000L, 60_999L, 180_000L)
        assertEquals(60_000L, start2)
        assertNull(end2)

        val (start3, end3) = BestPartMath.sanitizeBounds(60_000L, 250_000L, 180_000L)
        assertEquals(60_000L, start3)
        assertEquals(180_000L, end3)
    }

    @Test
    fun multiplePartsCoexistAtExactSameTimestamp() {
        val first = UserBestPart(id = "a", startMs = 72_000L, label = "Auto spot", createdAt = 100L)
        val second = UserBestPart(id = "b", startMs = 72_000L, endMs = 95_000L, label = "Vocal run", createdAt = 200L)
        val sorted = BestPartMath.sortedUserParts(listOf(second, first))
        assertEquals(listOf("a", "b"), sorted.map { it.id })
        assertTrue(BestPartMath.isNearAuto(first.startMs, 72_000L))
        assertFalse(BestPartMath.isNearAuto(120_000L, 72_000L))
    }

    @Test
    fun pickUserShortcutPrefersActiveLoopThenUpcomingThenFirst() {
        val early = UserBestPart(id = "1", startMs = 30_000L, label = "Verse")
        val mid = UserBestPart(id = "2", startMs = 90_000L, endMs = 110_000L, label = "Chorus")
        val late = UserBestPart(id = "3", startMs = 150_000L, label = "Bridge")
        val parts = listOf(late, early, mid)

        assertEquals("2", BestPartMath.pickUserShortcut(parts, positionMs = 40_000L)?.id)
        assertEquals("1", BestPartMath.pickUserShortcut(parts, positionMs = 170_000L)?.id)
        assertEquals(
            "2",
            BestPartMath.pickUserShortcut(parts, positionMs = 170_000L, activeLoopPartId = "2")?.id,
        )
    }

    @Test
    fun formatTimestampMsHandlesMinutesAndHours() {
        assertEquals("0:00", BestPartMath.formatTimestampMs(-100L))
        assertEquals("1:05", BestPartMath.formatTimestampMs(65_400L))
        assertEquals("1:02:03", BestPartMath.formatTimestampMs(3_723_000L))
    }

    @Test
    fun libraryBuildEntriesOrdersNewestSongsFirstAndPartsChronologically() {
        val olderSong = Song(videoId = "old", title = "Older Song", artist = "Artist A", thumbnailUrl = null)
        val newerSong = Song(videoId = "new", title = "Newer Song", artist = "Artist B", thumbnailUrl = null)
        val unresolvedSongParts = listOf(UserBestPart(id = "u1", startMs = 15_000L, createdAt = 9_999L))

        val entries = BestPartLibrary.buildEntries(
            partsBySong = mapOf(
                "old" to listOf(
                    UserBestPart(id = "o1", startMs = 30_000L, label = "Chorus", createdAt = 100L),
                ),
                "missing" to unresolvedSongParts,
                "new" to listOf(
                    UserBestPart(id = "n2", startMs = 120_000L, endMs = 145_000L, createdAt = 500L),
                    UserBestPart(id = "n1", startMs = 45_000L, label = "Verse 1", createdAt = 400L),
                ),
            ),
            resolveSong = { id ->
                when (id) {
                    "old" -> olderSong
                    "new" -> newerSong
                    else -> null
                }
            },
        )

        assertEquals(listOf("n1", "n2", "o1"), entries.map { it.part.id })
        assertEquals(1, entries[0].partNumberInSong)
        assertEquals(2, entries[0].totalPartsInSong)
        assertEquals("Verse 1", entries[0].displayLabel("My part") { "My part $it" })
        assertEquals("My part 2", entries[1].displayLabel("My part") { "My part $it" })
        assertEquals("Chorus", entries[2].displayLabel("My part") { "My part $it" })
        assertEquals(1, entries[2].totalPartsInSong)
    }

    @Test
    fun segmentCompletionMovesToNextTrackOnlyWhenInSegmentMode() {
        val segment = ActiveBestPartSegment(
            queueEntryId = "q1",
            songId = "song1",
            partId = "p1",
            label = "Chorus",
            startMs = 45_000L,
            endMs = 75_000L,
            playFullSong = false,
        )
        assertEquals(
            SegmentAdvanceAction.NONE,
            BestPartMath.resolveSegmentCompletionAction(
                segment = segment,
                activeMediaId = "song1",
                positionMs = 74_900L,
                hasActiveSectionLoop = false,
                repeatOne = false,
                hasNextItem = true,
                partyControlsLocked = false,
            ),
        )
        assertEquals(
            SegmentAdvanceAction.NEXT_TRACK,
            BestPartMath.resolveSegmentCompletionAction(
                segment = segment,
                activeMediaId = "song1",
                positionMs = 75_000L,
                hasActiveSectionLoop = false,
                repeatOne = false,
                hasNextItem = true,
                partyControlsLocked = false,
            ),
        )
        assertEquals(
            SegmentAdvanceAction.PAUSE_AT_START,
            BestPartMath.resolveSegmentCompletionAction(
                segment = segment,
                activeMediaId = "song1",
                positionMs = 75_200L,
                hasActiveSectionLoop = false,
                repeatOne = false,
                hasNextItem = false,
                partyControlsLocked = false,
            ),
        )
        assertEquals(
            SegmentAdvanceAction.REPEAT_SEGMENT,
            BestPartMath.resolveSegmentCompletionAction(
                segment = segment,
                activeMediaId = "song1",
                positionMs = 75_200L,
                hasActiveSectionLoop = false,
                repeatOne = true,
                hasNextItem = true,
                partyControlsLocked = false,
            ),
        )
        assertEquals(
            SegmentAdvanceAction.NONE,
            BestPartMath.resolveSegmentCompletionAction(
                segment = segment.copy(playFullSong = true),
                activeMediaId = "song1",
                positionMs = 75_200L,
                hasActiveSectionLoop = false,
                repeatOne = false,
                hasNextItem = true,
                partyControlsLocked = false,
            ),
        )
        assertTrue(BestPartMath.shouldSwitchToFullSongOnSeek(segment, "song1", 75_000L))
        assertFalse(BestPartMath.shouldSwitchToFullSongOnSeek(segment, "song1", 40_000L))
    }
}
