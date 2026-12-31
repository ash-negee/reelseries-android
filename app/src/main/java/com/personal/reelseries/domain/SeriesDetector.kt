package com.personal.reelseries.domain

import com.personal.reelseries.data.ReelItem
import com.personal.reelseries.data.SeriesDetectionResult
import com.personal.reelseries.data.ViewMode
import kotlin.math.abs

/**
 * Pure on-device series detector.
 *
 * Works gracefully in ALL cases:
 *  - When captions have clear episode markers ("Part 4", "Day 12/30", "Ep 3", "#5") -> SERIES mode.
 *  - When creators share a recurring stem, rare hashtag, or original audio -> SERIES mode.
 *  - When captions are empty, missing, or standalone (not a series) -> defaults cleanly to
 *    chronological ALL_REELS mode so Prev/Next ALWAYS works!
 */
object SeriesDetector {

    data class EpisodeMarker(
        val episodeNumber: Int,
        val totalCount: Int? = null,
        val label: String,       // e.g. "Part", "Day", "Ep"
        val seriesStem: String   // normalized caption phrase with the marker removed
    )

    private val GENERIC_HASHTAGS = setOf(
        "reels", "reel", "reelsinstagram", "reelitfeelit", "explore", "explorepage",
        "viral", "viralreels", "trending", "trendingreels", "fyp", "foryou", "foryoupage",
        "instagood", "instagram", "instadaily", "love", "follow", "like", "share",
        "shorts", "video", "content", "creator", "comedy", "funny", "memes", "india",
        "usa", "reelsvideo", "relatable", "daily", "life"
    )

    private val STOP_WORDS = setOf(
        "the", "and", "for", "that", "this", "with", "you", "your", "from", "have",
        "was", "were", "are", "but", "not", "all", "can", "out", "just", "one", "how",
        "what", "when", "who", "why", "will", "more", "into", "about", "like", "get",
        "our", "his", "her", "its", "they", "them", "been", "being", "also", "very",
        "here", "there", "link", "bio", "follow", "comment", "share", "save", "watch"
    )

    // Ordered from most specific to least specific
    private val MARKER_PATTERNS = listOf(
        // "Day 12 of 30", "Day 12/30", "Day 12"
        Regex("""\b(day)\s*[-:#.]?\s*(\d{1,3})(?:\s*(?:/|of)\s*(\d{1,3}))?\b""", RegexOption.IGNORE_CASE),
        // "Episode 4", "Ep. 4", "Ep 4 of 10"
        Regex("""\b(episode|ep)\s*[-:#.]?\s*(\d{1,3})(?:\s*(?:/|of)\s*(\d{1,3}))?\b""", RegexOption.IGNORE_CASE),
        // "Part 3", "Pt. 3", "Pt 3/10", "P3" (guarded carefully)
        Regex("""\b(part|pt)\s*[-:#.]?\s*(\d{1,3})(?:\s*(?:/|of)\s*(\d{1,3}))?\b""", RegexOption.IGNORE_CASE),
        // "Chapter 2", "Ch. 2"
        Regex("""\b(chapter|ch)\s*[-:#.]?\s*(\d{1,3})(?:\s*(?:/|of)\s*(\d{1,3}))?\b""", RegexOption.IGNORE_CASE),
        // "Season 1" handled lightly; avoid colliding with Ep — skip here to prevent confusion
        // "Part-like" ratio: "3/10" or "3 of 10" (bounded so dates like 12/30/2026 don't match)
        Regex("""(?:^|[\s(\[])(\d{1,2})\s*(?:/|of)\s*(\d{1,2})(?!\s*/\s*\d)(?:$|[\s)\]:|\-.,!])""", RegexOption.IGNORE_CASE),
        // "#4" or "#04" standalone number hash (not #30daychallenge)
        Regex("""(?:^|\s)#(\d{1,3})(?=$|\s|[:|\-.,!])""")
    )

