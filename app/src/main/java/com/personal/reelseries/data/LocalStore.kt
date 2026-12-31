package com.personal.reelseries.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lightweight, zero-dependency local persistence using atomic JSON files inside app-private storage.
 * Stores:
 *  - Creator Reels cache (LRU capped at 30 creators, 24h TTL)
 *  - Saved Series bookmarks & watched checkmarks
 *  - Recently opened/shared Reels history (max 40)
 *
 * Nothing ever leaves the device.
 */
class LocalStore(context: Context) {

    private val dir = File(context.filesDir, "reelseries_store").apply { mkdirs() }
    private val cacheFile = File(dir, "creator_cache.json")
    private val seriesFile = File(dir, "saved_series.json")
    private val recentFile = File(dir, "recent_reels.json")
    private val watchedFile = File(dir, "watched_shortcodes.json")
    private val updateMetaFile = File(dir, "update_meta.json")
    private val uiPrefsFile = File(dir, "ui_prefs.json")

    private val lock = Any()

    // --- Creator Cache ---

    fun getCreatorCache(username: String): CreatorCacheEntry? = synchronized(lock) {
        val all = readCreatorCacheMap()
        return all[username.lowercase()]
    }

    fun findCreatorForShortcode(shortcode: String): Pair<String, CreatorCacheEntry>? = synchronized(lock) {
        val all = readCreatorCacheMap()
        for ((user, entry) in all) {
            if (entry.reels.any { it.shortcode == shortcode }) {
                return user to entry
            }
        }
        return null
    }

    fun saveCreatorCache(entry: CreatorCacheEntry) = synchronized(lock) {
        val map = readCreatorCacheMap().toMutableMap()
        val key = entry.username.lowercase()
        val existing = map[key]
        val mergedReels = if (existing != null && entry.reels.isNotEmpty()) {
            // Merge new reels while keeping richer metadata (prefer non-empty caption/timestamp/thumb)
            val byCode = linkedMapOf<String, ReelItem>()
            for (r in existing.reels) byCode[r.shortcode] = r
            for (r in entry.reels) {
                val prev = byCode[r.shortcode]
                byCode[r.shortcode] = if (prev == null) {
                    r
                } else {
                    prev.copy(
                        mediaId = r.mediaId ?: prev.mediaId,
                        timestamp = if (r.timestamp > 0L) r.timestamp else prev.timestamp,
                        caption = if (r.caption.isNotBlank()) r.caption else prev.caption,
                        thumbnailUrl = if (r.thumbnailUrl.isNotBlank()) r.thumbnailUrl else prev.thumbnailUrl,
                        audioId = r.audioId ?: prev.audioId,
                        audioTitle = r.audioTitle ?: prev.audioTitle,
                        hashtags = if (r.hashtags.isNotEmpty()) r.hashtags else prev.hashtags,
                        sourceTier = if (r.sourceTier != "dom") r.sourceTier else prev.sourceTier
                    )
                }
            }
            byCode.values.toList()
        } else {
            entry.reels
        }

        map[key] = entry.copy(
            username = key,
            userId = entry.userId ?: existing?.userId,
            reels = mergedReels.take(250),
            updatedAtMs = System.currentTimeMillis()
        )

        // LRU cap at 30 creators
        val trimmed = map.entries
            .sortedByDescending { it.value.updatedAtMs }
            .take(30)
            .associate { it.key to it.value }

        val root = JSONObject()
        for ((k, v) in trimmed) {
            root.put(k, encodeCreatorCache(v))
        }
        atomicWrite(cacheFile, root.toString())
    }

