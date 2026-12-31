package com.personal.reelseries

import com.personal.reelseries.update.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun comparesSemanticVersionsNumerically() {
        assertTrue(UpdateChecker.isNewerVersion("v1.2.2", "1.2.1"))
        assertTrue(UpdateChecker.isNewerVersion("v1.10.0", "1.2.9"))
        assertTrue(UpdateChecker.isNewerVersion("1.3", "1.2.9"))
        assertFalse(UpdateChecker.isNewerVersion("v1.2.1", "1.2.1"))
        assertFalse(UpdateChecker.isNewerVersion("v1.2.0", "1.2.1"))
        assertFalse(UpdateChecker.isNewerVersion("invalid", "1.2.1"))
    }

    @Test
    fun parsesNewerReleaseWithApkAsset() {
        val json = """
            {
              "tag_name": "v1.3.0",
              "draft": false,
              "prerelease": false,
              "html_url": "https://github.com/ash-negee/reelseries-android/releases/tag/v1.3.0",
              "body": "## What's Changed\n* Faster grid loading\n- Bug fixes\n**Full Changelog**: https://example.com",
              "assets": [
                {
                  "name": "ReelSeries.apk.sha256",
                  "browser_download_url": "https://github.com/ash-negee/reelseries-android/releases/download/v1.3.0/ReelSeries.apk.sha256"
                },
                {
                  "name": "ReelSeries.apk",
                  "browser_download_url": "https://github.com/ash-negee/reelseries-android/releases/download/v1.3.0/ReelSeries.apk"
                }
              ]
            }
        """.trimIndent()

        val update = UpdateChecker.parseReleaseJson(json, "1.2.2")
        assertNotNull(update)
        assertEquals("1.3.0", update!!.versionName)
        assertEquals("v1.3.0", update.tagName)
        assertEquals(
            "https://github.com/ash-negee/reelseries-android/releases/download/v1.3.0/ReelSeries.apk",
            update.downloadUrl
        )
        assertTrue(update.releaseNotes.contains("Faster grid loading"))
        assertFalse(update.releaseNotes.contains("Full Changelog"))
    }

    @Test
    fun ignoresSameVersionDraftPrereleaseAndMalformedJson() {
        val same = """{"tag_name":"v1.2.2","draft":false,"prerelease":false}"""
        val draft = """{"tag_name":"v1.3.0","draft":true,"prerelease":false}"""
        val pre = """{"tag_name":"v1.3.0-beta1","draft":false,"prerelease":true}"""

        assertNull(UpdateChecker.parseReleaseJson(same, "1.2.2"))
        assertNull(UpdateChecker.parseReleaseJson(draft, "1.2.2"))
        assertNull(UpdateChecker.parseReleaseJson(pre, "1.2.2"))
        assertNull(UpdateChecker.parseReleaseJson("{bad json", "1.2.2"))
    }

    @Test
    fun fallsBackToEvergreenUrlWhenApkAssetMissing() {
        val json = """{"tag_name":"v1.4.0","draft":false,"prerelease":false,"assets":[]}"""
        val update = UpdateChecker.parseReleaseJson(json, "1.2.2")
        assertNotNull(update)
        assertEquals(UpdateChecker.FALLBACK_APK_URL, update!!.downloadUrl)
    }
}
