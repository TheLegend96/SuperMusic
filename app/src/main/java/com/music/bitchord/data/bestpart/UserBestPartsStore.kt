package com.music.bitchord.data.bestpart

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/**
 * Persistent store for listener-curated [UserBestPart] markers across tracks.
 *
 * Stored in `filesDir/user_best_parts.json` with atomic temp-file writes and
 * no LRU eviction cap, because these are explicit user bookmarks rather than a
 * disposable heatmap cache.
 */
class UserBestPartsRepository(
    private val json: Json = Json { ignoreUnknownKeys = true; encodeDefaults = true },
) {
    private val lock = Mutex()
    private var file: File? = null
    private var loadedFromDisk = false

    private val _all = MutableStateFlow<Map<String, List<UserBestPart>>>(emptyMap())
    val all: StateFlow<Map<String, List<UserBestPart>>> = _all.asStateFlow()

    private val _songIds = MutableStateFlow<Set<String>>(emptySet())
    val songIds: StateFlow<Set<String>> = _songIds.asStateFlow()

    fun attachFile(target: File) {
        synchronized(this) {
            if (file?.absolutePath == target.absolutePath) return
            file = target
            loadedFromDisk = false
        }
        loadSyncIfNeeded()
    }

    fun observeSong(videoId: String): Flow<List<UserBestPart>> {
        val key = videoId.trim()
        if (key.isEmpty()) return MutableStateFlow(emptyList())
        return all.map { it[key].orEmpty() }.distinctUntilChanged()
    }

    fun forSong(videoId: String): List<UserBestPart> {
        val key = videoId.trim()
        if (key.isEmpty()) return emptyList()
        return _all.value[key].orEmpty()
    }

    fun hasSavedParts(videoId: String): Boolean = videoId.trim() in _songIds.value

    suspend fun add(
        videoId: String,
        startMs: Long,
        endMs: Long? = null,
        label: String? = null,
        durationMs: Long? = null,
    ): UserBestPart? {
        val key = videoId.trim()
        if (key.isEmpty()) return null
        val (clampedStart, clampedEnd) = BestPartMath.sanitizeBounds(startMs, endMs, durationMs)
        val created = UserBestPart(
            id = UUID.randomUUID().toString(),
            startMs = clampedStart,
            endMs = clampedEnd,
            label = BestPartMath.normalizeLabel(label),
            createdAt = System.currentTimeMillis(),
        )
        lock.withLock {
            ensureLoadedLocked()
            val updatedList = BestPartMath.sortedUserParts(_all.value[key].orEmpty() + created)
            publishLocked(_all.value + (key to updatedList))
            persistLocked()
        }
        return created
    }

    suspend fun update(
        videoId: String,
        part: UserBestPart,
        durationMs: Long? = null,
    ): UserBestPart? {
        val key = videoId.trim()
        if (key.isEmpty()) return null
        val (clampedStart, clampedEnd) = BestPartMath.sanitizeBounds(part.startMs, part.endMs, durationMs)
        val normalized = part.copy(
            startMs = clampedStart,
            endMs = clampedEnd,
            label = BestPartMath.normalizeLabel(part.label),
        )
        var found = false
        lock.withLock {
            ensureLoadedLocked()
            val current = _all.value[key].orEmpty()
            val replaced = current.map { existing ->
                if (existing.id == normalized.id) {
                    found = true
                    normalized
                } else {
                    existing
                }
            }
            if (!found) return null
            publishLocked(_all.value + (key to BestPartMath.sortedUserParts(replaced)))
            persistLocked()
        }
        return normalized
    }

    suspend fun remove(videoId: String, id: String): Boolean {
        val key = videoId.trim()
        if (key.isEmpty()) return false
        var removed = false
        lock.withLock {
            ensureLoadedLocked()
            val current = _all.value[key].orEmpty()
            val filtered = current.filterNot { entry ->
                (entry.id == id).also { matched -> if (matched) removed = true }
            }
            if (!removed) return false
            val nextMap = if (filtered.isEmpty()) _all.value - key else _all.value + (key to filtered)
            publishLocked(nextMap)
            persistLocked()
        }
        return true
    }

    fun exportAll(): Map<String, List<UserBestPart>> {
        loadSyncIfNeeded()
        return _all.value
    }

    suspend fun importAll(imported: Map<String, List<UserBestPart>>, mergeExisting: Boolean = false) {
        val sanitized = sanitizeMap(imported)
        lock.withLock {
            ensureLoadedLocked()
            val next = if (mergeExisting) {
                val merged = _all.value.toMutableMap()
                for ((songId, incomingParts) in sanitized) {
                    val existing = merged[songId].orEmpty()
                    val byId = existing.associateBy { it.id }.toMutableMap()
                    for (part in incomingParts) {
                        byId[part.id] = part
                    }
                    merged[songId] = BestPartMath.sortedUserParts(byId.values.toList())
                }
                merged
            } else {
                sanitized
            }
            publishLocked(next)
            persistLocked()
        }
    }

    private fun loadSyncIfNeeded() {
        val target = synchronized(this) {
            if (loadedFromDisk) return
            file
        } ?: return
        if (!target.exists()) {
            synchronized(this) { loadedFromDisk = true }
            return
        }
        runCatching {
            val decoded = json.decodeFromString(StoredUserBestParts.serializer(), target.readText())
            publishLocked(sanitizeMap(decoded.songs))
        }.onFailure { error ->
            Log.w(TAG, "Discarding unreadable user best parts store", error)
        }
        synchronized(this) { loadedFromDisk = true }
    }

    private suspend fun ensureLoadedLocked() {
        val target = synchronized(this) {
            if (loadedFromDisk) return
            file
        } ?: return
        withContext(Dispatchers.IO) {
            if (target.exists()) {
                runCatching {
                    val decoded = json.decodeFromString(StoredUserBestParts.serializer(), target.readText())
                    publishLocked(sanitizeMap(decoded.songs))
                }.onFailure { error ->
                    Log.w(TAG, "Discarding unreadable user best parts store", error)
                }
            }
            synchronized(this@UserBestPartsRepository) { loadedFromDisk = true }
        }
    }

    private fun sanitizeMap(raw: Map<String, List<UserBestPart>>): Map<String, List<UserBestPart>> {
        if (raw.isEmpty()) return emptyMap()
        val result = LinkedHashMap<String, List<UserBestPart>>()
        for ((songId, parts) in raw) {
            val key = songId.trim()
            if (key.isEmpty() || parts.isEmpty()) continue
            val cleaned = parts.mapNotNull { part ->
                val id = part.id.trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val (start, end) = BestPartMath.sanitizeBounds(part.startMs, part.endMs, durationMs = null)
                part.copy(
                    id = id,
                    startMs = start,
                    endMs = end,
                    label = BestPartMath.normalizeLabel(part.label),
                )
            }.distinctBy { it.id }
            if (cleaned.isNotEmpty()) {
                result[key] = BestPartMath.sortedUserParts(cleaned)
            }
        }
        return result
    }

    private fun publishLocked(next: Map<String, List<UserBestPart>>) {
        _all.value = next
        _songIds.value = next.keys
    }

    private suspend fun persistLocked() {
        val target = file ?: return
        val snapshot = _all.value
        withContext(Dispatchers.IO) {
            runCatching {
                target.parentFile?.mkdirs()
                val tmp = File(target.parentFile, "${target.name}.tmp")
                tmp.writeText(
                    json.encodeToString(
                        StoredUserBestParts.serializer(),
                        StoredUserBestParts(songs = snapshot),
                    ),
                )
                if (!tmp.renameTo(target)) {
                    target.delete()
                    tmp.renameTo(target)
                }
            }.onFailure { error ->
                Log.w(TAG, "Could not persist user best parts", error)
            }
        }
    }

    companion object {
        private const val TAG = "UserBestPartsStore"
    }
}