    private val HASHTAG_REGEX = Regex("""#([A-Za-z0-9_]+)""")
    private val NON_ALNUM_REGEX = Regex("""[^\p{L}\p{N}\s]""")
    private val MULTISPACE_REGEX = Regex("""\s+""")

    fun extractHashtags(caption: String): List<String> {
        return HASHTAG_REGEX.findAll(caption)
            .map { it.groupValues[1].lowercase() }
            .filter { it.length >= 2 && !it.all(Char::isDigit) }
            .distinct()
            .toList()
    }

    fun parseEpisodeMarker(caption: String): EpisodeMarker? {
        if (caption.isBlank()) return null
        // Look mainly at first 220 characters so buried promo text doesn't confuse the parser
        val head = caption.take(220)

        for ((index, regex) in MARKER_PATTERNS.withIndex()) {
            val match = regex.find(head) ?: continue
            val (label, numStr, totalStr) = when (index) {
                0 -> Triple("Day", match.groupValues[2], match.groupValues[3])
                1 -> Triple("Ep", match.groupValues[2], match.groupValues[3])
                2 -> Triple("Part", match.groupValues[2], match.groupValues[3])
                3 -> Triple("Ch", match.groupValues[2], match.groupValues[3])
                4 -> {
                    val n = match.groupValues[1].toIntOrNull() ?: continue
                    val t = match.groupValues[2].toIntOrNull() ?: continue
                    if (n < 1 || t < 2 || n > t || t > 100) continue
                    // Avoid matching common calendar dates like 12/25 unless explicitly small total?
                    // 12/25 passes <= 100, so require denominator <= 50 if label-less
                    if (t > 50) continue
                    Triple("Part", match.groupValues[1], match.groupValues[2])
                }
                else -> Triple("#", match.groupValues[1], "")
            }

            val epNum = numStr.toIntOrNull() ?: continue
            if (epNum <= 0 || epNum > 999) continue
            val totalNum = totalStr.toIntOrNull()?.takeIf { it in epNum..999 }

            val stemSource = head.removeRange(match.range)
            val stem = normalizeStem(stemSource)

            return EpisodeMarker(
                episodeNumber = epNum,
                totalCount = totalNum,
                label = label,
                seriesStem = stem
            )
        }
        return null
    }

