package com.personal.reelseries.domain

import java.math.BigInteger

/**
 * Extracts Instagram Reel/Post shortcodes and optional usernames from any shared text or URL,
 * and converts between Instagram shortcodes and numeric media IDs.
 */
object UrlExtractor {

    private const val IG_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    // Matches:
    //   https://www.instagram.com/reel/CxYz1234/?igsh=...
    //   https://instagram.com/reels/CxYz1234/
    //   https://www.instagram.com/some.user/reel/CxYz1234/
    //   https://www.instagram.com/p/CxYz1234/
    //   https://instagr.am/reel/CxYz1234/
    private val REEL_URL_REGEX = Regex(
        """https?://(?:www\.|m\.)?(?:instagram\.com|instagr\.am)/(?:([A-Za-z0-9._]+)/)?(?:reel|reels|p)/([A-Za-z0-9_-]{5,32})""",
        RegexOption.IGNORE_CASE
    )

    private val USERNAME_EXCLUDES = setOf(
        "reel", "reels", "p", "stories", "explore", "accounts", "tv", "direct", "share", "audio"
    )

    data class ParsedInstagramLink(
        val shortcode: String,
        val usernameHint: String? = null,
        val canonicalUrl: String = "https://www.instagram.com/reel/$shortcode/"
    )

    fun extractFromText(rawText: String?): ParsedInstagramLink? {
        if (rawText.isNullOrBlank()) return null
        val match = REEL_URL_REGEX.find(rawText) ?: return null
        val rawUser = match.groupValues[1].takeIf {
            it.isNotBlank() && it.lowercase() !in USERNAME_EXCLUDES
        }
        val shortcode = match.groupValues[2].trim()
        if (shortcode.isEmpty()) return null
        return ParsedInstagramLink(
            shortcode = shortcode,
            usernameHint = rawUser,
            canonicalUrl = "https://www.instagram.com/reel/$shortcode/"
        )
    }

    /**
     * Converts a standard Instagram shortcode (URL-safe base64) into its numeric media PK string.
     * Example: "CxYz..." -> "319..."
     */
    fun shortcodeToMediaId(shortcode: String): String? {
        val clean = shortcode.trim()
        if (clean.isEmpty()) return null
        // Private / share shortcodes can exceed normal length; handle safely up to 20 chars
        if (clean.length > 20) return null
        var id = BigInteger.ZERO
        val base = BigInteger.valueOf(64L)
        for (ch in clean) {
            val idx = IG_ALPHABET.indexOf(ch)
            if (idx < 0) return null
            id = id.multiply(base).add(BigInteger.valueOf(idx.toLong()))
        }
        return id.toString()
    }

    fun isValidUsername(username: String?): Boolean {
        if (username.isNullOrBlank()) return false
        val lower = username.lowercase()
        return lower !in USERNAME_EXCLUDES && Regex("^[A-Za-z0-9._]{1,30}$").matches(username)
    }
}
