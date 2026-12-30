package com.personal.reelseries.instagram

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IgSessionManagerTest {

    @Test
    fun stripsWvAndVersionFromMobileWebViewUserAgent() {
        val raw = "Mozilla/5.0 (Linux; Android 14; Pixel 8 Build/AP1A; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/131.0.6778.100 Mobile Safari/537.36"
        val cleaned = IgSessionManager.buildUserAgent(raw, desktop = false)
        assertFalse(cleaned.contains("; wv"))
        assertFalse(cleaned.contains("Version/4.0"))
        assertTrue(cleaned.contains("Chrome/131.0.6778.100 Mobile Safari/537.36"))
    }

    @Test
    fun buildsDesktopChromeUserAgent() {
        val raw = "Mozilla/5.0 (Linux; Android 14; wv) AppleWebKit/537.36 Version/4.0 Chrome/131.0.6778.100 Mobile Safari/537.36"
        val desktop = IgSessionManager.buildUserAgent(raw, desktop = true)
        assertEquals(
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.100 Safari/537.36",
            desktop
        )
    }

    @Test
    fun blocksExternalAppSchemesAndAllowsHttp() {
        assertTrue(IgSessionManager.isExternalAppScheme("intent://instagram.com/reel/abc#Intent;end"))
        assertTrue(IgSessionManager.isExternalAppScheme("instagram://user?username=test"))
        assertTrue(IgSessionManager.isExternalAppScheme("market://details?id=com.instagram.android"))
        assertFalse(IgSessionManager.isExternalAppScheme("https://www.instagram.com/accounts/login/"))
        assertFalse(IgSessionManager.isExternalAppScheme("https://www.instagram.com/reel/C123/"))
    }
}