    fun normalizeStem(text: String): String {
        val withoutHashtags = HASHTAG_REGEX.replace(text, " ")
        val firstLine = withoutHashtags.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() } ?: ""
        val cleaned = NON_ALNUM_REGEX.replace(firstLine.lowercase(), " ")
        val tokens = MULTISPACE_REGEX.split(cleaned.trim())
            .filter { it.length >= 2 && it !in STOP_WORDS && !it.all(Char::isDigit) }
            .take(8)
        return tokens.joinToString(" ")
    }

    private fun tokenize(caption: String): Set<String> {
        val withoutHashtags = HASHTAG_REGEX.replace(caption.lowercase(), " ")
        val cleaned = NON_ALNUM_REGEX.replace(withoutHashtags, " ")
        return MULTISPACE_REGEX.split(cleaned.trim())
            .filter { it.length >= 3 && it !in STOP_WORDS && !it.all(Char::isDigit) }
            .toSet()
    }

    private fun jaccard(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val inter = a.intersect(b).size.toDouble()
        if (inter == 0.0) return 0.0
        val union = a.union(b).size.toDouble()
        return inter / union
    }

    /**
     * Enriches raw ReelItems with extracted hashtags, episode numbers, and series stems.
     */
    fun annotate(items: List<ReelItem>): List<ReelItem> {
        return items.map { item ->
            val tags = if (item.hashtags.isNotEmpty()) item.hashtags else extractHashtags(item.caption)
            val marker = parseEpisodeMarker(item.caption)
            item.copy(
                hashtags = tags,
                episodeNumber = item.episodeNumber ?: marker?.episodeNumber,
                episodeTotal = item.episodeTotal ?: marker?.totalCount,
                seriesStem = item.seriesStem ?: marker?.seriesStem?.takeIf { it.isNotBlank() }
            )
        }
    }

    /**
     * Analyzes all fetched Reels from a creator around [anchorShortcode].
     * Always returns an ordered [allReelsOrdered] list (oldest -> newest) so Prev/Next works
     * even when captions are blank or the Reel isn't part of a series.
     */
    fun detect(anchorShortcode: String, rawItems: List<ReelItem>): SeriesDetectionResult {
        val distinct = rawItems
            .distinctBy { it.shortcode }
            .let { annotate(it) }

        val anchor = distinct.firstOrNull { it.shortcode == anchorShortcode }
            ?: return SeriesDetectionResult(
                isSeriesDetected = false,
                seriesId = "all:${anchorShortcode}",
                title = "All Reels",
                seriesReels = emptyList(),
                allReelsOrdered = distinct,
                recommendedMode = ViewMode.ALL_REELS
            )

        // Build chronological order: oldest -> newest.
        // Note: if timestamps are missing (DOM fallback), preserve reversed DOM order (DOM is newest->oldest).
        val hasTimestamps = distinct.count { it.timestamp > 0L } >= (distinct.size / 2).coerceAtLeast(1)
        val allOrdered = if (hasTimestamps) {
            distinct.sortedWith(compareBy<ReelItem> { it.timestamp }.thenBy { it.shortcode })
        } else {
            distinct.reversed()
        }

        // If anchor has no caption and no audioId, skip series clustering and jump straight to All Reels.
        if (anchor.caption.isBlank() && anchor.audioId.isNullOrBlank()) {
            return SeriesDetectionResult(
                isSeriesDetected = false,
                seriesId = "all:${anchor.username}",
                title = "@${anchor.username} Reels",
                seriesReels = listOf(anchor),
                allReelsOrdered = allOrdered,
                recommendedMode = ViewMode.ALL_REELS
            )
        }

        // Compute tag frequency across creator's Reels so generic creator tags get less weight than series tags.
        val tagFreq = mutableMapOf<String, Int>()
        for (item in distinct) {
            for (tag in item.hashtags) {
                if (tag !in GENERIC_HASHTAGS) {
                    tagFreq[tag] = (tagFreq[tag] ?: 0) + 1
                }
            }
        }
        val anchorMarker = parseEpisodeMarker(anchor.caption)
        val anchorTokens = tokenize(anchor.caption)
        val anchorRareTags = anchor.hashtags.filter { tag ->
            tag !in GENERIC_HASHTAGS && (distinct.size < 4 || (tagFreq[tag] ?: 0) <= (distinct.size * 0.65))
        }.toSet()
        val anchorAudio = anchor.audioId?.takeIf { it.isNotBlank() }

        val audioCounts = distinct.mapNotNull { it.audioId?.takeIf(String::isNotBlank) }
            .groupingBy { it }.eachCount()

        val scoredCandidates = allOrdered.filter { item ->
            if (item.shortcode == anchor.shortcode) return@filter true

            var score = 0.0
            val itemMarker = parseEpisodeMarker(item.caption)

            // 1. Both have explicit episode markers (e.g., "Part 2" & "Part 3" or "Day 1" & "Day 2")
            if (anchorMarker != null && itemMarker != null) {
                if (anchorMarker.label == itemMarker.label) {
                    score += 35.0
                    val stemSim = jaccard(
                        tokenize(anchorMarker.seriesStem),
                        tokenize(itemMarker.seriesStem)
                    )
                    if (anchorMarker.seriesStem.isNotBlank() &&
                        anchorMarker.seriesStem == itemMarker.seriesStem
                    ) {
                        score += 55.0
                    } else if (stemSim >= 0.45) {
                        score += 40.0 * stemSim + 15.0
                    } else if (anchorMarker.totalCount != null && anchorMarker.totalCount == itemMarker.totalCount) {
                        // E.g. "Day 1/30: Cutting wood" & "Day 2/30: Sanding oak"
                        score += 25.0
                    } else if (anchorMarker.seriesStem.isBlank() && itemMarker.seriesStem.isBlank()) {
                        if (anchor.timestamp > 0 && item.timestamp > 0) {
                            val daysApart = abs(anchor.timestamp - item.timestamp) / 86400.0
                            if (daysApart <= 30.0) score += 20.0
                        }
                    } else if (anchorMarker.totalCount == null && itemMarker.totalCount == null &&
                        anchor.timestamp > 0 && item.timestamp > 0
                    ) {
                        // E.g. "Part 1: Unboxing" & "Part 2: Setup" posted within two weeks
                        val daysApart = abs(anchor.timestamp - item.timestamp) / 86400.0
                        if (daysApart <= 14.0) score += 12.0
                    }
                }
            }

            // 2. Caption text similarity (non-numbered recurring series)
            val sim = jaccard(anchorTokens, tokenize(item.caption))
            if (sim >= 0.55) {
                score += 48.0 * sim + 15.0
            } else if (sim >= 0.35) {
                score += 32.0 * sim
            }

            // 3. Shared rare creator-specific hashtag (e.g., #30daybuild)
            val sharedRareTags = item.hashtags.filter { it in anchorRareTags }
            if (sharedRareTags.isNotEmpty()) {
                score += (sharedRareTags.size * 22.0).coerceAtMost(44.0)
            }

            // 4. Shared original audio (only if reused by multiple, not every single Reel)
            if (anchorAudio != null && item.audioId == anchorAudio) {
                val reused = audioCounts[anchorAudio] ?: 0
                if (reused in 2..40) {
                    score += 20.0
                }
            }

            score >= 45.0
        }

        val isSeriesDetected = scoredCandidates.size >= 2

        val orderedSeries = if (isSeriesDetected) {
            val withNumbers = scoredCandidates.count { it.episodeNumber != null }
            val distinctNums = scoredCandidates.mapNotNull { it.episodeNumber }.toSet().size
            if (withNumbers >= 2 && distinctNums >= 2) {
                scoredCandidates.sortedWith(
                    compareBy<ReelItem> { it.episodeNumber ?: Int.MAX_VALUE }
                        .thenBy { it.timestamp }
                )
            } else {
                scoredCandidates
            }
        } else {
            listOf(anchor)
        }

        val seriesTitle = buildSeriesTitle(anchor, anchorMarker, anchorRareTags, isSeriesDetected)
        val stableId = if (isSeriesDetected) {
            val slug = seriesTitle.lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
                .take(40)
            "series:${anchor.username}:$slug"
        } else {
            "all:${anchor.username}"
        }

        return SeriesDetectionResult(
            isSeriesDetected = isSeriesDetected,
            seriesId = stableId,
            title = seriesTitle,
            seriesReels = orderedSeries,
            allReelsOrdered = allOrdered,
            recommendedMode = if (isSeriesDetected) ViewMode.SERIES else ViewMode.ALL_REELS
        )
    }

    private fun buildSeriesTitle(
        anchor: ReelItem,
        anchorMarker: EpisodeMarker?,
        rareTags: Set<String>,
        isSeries: Boolean
    ): String {
        if (!isSeries) return "@${anchor.username} Reels"

        val stem = anchorMarker?.seriesStem?.trim()
        if (!stem.isNullOrBlank()) {
            val pretty = stem.replaceFirstChar { it.uppercase() }
            return if (anchorMarker.totalCount != null) {
                "$pretty (${anchorMarker.label}s 1–${anchorMarker.totalCount})"
            } else {
                "$pretty (${anchorMarker.label}s)"
            }
        }

        if (anchorMarker != null) {
            return if (anchorMarker.totalCount != null) {
                "@${anchor.username} · ${anchorMarker.label} 1–${anchorMarker.totalCount}"
            } else {
                "@${anchor.username} · ${anchorMarker.label} Series"
            }
        }

        if (rareTags.isNotEmpty()) {
            return "#${rareTags.first()} · @${anchor.username}"
        }

        val snippet = anchor.displayCaption().take(34)
        return if (anchor.displayCaption().length > 34) "$snippet…" else snippet
    }
}