    private fun readCreatorCacheMap(): Map<String, CreatorCacheEntry> {
        val text = readTextSafe(cacheFile) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(text)
            val result = mutableMapOf<String, CreatorCacheEntry>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = root.optJSONObject(key) ?: continue
                result[key] = decodeCreatorCache(key, obj)
            }
            result
        }.getOrDefault(emptyMap())
    }

    // --- Saved Series ---

    fun getSavedSeries(): List<SavedSeries> = synchronized(lock) {
        val text = readTextSafe(seriesFile) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(text)
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let(::decodeSavedSeries)
            }.sortedByDescending { it.updatedAtMs }
        }.getOrDefault(emptyList())
    }

    fun upsertSavedSeries(series: SavedSeries) = synchronized(lock) {
        val current = getSavedSeries().toMutableList()
        val idx = current.indexOfFirst { it.seriesId == series.seriesId }
        val updated = series.copy(updatedAtMs = System.currentTimeMillis())
        if (idx >= 0) current[idx] = updated else current.add(0, updated)
        val arr = JSONArray()
        current.sortedByDescending { it.updatedAtMs }.take(50).forEach { arr.put(encodeSavedSeries(it)) }
        atomicWrite(seriesFile, arr.toString())
    }

    fun removeSavedSeries(seriesId: String) = synchronized(lock) {
        val current = getSavedSeries().filterNot { it.seriesId == seriesId }
        val arr = JSONArray()
        current.forEach { arr.put(encodeSavedSeries(it)) }
        atomicWrite(seriesFile, arr.toString())
    }

    fun isSeriesSaved(seriesId: String): Boolean = synchronized(lock) {
        getSavedSeries().any { it.seriesId == seriesId }
    }

    // --- Global Watched Shortcodes ---

    fun getWatchedShortcodes(): Set<String> = synchronized(lock) {
        val text = readTextSafe(watchedFile) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(text)
            val set = linkedSetOf<String>()
            for (i in 0 until arr.length()) {
                val s = arr.optString(i)
                if (s.isNotBlank()) set.add(s)
            }
            set
        }.getOrDefault(emptySet())
    }

    fun markWatched(shortcode: String) = synchronized(lock) {
        if (shortcode.isBlank()) return
        val current = getWatchedShortcodes().toMutableList()
        current.remove(shortcode)
        current.add(shortcode)
        val capped = if (current.size > 1000) current.takeLast(1000) else current
        val arr = JSONArray()
        capped.forEach { arr.put(it) }
        atomicWrite(watchedFile, arr.toString())

        // Also update any matching saved series progress
        val saved = getSavedSeries()
        var changed = false
        val updated = saved.map { s ->
            if (shortcode in s.orderedShortcodes) {
                changed = true
                s.copy(
                    watchedShortcodes = s.watchedShortcodes + shortcode,
                    lastShortcode = shortcode,
                    updatedAtMs = System.currentTimeMillis()
                )
            } else {
                s
            }
        }
        if (changed) {
            val sArr = JSONArray()
            updated.sortedByDescending { it.updatedAtMs }.forEach { sArr.put(encodeSavedSeries(it)) }
            atomicWrite(seriesFile, sArr.toString())
        }
    }

    // --- Recent Reels History ---

    fun getRecentReels(): List<RecentReelEntry> = synchronized(lock) {
        val text = readTextSafe(recentFile) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(text)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                RecentReelEntry(
                    shortcode = obj.optString("shortcode"),
                    username = obj.optString("username"),
                    caption = obj.optString("caption"),
                    thumbnailUrl = obj.optString("thumbnailUrl"),
                    watchedAtMs = obj.optLong("watchedAtMs", 0L)
                ).takeIf { it.shortcode.isNotBlank() }
            }.sortedByDescending { it.watchedAtMs }
        }.getOrDefault(emptyList())
    }

    fun recordRecentReel(reel: ReelItem) = synchronized(lock) {
        val current = getRecentReels().filterNot { it.shortcode == reel.shortcode }.toMutableList()
        current.add(
            0,
            RecentReelEntry(
                shortcode = reel.shortcode,
                username = reel.username,
                caption = reel.caption.take(140),
                thumbnailUrl = reel.thumbnailUrl,
                watchedAtMs = System.currentTimeMillis()
            )
        )
        val arr = JSONArray()
        current.take(40).forEach { entry ->
            arr.put(
                JSONObject()
                    .put("shortcode", entry.shortcode)
                    .put("username", entry.username)
                    .put("caption", entry.caption)
                    .put("thumbnailUrl", entry.thumbnailUrl)
                    .put("watchedAtMs", entry.watchedAtMs)
            )
        }
        atomicWrite(recentFile, arr.toString())
    }

    fun removeRecentReel(shortcode: String) = synchronized(lock) {
        if (shortcode.isBlank()) return
        val current = getRecentReels().filterNot { it.shortcode == shortcode }
        val arr = JSONArray()
        current.forEach { entry ->
            arr.put(
                JSONObject()
                    .put("shortcode", entry.shortcode)
                    .put("username", entry.username)
                    .put("caption", entry.caption)
                    .put("thumbnailUrl", entry.thumbnailUrl)
                    .put("watchedAtMs", entry.watchedAtMs)
            )
        }
        atomicWrite(recentFile, arr.toString())
    }

    fun clearRecentReels() = synchronized(lock) {
        atomicWrite(recentFile, "[]")
    }

    // --- Update Check Metadata ---

    data class UpdateCheckMeta(
        val lastCheckMs: Long = 0L,
        val dismissedTag: String = ""
    )

    fun getUpdateCheckMeta(): UpdateCheckMeta = synchronized(lock) {
        val text = readTextSafe(updateMetaFile) ?: return UpdateCheckMeta()
        return runCatching {
            val obj = JSONObject(text)
            UpdateCheckMeta(
                lastCheckMs = obj.optLong("lastCheckMs", 0L),
                dismissedTag = obj.optString("dismissedTag", "")
            )
        }.getOrDefault(UpdateCheckMeta())
    }

    fun recordUpdateCheck(timestampMs: Long = System.currentTimeMillis()) = synchronized(lock) {
        val current = getUpdateCheckMeta()
        val obj = JSONObject()
            .put("lastCheckMs", timestampMs)
            .put("dismissedTag", current.dismissedTag)
        atomicWrite(updateMetaFile, obj.toString())
    }

    fun dismissUpdateTag(tagName: String) = synchronized(lock) {
        val current = getUpdateCheckMeta()
        val obj = JSONObject()
            .put("lastCheckMs", current.lastCheckMs)
            .put("dismissedTag", tagName)
        atomicWrite(updateMetaFile, obj.toString())
    }

    // --- UI Preferences ---

    fun getPreviewHeightDp(): Float? = synchronized(lock) {
        val text = readTextSafe(uiPrefsFile) ?: return null
        return runCatching {
            val obj = JSONObject(text)
            val v = obj.optDouble("previewHeightDp", Double.NaN)
            if (v.isNaN() || v < 120.0) null else v.toFloat()
        }.getOrNull()
    }

    fun setPreviewHeightDp(heightDp: Float) = synchronized(lock) {
        if (heightDp < 120f) return
        val obj = JSONObject().put("previewHeightDp", heightDp.toDouble())
        atomicWrite(uiPrefsFile, obj.toString())
    }

    // --- Encoding / Decoding ---

    private fun encodeReel(r: ReelItem): JSONObject = JSONObject()
        .put("shortcode", r.shortcode)
        .put("username", r.username)
        .put("url", r.url)
        .put("mediaId", r.mediaId ?: JSONObject.NULL)
        .put("timestamp", r.timestamp)
        .put("caption", r.caption)
        .put("thumbnailUrl", r.thumbnailUrl)
        .put("audioId", r.audioId ?: JSONObject.NULL)
        .put("audioTitle", r.audioTitle ?: JSONObject.NULL)
        .put("hashtags", JSONArray(r.hashtags))
        .put("sourceTier", r.sourceTier)

    private fun decodeReel(obj: JSONObject): ReelItem = ReelItem(
        shortcode = obj.optString("shortcode"),
        username = obj.optString("username"),
        url = obj.optString("url").ifBlank { "https://www.instagram.com/reel/${obj.optString("shortcode")}/" },
        mediaId = obj.optString("mediaId").takeIf { it.isNotBlank() && it != "null" },
        timestamp = obj.optLong("timestamp", 0L),
        caption = obj.optString("caption", ""),
        thumbnailUrl = obj.optString("thumbnailUrl", ""),
        audioId = obj.optString("audioId").takeIf { it.isNotBlank() && it != "null" },
        audioTitle = obj.optString("audioTitle").takeIf { it.isNotBlank() && it != "null" },
        hashtags = obj.optJSONArray("hashtags")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
        } ?: emptyList(),
        sourceTier = obj.optString("sourceTier", "cache")
    )

    private fun encodeCreatorCache(e: CreatorCacheEntry): JSONObject {
        val reelsArr = JSONArray()
        e.reels.forEach { reelsArr.put(encodeReel(it)) }
        return JSONObject()
            .put("username", e.username)
            .put("userId", e.userId ?: JSONObject.NULL)
            .put("nextCursor", e.nextCursor ?: JSONObject.NULL)
            .put("hasMore", e.hasMore)
            .put("updatedAtMs", e.updatedAtMs)
            .put("reels", reelsArr)
    }

    private fun decodeCreatorCache(key: String, obj: JSONObject): CreatorCacheEntry {
        val reelsArr = obj.optJSONArray("reels") ?: JSONArray()
        val reels = (0 until reelsArr.length()).mapNotNull { i ->
            reelsArr.optJSONObject(i)?.let(::decodeReel)?.takeIf { it.shortcode.isNotBlank() }
        }
        return CreatorCacheEntry(
            username = obj.optString("username", key),
            userId = obj.optString("userId").takeIf { it.isNotBlank() && it != "null" },
            nextCursor = obj.optString("nextCursor").takeIf { it.isNotBlank() && it != "null" },
            hasMore = obj.optBoolean("hasMore", false),
            updatedAtMs = obj.optLong("updatedAtMs", 0L),
            reels = reels
        )
    }

    private fun encodeSavedSeries(s: SavedSeries): JSONObject = JSONObject()
        .put("seriesId", s.seriesId)
        .put("username", s.username)
        .put("title", s.title)
        .put("mode", s.mode.name)
        .put("orderedShortcodes", JSONArray(s.orderedShortcodes))
        .put("watchedShortcodes", JSONArray(s.watchedShortcodes.toList()))
        .put("lastShortcode", s.lastShortcode)
        .put("coverThumbnailUrl", s.coverThumbnailUrl)
        .put("updatedAtMs", s.updatedAtMs)

    private fun decodeSavedSeries(obj: JSONObject): SavedSeries {
        val ordered = obj.optJSONArray("orderedShortcodes")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
        } ?: emptyList()
        val watched = obj.optJSONArray("watchedShortcodes")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }.toSet()
        } ?: emptySet()
        val mode = runCatching { ViewMode.valueOf(obj.optString("mode")) }.getOrDefault(ViewMode.ALL_REELS)
        return SavedSeries(
            seriesId = obj.optString("seriesId"),
            username = obj.optString("username"),
            title = obj.optString("title"),
            mode = mode,
            orderedShortcodes = ordered,
            watchedShortcodes = watched,
            lastShortcode = obj.optString("lastShortcode"),
            coverThumbnailUrl = obj.optString("coverThumbnailUrl"),
            updatedAtMs = obj.optLong("updatedAtMs", 0L)
        )
    }

    private fun readTextSafe(file: File): String? =
        if (!file.exists()) null else runCatching { file.readText(Charsets.UTF_8) }.getOrNull()

    private fun atomicWrite(target: File, content: String) {
        runCatching {
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeText(content, Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(content, Charsets.UTF_8)
                tmp.delete()
            }
        }
    }
}