object UserBestPartsStore {
    private const val FILE_NAME = "user_best_parts.json"
    private val repo = UserBestPartsRepository()

    val all: StateFlow<Map<String, List<UserBestPart>>> get() = repo.all
    val songIds: StateFlow<Set<String>> get() = repo.songIds

    fun init(context: Context) {
        repo.attachFile(File(context.applicationContext.filesDir, FILE_NAME))
    }

    fun observeSong(videoId: String): Flow<List<UserBestPart>> = repo.observeSong(videoId)

    fun forSong(videoId: String): List<UserBestPart> = repo.forSong(videoId)

    fun hasSavedParts(videoId: String): Boolean = repo.hasSavedParts(videoId)

    suspend fun add(
        videoId: String,
        startMs: Long,
        endMs: Long? = null,
        label: String? = null,
        durationMs: Long? = null,
    ): UserBestPart? = repo.add(videoId, startMs, endMs, label, durationMs)

    suspend fun update(
        videoId: String,
        part: UserBestPart,
        durationMs: Long? = null,
    ): UserBestPart? = repo.update(videoId, part, durationMs)

    suspend fun remove(videoId: String, id: String): Boolean = repo.remove(videoId, id)

    fun exportAll(): Map<String, List<UserBestPart>> = repo.exportAll()

    suspend fun importAll(imported: Map<String, List<UserBestPart>>, mergeExisting: Boolean = false) =
        repo.importAll(imported, mergeExisting)
}
