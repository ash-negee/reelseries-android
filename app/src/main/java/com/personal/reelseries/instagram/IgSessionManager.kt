package com.personal.reelseries.instagram

import android.webkit.CookieManager

/**
 * Checks whether the embedded Chromium WebView has an active Instagram session.
 * Only inspects cookie *presence* (boolean) — never logs or exports cookie values.
 */
object IgSessionManager {

    const val IG_ORIGIN = "https://www.instagram.com"
    const val IG_LOGIN_URL = "https://www.instagram.com/accounts/login/"

    fun isLoggedIn(): Boolean {
        return runCatching {
            val cookies = CookieManager.getInstance().getCookie(IG_ORIGIN).orEmpty()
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
