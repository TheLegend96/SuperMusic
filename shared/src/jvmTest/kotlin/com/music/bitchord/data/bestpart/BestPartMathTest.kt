package com.music.bitchord.data.bestpart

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
}
