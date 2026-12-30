package com.personal.reelseries.domain

import com.personal.reelseries.data.ReelItem
import com.personal.reelseries.data.ViewMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeriesDetectorTest {

    @Test
    fun detectsNumberedPartSeriesAndSkipsUnrelatedReels() {
        val reels = listOf(
            ReelItem("r1", "maker", timestamp = 100, caption = "Part 1: Building a smart mirror from scratch #diy"),
            ReelItem("m1", "maker", timestamp = 150, caption = "Funny cat meme today #viral #reels"),
            ReelItem("r2", "maker", timestamp = 200, caption = "Part 2 - Building a smart mirror from scratch #diy"),
            ReelItem("m2", "maker", timestamp = 250, caption = "Quick lunch update! #foodie"),
            ReelItem("r3", "maker", timestamp = 300, caption = "Part 3: Building a smart mirror from scratch #diy"),
            ReelItem("r4", "maker", timestamp = 400, caption = "Part 4: Building a smart mirror from scratch #diy")
        )

        val result = SeriesDetector.detect("r2", reels)
        assertTrue(result.isSeriesDetected)
        assertEquals(ViewMode.SERIES, result.recommendedMode)
        assertEquals(listOf("r1", "r2", "r3", "r4"), result.seriesReels.map { it.shortcode })
        assertEquals(listOf("r1", "m1", "r2", "m2", "r3", "r4"), result.allReelsOrdered.map { it.shortcode })
    }

    @Test
    fun detectsDayOfChallengeSeriesEvenOutOfUploadOrder() {
        val reels = listOf(
            ReelItem("d3", "coder", timestamp = 300, caption = "Day 3/30 learning Rust in public #rust30"),
            ReelItem("d1", "coder", timestamp = 100, caption = "Day 1/30 learning Rust in public #rust30"),
            ReelItem("d2", "coder", timestamp = 200, caption = "Day 2/30 learning Rust in public #rust30"),
            ReelItem("x1", "coder", timestamp = 250, caption = "New mechanical keyboard unboxing!")
        )

        val result = SeriesDetector.detect("d3", reels)
        assertTrue(result.isSeriesDetected)
        assertEquals(listOf("d1", "d2", "d3"), result.seriesReels.map { it.shortcode })
    }

    @Test
    fun fallsBackToAllReelsWhenCaptionsAreEmpty() {
        val reels = listOf(
            ReelItem("a3", "silent", timestamp = 300, caption = ""),
            ReelItem("a1", "silent", timestamp = 100, caption = ""),
            ReelItem("a2", "silent", timestamp = 200, caption = "")
        )

        val result = SeriesDetector.detect("a2", reels)
        assertFalse(result.isSeriesDetected)
        assertEquals(ViewMode.ALL_REELS, result.recommendedMode)
        // Prev/Next still works chronologically!
        assertEquals(listOf("a1", "a2", "a3"), result.allReelsOrdered.map { it.shortcode })
    }

    @Test
    fun fallsBackToAllReelsForStandaloneNonSeriesReel() {
        val reels = listOf(
            ReelItem("s1", "chef", timestamp = 100, caption = "Spicy ramen recipe in 5 minutes"),
            ReelItem("s2", "chef", timestamp = 200, caption = "How to sharpen kitchen knives properly"),
            ReelItem("s3", "chef", timestamp = 300, caption = "Weekend trip to Manali mountains")
        )

        val result = SeriesDetector.detect("s2", reels)
        assertFalse(result.isSeriesDetected)
        assertEquals(ViewMode.ALL_REELS, result.recommendedMode)
        assertEquals(listOf("s1", "s2", "s3"), result.allReelsOrdered.map { it.shortcode })
    }

    @Test
    fun preservesReversedDomOrderWhenTimestampsAreMissing() {
        // DOM fallback returns newest -> oldest
        val domReels = listOf(
            ReelItem("newest", "creator", timestamp = 0L, sourceTier = "dom"),
            ReelItem("middle", "creator", timestamp = 0L, sourceTier = "dom"),
            ReelItem("oldest", "creator", timestamp = 0L, sourceTier = "dom")
        )

        val result = SeriesDetector.detect("middle", domReels)
        assertEquals(ViewMode.ALL_REELS, result.recommendedMode)
        // Ordered oldest -> newest so Prev = oldest, Next = newest
        assertEquals(listOf("oldest", "middle", "newest"), result.allReelsOrdered.map { it.shortcode })
    }

    @Test
    fun parsesCommonEpisodeFormats() {
        assertEquals(4, SeriesDetector.parseEpisodeMarker("Episode 4 - How rockets land")?.episodeNumber)
        assertEquals(12, SeriesDetector.parseEpisodeMarker("Day 12 of 100: Morning routine")?.episodeNumber)
        assertEquals(100, SeriesDetector.parseEpisodeMarker("Day 12 of 100: Morning routine")?.totalCount)
        assertEquals(3, SeriesDetector.parseEpisodeMarker("Pt. 3 cooking series")?.episodeNumber)
        assertEquals(2, SeriesDetector.parseEpisodeMarker("2/10 easy tricks")?.episodeNumber)
        assertEquals(10, SeriesDetector.parseEpisodeMarker("2/10 easy tricks")?.totalCount)
        assertEquals(7, SeriesDetector.parseEpisodeMarker("#7 quick tip")?.episodeNumber)
    }
}
