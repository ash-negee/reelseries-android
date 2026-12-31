package com.personal.reelseries.instagram

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.personal.reelseries.data.CreatorCacheEntry
import com.personal.reelseries.data.DiagnosticLog
import com.personal.reelseries.data.FetchOutcome
import com.personal.reelseries.data.LocalStore
import com.personal.reelseries.data.ReelItem
import com.personal.reelseries.domain.UrlExtractor
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Coordinates the 3-tier Instagram Reels indexing strategy using an on-device hidden WebView
 * parked on https://www.instagram.com/ so requests reuse your real browser login session:
 *
 *  - Tier 1: Local device cache (instant, 0 network calls).
 *  - Tier 2: Same-origin WebView JS fetch (/api/v1/media/{id}/info/ -> /api/v1/clips/user/).
 *  - Tier 3: DOM scanner fallback on /{username}/reels/ if an internal endpoint changes.
 */
class IgRepository(
    private val context: Context,
    private val store: LocalStore
) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val bridgeMutex = Mutex()
    private val pendingCalls = ConcurrentHashMap<String, CompletableDeferred<JSONObject>>()
    private val bridgeScript: String by lazy {
        context.assets.open("ig_bridge.js").bufferedReader().use { it.readText() }
    }

    private var webView: WebView? = null
    private var currentLoadedOrigin: String = ""
    private var pageLoadedDeferred: CompletableDeferred<String>? = null

    private val _diagnostics = MutableStateFlow<List<DiagnosticLog>>(emptyList())
    val diagnostics: StateFlow<List<DiagnosticLog>> = _diagnostics.asStateFlow()

    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    private fun log(tier: String, message: String, isError: Boolean = false) {
        val entry = DiagnosticLog(
            timeLabel = timeFmt.format(Date()),
            tier = tier,
            message = message,
            isError = isError
        )
        val current = _diagnostics.value
        _diagnostics.value = (current + entry).takeLast(60)
    }

    fun clearDiagnostics() {
        _diagnostics.value = emptyList()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun ensureWebView(): WebView = withContext(Dispatchers.Main) {
        webView?.let { return@withContext it }

        val wv = WebView(context.applicationContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.blockNetworkImage = false
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.userAgentString = IgSessionManager.buildUserAgent(settings.userAgentString.orEmpty(), desktop = false)

            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

            addJavascriptInterface(object {
                @JavascriptInterface
                fun onBridgeResult(reqId: String, json: String) {
                    val parsed = runCatching { JSONObject(json) }
                        .getOrElse { JSONObject().put("ok", false).put("error", "Invalid JSON") }
                    pendingCalls.remove(reqId)?.complete(parsed)
                }
            }, "ReelSeriesAndroid")

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: android.webkit.WebResourceRequest?
                ): Boolean {
                    return IgSessionManager.isExternalAppScheme(request?.url?.toString())
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    currentLoadedOrigin = url.orEmpty()
                    pageLoadedDeferred?.complete(url.orEmpty())
                }
            }
        }
        wv.layout(0, 0, 1080, 1920)
        webView = wv
        wv
    }

    private suspend fun navigateAndWait(url: String, timeoutMs: Long = 15000L): String? {
        val wv = ensureWebView()
        val deferred = CompletableDeferred<String>()
        withContext(Dispatchers.Main) {
            pageLoadedDeferred = deferred
            wv.loadUrl(url)
        }
        return withTimeoutOrNull(timeoutMs) { deferred.await() }
    }

    private suspend fun injectBridge() {
        val wv = ensureWebView()
        withContext(Dispatchers.Main) {
            wv.evaluateJavascript(bridgeScript, null)
        }
    }

    private suspend fun callBridge(jsCall: (reqId: String) -> String, timeoutMs: Long = 12000L): JSONObject {
        val reqId = UUID.randomUUID().toString()
        val deferred = CompletableDeferred<JSONObject>()
        pendingCalls[reqId] = deferred
        val wv = ensureWebView()
        injectBridge()
        withContext(Dispatchers.Main) {
            wv.evaluateJavascript(jsCall(reqId), null)
        }
        return withTimeoutOrNull(timeoutMs) { deferred.await() }
            ?: run {
                pendingCalls.remove(reqId)
                JSONObject().put("ok", false).put("error", "Timed out waiting for Instagram page")
            }
    }

    private suspend fun ensureOnIgOrigin(): Boolean {
        val onOrigin = currentLoadedOrigin.startsWith("https://www.instagram.com")
        if (onOrigin) return true
        log("Bridge", "Loading instagram.com session context…")
        val loaded = navigateAndWait("https://www.instagram.com/", timeoutMs = 15000L)
        if (loaded == null) {
            log("Bridge", "Failed to load instagram.com origin", isError = true)
            return false
        }
        delay(350)
        return true
    }

    /**
     * Resolves a shared Reel link into its anchor Reel + surrounding creator Reels.
     */
    suspend fun loadReelContext(
        shortcode: String,
        usernameHint: String? = null,
        forceRefresh: Boolean = false,
        onStatus: (String) -> Unit = {}
    ): FetchOutcome = bridgeMutex.withLock {
        val normalizedHint = usernameHint?.takeIf { UrlExtractor.isValidUsername(it) }

        // --- TIER 1: Local Cache ---
        if (!forceRefresh) {
            val cachedPair = if (normalizedHint != null) {
                store.getCreatorCache(normalizedHint)?.let { normalizedHint to it }
            } else {
                store.findCreatorForShortcode(shortcode)
            }
            if (cachedPair != null) {
                val (cachedUser, entry) = cachedPair
                val anchor = entry.reels.firstOrNull { it.shortcode == shortcode }
                if (anchor != null && !entry.isExpired() && entry.reels.size >= 2) {
                    log("Tier 1 (Cache)", "Hit @$cachedUser (${entry.reels.size} Reels cached)")
                    return FetchOutcome.Success(
                        anchorReel = anchor.copy(sourceTier = "cache"),
                        creatorReels = entry.reels,
                        userId = entry.userId,
                        nextCursor = entry.nextCursor,
                        hasMore = entry.hasMore,
                        tierUsed = "cache",
                        note = "Loaded from phone cache"
                    )
                }
            }
        }

        if (!IgSessionManager.isLoggedIn()) {
            log("Session", "No Instagram session cookies found", isError = true)
            return FetchOutcome.NeedsLogin("Sign in to Instagram once inside ReelSeries so it can read creator Reels.")
        }

        // --- TIER 2: Same-Origin WebView API Fetch ---
        onStatus("Connecting to Instagram session…")
        if (!ensureOnIgOrigin()) {
            return FetchOutcome.Error("Couldn't reach instagram.com. Check your connection and try again.")
        }

        var anchorReel: ReelItem? = null
        var username = normalizedHint.orEmpty()
        var userId: String? = null
        var loginRequired = false

        val mediaId = UrlExtractor.shortcodeToMediaId(shortcode)
        if (mediaId != null) {
            onStatus("Looking up Reel details…")
            val mediaRes = callBridge({ reqId ->
                "window.__ReelSeriesBridge.fetchMediaInfo('$reqId', '$mediaId');"
            })
            val status = mediaRes.optInt("status", 0)
            if (mediaRes.optBoolean("loginRequired", false)) {
                loginRequired = true
                log("Tier 2 (API)", "media/info HTTP $status → login required", isError = true)
            } else if (mediaRes.optBoolean("ok", false)) {
                val obj = mediaRes.optJSONObject("item")
                if (obj != null) {
                    anchorReel = parseReelJson(obj, fallbackUser = username, tier = "api")
                    if (anchorReel.username.isNotBlank()) username = anchorReel.username
                    userId = obj.optString("userId").takeIf { it.isNotBlank() }
                    log("Tier 2 (API)", "media/info OK (@$username)")
                }
            } else {
                log("Tier 2 (API)", "media/info failed HTTP $status: ${mediaRes.optString("error")}", isError = true)
            }
        }

        if (loginRequired) {
            return FetchOutcome.NeedsLogin("Your Instagram session expired. Please sign in again.")
        }

        // If API media lookup didn't give us @username, load the Reel page directly and read meta/DOM tags
        if (username.isBlank()) {
            onStatus("Finding creator from Reel page…")
            val reelUrl = "https://www.instagram.com/reel/$shortcode/"
            navigateAndWait(reelUrl, timeoutMs = 15000L)
            delay(500)
            val metaRes = callBridge({ reqId ->
                "window.__ReelSeriesBridge.extractReelMetaFromPage('$reqId');"
            })
            val itemObj = metaRes.optJSONObject("item")
            if (itemObj != null) {
                val foundUser = itemObj.optString("username").trim()
                if (UrlExtractor.isValidUsername(foundUser)) {
                    username = foundUser
                    if (anchorReel == null) {
                        anchorReel = ReelItem(
                            shortcode = shortcode,
                            username = username,
                            mediaId = mediaId,
                            caption = itemObj.optString("caption"),
                            thumbnailUrl = itemObj.optString("thumbnailUrl"),
                            sourceTier = "dom"
                        )
                    }
                    log("Tier 2 (Meta)", "Found creator @$username from Reel page")
                }
            }
        }

        if (username.isBlank() && userId.isNullOrBlank()) {
            log("Tier 2", "Could not determine creator username for $shortcode", isError = true)
            return FetchOutcome.Error(
                message = "Couldn't detect which creator posted this Reel. Try opening it inside the browser fallback.",
                fallbackUrl = "https://www.instagram.com/reel/$shortcode/"
            )
        }

        // Resolve userId if needed for clips API
        if (userId.isNullOrBlank() && username.isNotBlank()) {
            onStatus("Finding @$username's Reels…")
            val profRes = callBridge({ reqId ->
                "window.__ReelSeriesBridge.fetchProfileId('$reqId', '${escapeJs(username)}');"
            })
            if (profRes.optBoolean("loginRequired", false)) {
                return FetchOutcome.NeedsLogin("Your Instagram session expired. Please sign in again.")
            }
            if (profRes.optBoolean("ok", false)) {
                userId = profRes.optString("userId").takeIf { it.isNotBlank() }
                log("Tier 2 (API)", "web_profile_info OK (userId resolved)")
            } else {
                log("Tier 2 (API)", "web_profile_info failed HTTP ${profRes.optInt("status")}: ${profRes.optString("error")}", isError = true)
            }
        }

        // Paginate /api/v1/clips/user/ with a safe cap (max 5 pages) stopping once anchor + neighbors are found
        if (!userId.isNullOrBlank()) {
            val collected = linkedMapOf<String, ReelItem>()
            if (anchorReel != null) collected[anchorReel.shortcode] = anchorReel

            var cursor: String? = null
            var hasMore = true
            var page = 0
            val maxPages = 6
            var anchorFoundInFeed = false
            var pagesAfterAnchor = 0

            while (page < maxPages && hasMore) {
                page++
                onStatus("Loading @$username's Reels (page $page)…")
                val uid = userId
                val currentCursor = cursor
                val res = callBridge({ reqId ->
                    val maxIdArg = if (currentCursor.isNullOrBlank()) "''" else "'${escapeJs(currentCursor)}'"
                    "window.__ReelSeriesBridge.fetchUserClips('$reqId', '${escapeJs(uid)}', $maxIdArg, 18);"
                })

                if (res.optBoolean("loginRequired", false)) {
                    log("Tier 2 (API)", "clips/user login required", isError = true)
                    return FetchOutcome.NeedsLogin("Your Instagram session expired. Please sign in again.")
                }

                if (!res.optBoolean("ok", false)) {
                    log("Tier 2 (API)", "clips/user page $page failed HTTP ${res.optInt("status")}: ${res.optString("error")}", isError = true)
                    break
                }

                val arr = res.optJSONArray("items")
                val count = arr?.length() ?: 0
                for (i in 0 until count) {
                    val obj = arr?.optJSONObject(i) ?: continue
                    val reel = parseReelJson(obj, fallbackUser = username, tier = "api")
                    if (reel.shortcode.isNotBlank()) {
                        collected[reel.shortcode] = reel
                        if (reel.shortcode == shortcode) {
                            anchorFoundInFeed = true
                            anchorReel = reel
                        }
                    }
                }
                log("Tier 2 (API)", "clips/user page $page → $count Reels (total ${collected.size})")

                cursor = res.optString("nextCursor").takeIf { it.isNotBlank() }
                hasMore = res.optBoolean("hasMore", false) && !cursor.isNullOrBlank()

                if (anchorFoundInFeed) {
                    pagesAfterAnchor++
                    // Grab 1 full extra page AFTER the page containing the anchor so older Prev/series episodes are loaded
                    if (pagesAfterAnchor >= 2) break
                }

                if (page < maxPages && hasMore) delay(350)
            }

            if (collected.size >= 2 || anchorFoundInFeed) {
                val finalAnchor = anchorReel ?: collected[shortcode] ?: ReelItem(shortcode, username, sourceTier = "api")
                if (!collected.containsKey(finalAnchor.shortcode)) collected[finalAnchor.shortcode] = finalAnchor
                val list = collected.values.toList()
                store.saveCreatorCache(
                    CreatorCacheEntry(
                        username = username,
                        userId = userId,
                        reels = list,
                        nextCursor = cursor,
                        hasMore = hasMore
                    )
                )
                return FetchOutcome.Success(
                    anchorReel = finalAnchor,
                    creatorReels = list,
                    userId = userId,
                    nextCursor = cursor,
                    hasMore = hasMore,
                    tierUsed = "api",
                    note = if (anchorFoundInFeed) "" else "Loaded latest ${list.size} Reels; tap Load older if needed"
                )
            }
        }

        // --- TIER 3: DOM Reels-Tab Scanner Fallback ---
        if (username.isNotBlank()) {
            onStatus("Switching to Reels tab scan for @$username…")
            log("Tier 3 (DOM)", "Scanning https://www.instagram.com/$username/reels/")
            val profileReelsUrl = "https://www.instagram.com/$username/reels/"
            navigateAndWait(profileReelsUrl, timeoutMs = 15000L)
            delay(1200)

            val collected = linkedMapOf<String, ReelItem>()
            var foundAnchor = false
            val maxScrolls = 7

            for (attempt in 0 until maxScrolls) {
                val domRes = callBridge({ reqId ->
                    "window.__ReelSeriesBridge.scrapeReelsDom('$reqId', '${escapeJs(username)}');"
                })
                val arr = domRes.optJSONArray("items")
                val count = arr?.length() ?: 0
                for (i in 0 until count) {
                    val obj = arr?.optJSONObject(i) ?: continue
                    val sc = obj.optString("shortcode")
                    if (sc.isBlank()) continue
                    val thumb = obj.optString("thumbnailUrl").replace("&amp;", "&").trim()
                    val cap = obj.optString("caption")
                    val prev = collected[sc]
                    val reel = if (prev != null) {
                        prev.copy(
                            caption = if (prev.caption.isBlank()) cap else prev.caption,
                            thumbnailUrl = if (prev.thumbnailUrl.isBlank()) thumb else prev.thumbnailUrl
                        )
                    } else {
                        ReelItem(
                            shortcode = sc,
                            username = obj.optString("username").ifBlank { username },
                            caption = cap,
                            thumbnailUrl = thumb,
                            timestamp = 0L,
                            sourceTier = "dom"
                        )
                    }
                    collected[sc] = reel
                    if (sc == shortcode) {
                        foundAnchor = true
                        if (anchorReel == null || anchorReel.thumbnailUrl.isBlank()) anchorReel = reel
                    }
                }
                val withThumbs = collected.values.count { it.thumbnailUrl.isNotBlank() }
                log("Tier 3 (DOM)", "Scan step ${attempt + 1} → ${collected.size} Reels ($withThumbs thumbs, anchor=${if (foundAnchor) "found" else "searching"})")
                if (foundAnchor && attempt >= 1) break
                withContext(Dispatchers.Main) {
                    ensureWebView().evaluateJavascript("window.__ReelSeriesBridge.scrollDownOnce();", null)
                }
                delay(900)
            }

            if (collected.isNotEmpty()) {
                val finalAnchor = anchorReel ?: ReelItem(shortcode, username, sourceTier = "dom")
                if (!collected.containsKey(shortcode)) collected[shortcode] = finalAnchor
                val list = collected.values.toList()
                val canLoadMore = list.size >= 6
                store.saveCreatorCache(
                    CreatorCacheEntry(
                        username = username,
                        userId = userId,
                        reels = list,
                        hasMore = canLoadMore
                    )
                )
                return FetchOutcome.Success(
                    anchorReel = finalAnchor,
                    creatorReels = list,
                    userId = userId,
                    nextCursor = null,
                    hasMore = canLoadMore,
                    tierUsed = "dom",
                    note = "Scanned ${list.size} Reels from @$username's tab"
                )
            }
        }

        return FetchOutcome.Error(
            message = "Couldn't read @$username's Reels right now. Tap Open Profile to browse directly or check Debug Info.",
            fallbackUsername = username,
            fallbackUrl = "https://www.instagram.com/$username/reels/"
        )
    }

    /**
     * Loads the next older page of Reels for a creator using the saved API cursor,
     * or falls back to scrolling the creator's /{username}/reels/ tab when in DOM mode.
     */
    suspend fun loadMoreReels(
        username: String,
        userId: String?,
        cursor: String?,
        anchorShortcode: String
    ): FetchOutcome = bridgeMutex.withLock {
        if (!IgSessionManager.isLoggedIn()) {
            return FetchOutcome.NeedsLogin("Please sign in to Instagram to load older Reels.")
        }

        val existing = store.getCreatorCache(username)?.reels.orEmpty()
        val collected = linkedMapOf<String, ReelItem>()
        existing.forEach { collected[it.shortcode] = it }
        val beforeCount = collected.size

        // Path A: Cursor-based API pagination when we have both userId and cursor
        if (!userId.isNullOrBlank() && !cursor.isNullOrBlank()) {
            if (!ensureOnIgOrigin()) {
                return FetchOutcome.Error("Couldn't reach instagram.com.")
            }
            val res = callBridge({ reqId ->
                "window.__ReelSeriesBridge.fetchUserClips('$reqId', '${escapeJs(userId)}', '${escapeJs(cursor)}', 24);"
            })
            if (res.optBoolean("loginRequired", false)) {
                return FetchOutcome.NeedsLogin("Your Instagram session expired. Please sign in again.")
            }
            if (res.optBoolean("ok", false)) {
                val arr = res.optJSONArray("items")
                val count = arr?.length() ?: 0
                for (i in 0 until count) {
                    val obj = arr?.optJSONObject(i) ?: continue
                    val reel = parseReelJson(obj, fallbackUser = username, tier = "api")
                    if (reel.shortcode.isNotBlank()) collected[reel.shortcode] = reel
                }

                val nextCursor = res.optString("nextCursor").takeIf { it.isNotBlank() && it != cursor }
                val newAdded = collected.size - beforeCount
                val hasMore = res.optBoolean("hasMore", false) && !nextCursor.isNullOrBlank() && newAdded > 0
                val list = collected.values.toList()
                log("Load More", "API +$newAdded older Reels (total ${list.size}, hasMore=$hasMore)")

                store.saveCreatorCache(
                    CreatorCacheEntry(
                        username = username,
                        userId = userId,
                        reels = list,
                        nextCursor = nextCursor,
                        hasMore = hasMore
                    )
                )

                val anchor = list.firstOrNull { it.shortcode == anchorShortcode }
                    ?: ReelItem(anchorShortcode, username, sourceTier = "api")
                return FetchOutcome.Success(
                    anchorReel = anchor,
                    creatorReels = list,
                    userId = userId,
                    nextCursor = nextCursor,
                    hasMore = hasMore,
                    tierUsed = "api",
                    note = if (newAdded > 0) "Loaded +$newAdded older Reels (${list.size} total)" else "No older Reels found"
                )
            } else {
                log("Load More", "API failed HTTP ${res.optInt("status")}: ${res.optString("error")} → trying Reels tab scroll", isError = true)
            }
        }

        // Path B: Fallback DOM scroll on /{username}/reels/ (handles DOM-mode & stale/missing cursors)
        if (username.isBlank()) {
            return FetchOutcome.Error("Couldn't determine creator username to load older Reels.")
        }

        val profileReelsUrl = "https://www.instagram.com/$username/reels/"
        val alreadyOnReelsTab = currentLoadedOrigin.startsWith(profileReelsUrl)
        if (!alreadyOnReelsTab) {
            log("Load More (DOM)", "Opening $profileReelsUrl")
            navigateAndWait(profileReelsUrl, timeoutMs = 15000L)
            delay(1100)
        }

        var stalledScrolls = 0
        for (attempt in 0 until 6) {
            val beforeStep = collected.size
            withContext(Dispatchers.Main) {
                ensureWebView().evaluateJavascript("window.__ReelSeriesBridge.scrollDownOnce();", null)
            }
            delay(950)
            val domRes = callBridge({ reqId ->
                "window.__ReelSeriesBridge.scrapeReelsDom('$reqId', '${escapeJs(username)}');"
            })
            val arr = domRes.optJSONArray("items")
            val count = arr?.length() ?: 0
            for (i in 0 until count) {
                val obj = arr?.optJSONObject(i) ?: continue
                val sc = obj.optString("shortcode")
                if (sc.isBlank()) continue
                val thumb = obj.optString("thumbnailUrl").replace("&amp;", "&").trim()
                val cap = obj.optString("caption")
                val prev = collected[sc]
                if (prev != null) {
                    collected[sc] = prev.copy(
                        caption = if (prev.caption.isBlank()) cap else prev.caption,
                        thumbnailUrl = if (prev.thumbnailUrl.isBlank()) thumb else prev.thumbnailUrl
                    )
                } else {
                    collected[sc] = ReelItem(
                        shortcode = sc,
                        username = obj.optString("username").ifBlank { username },
                        caption = cap,
                        thumbnailUrl = thumb,
                        timestamp = 0L,
                        sourceTier = "dom"
                    )
                }
            }
            val addedStep = collected.size - beforeStep
            if (addedStep == 0) {
                stalledScrolls++
                if (stalledScrolls >= 2) break
            } else {
                stalledScrolls = 0
                if (collected.size - beforeCount >= 12) break
            }
            log("Load More (DOM)", "Step ${attempt + 1}: +$addedStep (total ${collected.size})")
        }

        val newAdded = collected.size - beforeCount
        val hasMore = newAdded > 0
        val list = collected.values.toList()
        val withThumbs = list.count { it.thumbnailUrl.isNotBlank() }
        log("Load More (DOM)", "Done: +$newAdded older Reels (total ${list.size}, $withThumbs thumbs, hasMore=$hasMore)")

        store.saveCreatorCache(
            CreatorCacheEntry(
                username = username,
                userId = userId,
                reels = list,
                nextCursor = null,
                hasMore = hasMore
            )
        )

        val anchor = list.firstOrNull { it.shortcode == anchorShortcode }
            ?: ReelItem(anchorShortcode, username, sourceTier = "dom")
        return FetchOutcome.Success(
            anchorReel = anchor,
            creatorReels = list,
            userId = userId,
            nextCursor = null,
            hasMore = hasMore,
            tierUsed = "dom",
            note = if (newAdded > 0) "Loaded +$newAdded older Reels (${list.size} total)" else "Reached the end of @$username's Reels"
        )
    }

    private fun parseReelJson(obj: JSONObject, fallbackUser: String, tier: String): ReelItem {
        val sc = obj.optString("shortcode")
        val user = obj.optString("username").ifBlank { fallbackUser }
        return ReelItem(
            shortcode = sc,
            username = user,
            url = "https://www.instagram.com/reel/$sc/",
            mediaId = obj.optString("mediaId").takeIf { it.isNotBlank() },
            timestamp = obj.optLong("timestamp", 0L),
            caption = obj.optString("caption", ""),
            thumbnailUrl = obj.optString("thumbnailUrl", "").replace("&amp;", "&").trim(),
            audioId = obj.optString("audioId").takeIf { it.isNotBlank() },
            audioTitle = obj.optString("audioTitle").takeIf { it.isNotBlank() },
            sourceTier = tier
        )
    }

    private fun escapeJs(raw: String): String = raw
        .replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\n", "")
        .replace("\r", "")

    fun destroy() {
        mainHandler.post {
            pendingCalls.values.forEach { it.cancel() }
            pendingCalls.clear()
            webView?.destroy()
            webView = null
        }
    }
}
