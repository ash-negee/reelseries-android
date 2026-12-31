package com.personal.reelseries

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.personal.reelseries.data.FetchOutcome
import com.personal.reelseries.data.LocalStore
import com.personal.reelseries.data.ReelItem
import com.personal.reelseries.data.SavedSeries
import com.personal.reelseries.data.ViewMode
import com.personal.reelseries.domain.SeriesDetector
import com.personal.reelseries.domain.UrlExtractor
import com.personal.reelseries.instagram.IgRepository
import com.personal.reelseries.instagram.IgSessionManager
import com.personal.reelseries.ui.HomeScreen
import com.personal.reelseries.ui.LoginWebScreen
import com.personal.reelseries.ui.ReelColors
import com.personal.reelseries.ui.ReelSeriesTheme
import com.personal.reelseries.ui.SeriesScreen
import com.personal.reelseries.ui.SeriesUiState
import com.personal.reelseries.update.AvailableUpdate
import com.personal.reelseries.update.UpdateChecker
import kotlinx.coroutines.launch

private sealed class AppScreen {
    data object Home : AppScreen()
    data object Series : AppScreen()
    data class Web(val url: String, val title: String) : AppScreen()
}

class MainActivity : ComponentActivity() {

    private lateinit var store: LocalStore
    private lateinit var repository: IgRepository

    private var currentScreen by mutableStateOf<AppScreen>(AppScreen.Home)
    private var returnScreenAfterLogin: AppScreen = AppScreen.Home
    private var isLoggedIn by mutableStateOf(false)
    private var savedSeries by mutableStateOf<List<SavedSeries>>(emptyList())
    private var recentReels by mutableStateOf<List<com.personal.reelseries.data.RecentReelEntry>>(emptyList())

    private var seriesState by mutableStateOf<SeriesUiState?>(null)
    private var activeUserId: String? = null
    private var activeUsername: String = ""
    private var activeCursor: String? = null
    private var activeAnchorHint: String? = null
    private var availableUpdate by mutableStateOf<AvailableUpdate?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = LocalStore(applicationContext)
        repository = IgRepository(applicationContext, store)

        isLoggedIn = IgSessionManager.isLoggedIn()
        reloadHomeData()

        handleIncomingIntent(intent)
        maybeCheckForUpdate()

