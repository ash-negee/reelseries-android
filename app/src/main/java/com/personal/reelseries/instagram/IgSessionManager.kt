package com.personal.reelseries.instagram

import android.webkit.CookieManager

/**
 * Checks whether the embedded Chromium WebView has an active Instagram session and
 * normalizes the WebView User-Agent so Instagram serves the standard web login/SPA
 * instead of the broken "; wv" in-app WebView branch.
 */
object IgSessionManager {

    const val IG_ORIGIN = "https://www.instagram.com"
    const val IG_LOGIN_URL = "https://www.instagram.com/accounts/login/"

    fun buildUserAgent(defaultUa: String, desktop: Boolean = false): String {
        if (desktop) {
            val chromeMatch = Regex("""Chrome/([0-9.]+)""").find(defaultUa)?.groupValues?.get(1) ?: "131.0.0.0"
            return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$chromeMatch Safari/537.36"
        }
        return defaultUa
            .replace("; wv", "")
            .replace(Regex("""Version/\d+\.\d+\s*"""), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
    }

    fun isExternalAppScheme(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val lower = url.lowercase()
        return lower.startsWith("intent://") ||
            lower.startsWith("instagram://") ||
            lower.startsWith("fb://") ||
            lower.startsWith("market://") ||
            (!lower.startsWith("http://") && !lower.startsWith("https://") && !lower.startsWith("about:") && !lower.startsWith("data:") && !lower.startsWith("blob:"))
    }

    fun isLoggedIn(): Boolean {
        return runCatching {
            val manager = CookieManager.getInstance()
            val c1 = manager.getCookie(IG_ORIGIN).orEmpty()
            val c2 = manager.getCookie("https://instagram.com").orEmpty()
            val cookies = "$c1; $c2"
            val hasSession = cookies.contains("sessionid=")
            val hasUser = cookies.contains("ds_user_id=")
            hasSession && hasUser
        }.getOrDefault(false)
    }

    fun clearSession(onDone: (() -> Unit)? = null) {
        val manager = CookieManager.getInstance()
        manager.removeAllCookies {
            manager.flush()
            onDone?.invoke()
        }
    }

    fun flushCookies() {
        runCatching { CookieManager.getInstance().flush() }
    }
}
