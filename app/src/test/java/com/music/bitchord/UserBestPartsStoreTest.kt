package com.music.bitchord

import com.music.bitchord.data.backup.DeviceManifest
import com.music.bitchord.data.bestpart.UserBestPart
import com.music.bitchord.data.bestpart.UserBestPartsRepository
import com.music.bitchord.data.stats.Backup
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class UserBestPartsStoreTest {

    @Test
    fun multipleEntriesAtSameTimestampPersistAcrossReload() = runBlocking {
        val dir = createTempDirectory("best-parts-test").toFile()
        try {
            val file = File(dir, "user_best_parts.json")
            val firstRepo = UserBestPartsRepository().apply { attachFile(file) }

            val a = firstRepo.add("dQw4w9WgXcQ", startMs = 45_000L, label = "Chorus")
            val b = firstRepo.add("dQw4w9WgXcQ", startMs = 45_000L, endMs = 68_000L, label = "Full drop")
            assertNotNull(a)
            assertNotNull(b)
            assertEquals(2, firstRepo.forSong("dQw4w9WgXcQ").size)
            assertTrue(firstRepo.hasSavedParts("dQw4w9WgXcQ"))

            val reloadedRepo = UserBestPartsRepository().apply { attachFile(file) }
            val loaded = reloadedRepo.forSong("dQw4w9WgXcQ")
            assertEquals(2, loaded.size)
            assertEquals(setOf("Chorus", "Full drop"), loaded.map { it.label }.toSet())
            assertTrue(loaded.any { it.hasRange && it.endMs == 68_000L })

            assertTrue(reloadedRepo.remove("dQw4w9WgXcQ", a!!.id))
            assertEquals(1, reloadedRepo.forSong("dQw4w9WgXcQ").size)

            assertTrue(reloadedRepo.remove("dQw4w9WgXcQ", b!!.id))
            assertFalse(reloadedRepo.hasSavedParts("dQw4w9WgXcQ"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun updateAndMergeImportKeepAllDistinctMarkers() = runBlocking {
        val dir = createTempDirectory("best-parts-merge").toFile()
        try {
            val file = File(dir, "user_best_parts.json")
            val repo = UserBestPartsRepository().apply { attachFile(file) }
            val original = repo.add("song1", startMs = 20_000L, label = "Intro")!!

            val updated = repo.update(
                "song1",
                original.copy(startMs = 22_000L, endMs = 40_000L, label = "Updated intro"),
                durationMs = 180_000L,
            )
            assertEquals(22_000L, updated?.startMs)
            assertEquals(40_000L, updated?.endMs)

            repo.importAll(
                mapOf(
                    "song1" to listOf(
                        UserBestPart(id = "remote-1", startMs = 22_000L, label = "Second view"),
                    ),
                ),
                mergeExisting = true,
            )
            assertEquals(2, repo.forSong("song1").size)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun backupAndManifestPreserveBestPartsAndAcceptLegacyPayloads() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val legacyBackupJson = """{"app":"bitchord","version":1,"settings":{},"listening":[]}"""
        val legacy = json.decodeFromString(Backup.BackupFile.serializer(), legacyBackupJson)
        assertNull(legacy.userBestParts)

        val savedMap = mapOf(
            "abc123def45" to listOf(
                UserBestPart(id = "1", startMs = 70_000L, label = "Chorus"),
                UserBestPart(id = "2", startMs = 70_000L, endMs = 92_000L, label = "Chorus extended"),
            ),
        )
        val roundTripped = json.decodeFromString(
            Backup.BackupFile.serializer(),
            json.encodeToString(Backup.BackupFile.serializer(), Backup.BackupFile(userBestParts = savedMap)),
        )
        assertEquals(2, roundTripped.userBestParts?.get("abc123def45")?.size)

        val manifestRoundTrip = json.decodeFromString(
            DeviceManifest.serializer(),
            json.encodeToString(
                DeviceManifest.serializer(),
                DeviceManifest(deviceId = "d1", userBestParts = savedMap),
            ),
        )
        assertEquals("Chorus extended", manifestRoundTrip.userBestParts?.get("abc123def45")?.get(1)?.label)
    }
}