        setContent {
            ReelSeriesTheme {
                val diagnostics by repository.diagnostics.collectAsState()

                when (val screen = currentScreen) {
                    is AppScreen.Home -> {
                        HomeScreen(
                            isLoggedIn = isLoggedIn,
                            savedSeries = savedSeries,
                            recentReels = recentReels,
                            onOpenReelInput = { raw -> openFromText(raw) },
                            onResumeSeries = { saved ->
                                val resumeCode = findResumeShortcode(saved)
                                openReel(resumeCode, usernameHint = saved.username, forceRefresh = false)
                            },
                            onDeleteSeries = { id ->
                                store.removeSavedSeries(id)
                                reloadHomeData()
                            },
                            onOpenLogin = {
                                returnScreenAfterLogin = AppScreen.Home
                                currentScreen = AppScreen.Web(
                                    url = IgSessionManager.IG_LOGIN_URL,
                                    title = "Instagram Sign In"
                                )
                            }
                        )
                    }

                    is AppScreen.Series -> {
                        BackHandler {
                            reloadHomeData()
                            currentScreen = AppScreen.Home
                        }
                        val s = seriesState
                        if (s != null) {
                            SeriesScreen(
                                state = s,
                                diagnostics = diagnostics,
                                onBack = {
                                    reloadHomeData()
                                    currentScreen = AppScreen.Home
                                },
                                onSelectReel = { reel -> selectEpisode(reel) },
                                onModeChange = { mode ->
                                    seriesState = seriesState?.copy(activeMode = mode)
                                },
                                onToggleSave = { toggleSaveCurrentSeries() },
                                onRefresh = {
                                    openReel(
                                        shortcode = s.anchorShortcode,
                                        usernameHint = activeUsername.ifBlank { activeAnchorHint },
                                        forceRefresh = true
                                    )
                                },
                                onLoadMore = { loadOlderEpisodes() },
                                onOpenInInstagram = { url -> openInInstagramApp(url) },
                                onOpenLogin = {
                                    returnScreenAfterLogin = AppScreen.Series
                                    currentScreen = AppScreen.Web(
                                        url = IgSessionManager.IG_LOGIN_URL,
                                        title = "Instagram Sign In"
                                    )
                                },
                                onOpenFallbackProfile = { url ->
                                    returnScreenAfterLogin = AppScreen.Series
                                    currentScreen = AppScreen.Web(
                                        url = url,
                                        title = "@${activeUsername.ifBlank { "Instagram" }}"
                                    )
                                }
                            )
                        } else {
                            currentScreen = AppScreen.Home
                        }
                    }

                    is AppScreen.Web -> {
                        val finishWeb = {
                            val wasLoggedIn = isLoggedIn
                            isLoggedIn = IgSessionManager.isLoggedIn()
                            currentScreen = returnScreenAfterLogin
                            if (!wasLoggedIn && isLoggedIn && returnScreenAfterLogin == AppScreen.Series) {
                                seriesState?.let {
                                    openReel(it.anchorShortcode, activeAnchorHint, forceRefresh = false)
                                }
                            }
                        }
                        BackHandler { finishWeb() }
                        LoginWebScreen(
                            initialUrl = screen.url,
                            title = screen.title,
                            onBack = finishWeb,
                            onLoginStateChanged = { loggedIn ->
                                isLoggedIn = loggedIn
                            }
                        )
                    }
                }

                val update = availableUpdate
                if (update != null && currentScreen !is AppScreen.Web) {
                    AlertDialog(
                        onDismissRequest = {
                            store.dismissUpdateTag(update.tagName)
                            availableUpdate = null
                        },
                        containerColor = ReelColors.Surface,
                        titleContentColor = ReelColors.TextPrimary,
                        textContentColor = ReelColors.TextSecondary,
                        shape = RoundedCornerShape(18.dp),
                        title = {
                            Text(
                                text = "Update available (${update.tagName})",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        text = {
                            Text(
                                text = update.releaseNotes.ifBlank {
                                    "A newer version of ReelSeries is ready to download."
                                },
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    store.dismissUpdateTag(update.tagName)
                                    availableUpdate = null
                                }
                            ) {
                                Text("Later", color = ReelColors.TextSecondary)
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    availableUpdate = null
                                    runCatching {
                                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.downloadUrl)))
                                    }.onFailure {
                                        runCatching {
                                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.htmlUrl)))
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ReelColors.ActionBg,
                                    contentColor = ReelColors.ActionFg
                                )
                            ) {
                                Text("Download", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onDestroy() {
        repository.destroy()
        super.onDestroy()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)
            if (!sharedText.isNullOrBlank()) {
                openFromText(sharedText)
            }
        }
    }

    private fun openFromText(raw: String) {
        val parsed = UrlExtractor.extractFromText(raw) ?: return
        openReel(parsed.shortcode, usernameHint = parsed.usernameHint, forceRefresh = false)
    }

    private fun findResumeShortcode(saved: SavedSeries): String {
        val lastIdx = saved.orderedShortcodes.indexOf(saved.lastShortcode)
        if (lastIdx in 0 until saved.orderedShortcodes.lastIndex) {
            return saved.orderedShortcodes[lastIdx + 1]
        }
        return saved.orderedShortcodes.firstOrNull { it !in saved.watchedShortcodes }
            ?: saved.lastShortcode
    }

    private fun openReel(shortcode: String, usernameHint: String?, forceRefresh: Boolean) {
        activeAnchorHint = usernameHint
        store.markWatched(shortcode)
        val watched = store.getWatchedShortcodes()

        seriesState = SeriesUiState(
            anchorShortcode = shortcode,
            currentShortcode = shortcode,
            isLoading = true,
            statusText = "Opening Reel…",
            watchedShortcodes = watched
        )
        currentScreen = AppScreen.Series

        lifecycleScope.launch {
            val outcome = repository.loadReelContext(
                shortcode = shortcode,
                usernameHint = usernameHint,
                forceRefresh = forceRefresh,
                onStatus = { status ->
                    seriesState = seriesState?.copy(statusText = status)
                }
            )
            applyOutcome(shortcode, outcome)
        }
    }

    private fun applyOutcome(anchorShortcode: String, outcome: FetchOutcome) {
        when (outcome) {
            is FetchOutcome.Success -> {
                activeUserId = outcome.userId
                activeUsername = outcome.anchorReel.username
                activeCursor = outcome.nextCursor

                val detection = SeriesDetector.detect(anchorShortcode, outcome.creatorReels)
                store.recordRecentReel(outcome.anchorReel)
                reloadHomeData()

                val isSaved = store.isSeriesSaved(detection.seriesId)
                seriesState = SeriesUiState(
                    anchorShortcode = anchorShortcode,
                    currentShortcode = anchorShortcode,
                    isLoading = false,
                    statusText = "",
                    tierUsed = outcome.tierUsed,
                    detection = detection,
                    activeMode = detection.recommendedMode,
                    hasMore = outcome.hasMore,
                    watchedShortcodes = store.getWatchedShortcodes(),
                    isSaved = isSaved,
                    note = outcome.note
                )
            }

            is FetchOutcome.NeedsLogin -> {
                isLoggedIn = false
                seriesState = seriesState?.copy(
                    isLoading = false,
                    needsLogin = true,
                    errorText = outcome.message
                )
            }

            is FetchOutcome.Error -> {
                if (!outcome.fallbackUsername.isNullOrBlank()) {
                    activeUsername = outcome.fallbackUsername
                }
                seriesState = seriesState?.copy(
                    isLoading = false,
                    errorText = outcome.message,
                    fallbackUrl = outcome.fallbackUrl
                )
            }
        }
    }

    private fun loadOlderEpisodes() {
        val current = seriesState ?: return
        if (current.isLoadingMore) return
        seriesState = current.copy(isLoadingMore = true)

        lifecycleScope.launch {
            val outcome = repository.loadMoreReels(
                username = activeUsername,
                userId = activeUserId,
                cursor = activeCursor,
                anchorShortcode = current.anchorShortcode
            )
            when (outcome) {
                is FetchOutcome.Success -> {
                    activeCursor = outcome.nextCursor
                    val detection = SeriesDetector.detect(current.anchorShortcode, outcome.creatorReels)
                    seriesState = seriesState?.copy(
                        isLoadingMore = false,
                        detection = detection,
                        hasMore = outcome.hasMore,
                        note = "Loaded ${detection.allReelsOrdered.size} Reels"
                    )
                }

                is FetchOutcome.NeedsLogin -> {
                    seriesState = seriesState?.copy(
                        isLoadingMore = false,
                        needsLogin = true,
                        errorText = outcome.message
                    )
                }

                is FetchOutcome.Error -> {
                    seriesState = seriesState?.copy(
                        isLoadingMore = false,
                        note = outcome.message
                    )
                }
            }
        }
    }

    private fun selectEpisode(reel: ReelItem) {
        store.markWatched(reel.shortcode)
        store.recordRecentReel(reel)
        seriesState = seriesState?.copy(
            currentShortcode = reel.shortcode,
            watchedShortcodes = store.getWatchedShortcodes()
        )
    }

    private fun toggleSaveCurrentSeries() {
        val s = seriesState ?: return
        val detection = s.detection ?: return
        if (s.isSaved) {
            store.removeSavedSeries(detection.seriesId)
            seriesState = s.copy(isSaved = false)
        } else {
            val activeList = s.activeList
            val saved = SavedSeries(
                seriesId = detection.seriesId,
                username = activeUsername.ifBlank { activeList.firstOrNull()?.username.orEmpty() },
                title = detection.title,
                mode = s.activeMode,
                orderedShortcodes = activeList.map { it.shortcode },
                watchedShortcodes = s.watchedShortcodes.intersect(activeList.map { it.shortcode }.toSet()),
                lastShortcode = s.currentShortcode,
                coverThumbnailUrl = s.currentReel?.thumbnailUrl
                    ?: activeList.firstOrNull()?.thumbnailUrl.orEmpty()
            )
            store.upsertSavedSeries(saved)
            seriesState = s.copy(isSaved = true)
        }
        reloadHomeData()
    }

    private fun openInInstagramApp(url: String) {
        val igIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage("com.instagram.android")
        }
        val launched = runCatching {
            startActivity(igIntent)
            true
        }.getOrDefault(false)

        if (!launched) {
            runCatching {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
        }
    }

    private fun reloadHomeData() {
        savedSeries = store.getSavedSeries()
        recentReels = store.getRecentReels()
    }

    private fun maybeCheckForUpdate() {
        val meta = store.getUpdateCheckMeta()
        val now = System.currentTimeMillis()
        if (now - meta.lastCheckMs < UpdateChecker.CHECK_INTERVAL_MS) return
        store.recordUpdateCheck(now)
        lifecycleScope.launch {
            val update = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME) ?: return@launch
            if (update.tagName != meta.dismissedTag) {
                availableUpdate = update
            }
        }
    }
}
