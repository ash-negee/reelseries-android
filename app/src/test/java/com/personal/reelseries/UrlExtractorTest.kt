package com.personal.reelseries.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class UrlExtractorTest {

    @Test
    fun extractsStandardReelUrlWithTrackingParams() {
        val parsed = UrlExtractor.extractFromText(
            "Check this out https://www.instagram.com/reel/C8xYz_12aB/?igsh=MW9abc123=="
        )
        assertNotNull(parsed)
        assertEquals("C8xYz_12aB", parsed?.shortcode)
        assertNull(parsed?.usernameHint)
        assertEquals("https://www.instagram.com/reel/C8xYz_12aB/", parsed?.canonicalUrl)
    }

    @Test
    fun extractsUserScopedReelUrl() {
        val parsed = UrlExtractor.extractFromText("https://instagram.com/tech.creator/reel/DB12345abc/")
        assertNotNull(parsed)
        assertEquals("DB12345abc", parsed?.shortcode)
        assertEquals("tech.creator", parsed?.usernameHint)
    }

    @Test
    fun extractsPostAndReelsVariants() {
        assertEquals("AbCde12345", UrlExtractor.extractFromText("https://www.instagram.com/reels/AbCde12345/")?.shortcode)
        assertEquals("ZyXwv98765", UrlExtractor.extractFromText("https://www.instagram.com/p/ZyXwv98765/")?.shortcode)
        assertEquals("Short123", UrlExtractor.extractFromText("https://instagr.am/reel/Short123")?.shortcode)
    }

    @Test
    fun ignoresNonInstagramText() {
        assertNull(UrlExtractor.extractFromText("hello world"))
        assertNull(UrlExtractor.extractFromText("https://youtube.com/shorts/abc123"))
    }

    @Test
    fun convertsShortcodeToNumericMediaId() {
        // Known Instagram base64 test vector: "B" -> 1, "BA" -> 64
        assertEquals("1", UrlExtractor.shortcodeToMediaId("B"))
        assertEquals("64", UrlExtractor.shortcodeToMediaId("BA"))
        assertNotNull(UrlExtractor.shortcodeToMediaId("C8xYz_12aB"))
        assertNull(UrlExtractor.shortcodeToMediaId("bad!code"))
    }
}
