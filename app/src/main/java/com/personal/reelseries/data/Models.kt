package com.personal.reelseries.data

/**
 * Navigation mode on the Series Player screen.
 * - SERIES: only episodes matched to the same series (skips unrelated posts in between).
 * - ALL_REELS: strictly chronological Reels from the creator (always works, even with no captions).
 */
enum class ViewMode {
    SERIES,
    ALL_REELS
}

data class ReelItem(
    val shortcode: String,
    val username: String,
    val url: String = "https://www.instagram.com/reel/$shortcode/",
    val mediaId: String? = null,
    val timestamp: Long = 0L, // Unix epoch seconds; 0 if unknown (DOM fallback)
    val caption: String = "",
    val thumbnailUrl: String = "",
    val audioId: String? = null,
    val audioTitle: String? = null,
    val hashtags: List<String> = emptyList(),
    val episodeNumber: Int? = null,
    val episodeTotal: Int? = null,
    val seriesStem: String? = null,
    val sourceTier: String = "unknown" // "cache", "api", "dom"
) {
    fun displayCaption(): String {
        val cleaned = caption.replace(Regex("\\s+"), " ").trim()
        return if (cleaned.isEmpty()) "(No caption)" else cleaned
    }
}

data class SeriesDetectionResult(
    val isSeriesDetected: Boolean,
    val seriesId: String,
    val title: String,
    val seriesReels: List<ReelItem>,
    val allReelsOrdered: List<ReelItem>, // Chronological: oldest -> newest (Prev = older, Next = newer)
    val recommendedMode: ViewMode
)

data class CreatorCacheEntry(
    val username: String,
    val userId: String? = null,
    val reels: List<ReelItem> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun isExpired(ttlMs: Long = 24L * 60L * 60L * 1000L): Boolean {
        return System.currentTimeMillis() - updatedAtMs > ttlMs
    }
}

data class SavedSeries(
    val seriesId: String,
    val username: String,
    val title: String,
    val mode: ViewMode,
    val orderedShortcodes: List<String>,
    val watchedShortcodes: Set<String> = emptySet(),
    val lastShortcode: String,
    val coverThumbnailUrl: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class RecentReelEntry(
    val shortcode: String,
    val username: String,
    val caption: String = "",
    val thumbnailUrl: String = "",
    val watchedAtMs: Long = System.currentTimeMillis()
)

data class DiagnosticLog(
    val timeLabel: String,
    val tier: String,
    val message: String,
    val isError: Boolean = false
)

sealed class FetchOutcome {
    data class Success(
        val anchorReel: ReelItem,
        val creatorReels: List<ReelItem>,
        val userId: String?,
        val nextCursor: String?,
        val hasMore: Boolean,
        val tierUsed: String,
        val note: String = ""
    ) : FetchOutcome()

    data class NeedsLogin(val message: String) : FetchOutcome()

    data class Error(
        val message: String,
        val fallbackUsername: String? = null,
        val fallbackUrl: String? = null
    ) : FetchOutcome()
}
