package com.personal.reelseries.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.personal.reelseries.data.DiagnosticLog
import com.personal.reelseries.data.ReelItem
import com.personal.reelseries.data.SeriesDetectionResult
import com.personal.reelseries.data.ViewMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SeriesUiState(
    val anchorShortcode: String,
    val currentShortcode: String,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val statusText: String = "Opening Reel…",
    val errorText: String? = null,
    val needsLogin: Boolean = false,
    val fallbackUrl: String? = null,
    val tierUsed: String = "",
    val detection: SeriesDetectionResult? = null,
    val activeMode: ViewMode = ViewMode.ALL_REELS,
    val hasMore: Boolean = false,
    val watchedShortcodes: Set<String> = emptySet(),
    val isSaved: Boolean = false,
    val note: String = ""
) {
    val activeList: List<ReelItem>
        get() {
            val d = detection ?: return emptyList()
            return if (activeMode == ViewMode.SERIES && d.seriesReels.size >= 2) {
                d.seriesReels
            } else {
                d.allReelsOrdered
            }
        }

    val currentIndex: Int
        get() = activeList.indexOfFirst { it.shortcode == currentShortcode }

    val currentReel: ReelItem?
        get() = activeList.firstOrNull { it.shortcode == currentShortcode }

    val prevReel: ReelItem?
        get() {
            val idx = currentIndex
            return if (idx > 0) activeList[idx - 1] else null
        }

    val nextReel: ReelItem?
        get() {
            val idx = currentIndex
            return if (idx in 0 until activeList.lastIndex) activeList[idx + 1] else null
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SeriesScreen(
    state: SeriesUiState,
    diagnostics: List<DiagnosticLog>,
    onBack: () -> Unit,
    onSelectReel: (ReelItem) -> Unit,
    onModeChange: (ViewMode) -> Unit,
    onToggleSave: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenInInstagram: (String) -> Unit,
    onOpenLogin: () -> Unit,
    onOpenFallbackProfile: (String) -> Unit
) {
    // Player height state: 0 = collapsed (browse list/grid), 1 = compact (270dp), 2 = expanded (460dp)
    var playerSizeMode by remember { mutableIntStateOf(1) }
    var isGridView by remember { mutableStateOf(false) }
    var showDebugSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val playingUrl = "https://www.instagram.com/reel/${state.currentShortcode}/"
    val creatorLabel = state.currentReel?.username?.takeIf { it.isNotBlank() }
        ?: state.detection?.allReelsOrdered?.firstOrNull()?.username?.takeIf { it.isNotBlank() }
        ?: "creator"

    // Auto-scroll list to keep the active episode visible
    LaunchedEffect(state.currentIndex, state.activeMode, isGridView) {
        if (!isGridView && state.currentIndex >= 0) {
            listState.animateScrollToItem((state.currentIndex - 1).coerceAtLeast(0))
        }
    }

    Scaffold(
        containerColor = ReelColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ReelColors.Surface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = ReelColors.TextPrimary
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "@$creatorLabel",
                            color = ReelColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = when {
                            state.isLoading -> state.statusText
                            state.detection?.isSeriesDetected == true && state.activeMode == ViewMode.SERIES ->
                                state.detection.title
                            state.activeList.isNotEmpty() ->
                                "Chronological · Older ‹ › Newer"
                            else -> "Instagram Reel"
                        }
                        Text(
                            text = sub,
                            color = ReelColors.TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { onOpenInInstagram(playingUrl) }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open in Instagram",
                            tint = ReelColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleSave,
                        enabled = state.detection != null
                    ) {
                        Icon(
                            if (state.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Save series",
                            tint = if (state.isSaved) ReelColors.Primary else ReelColors.TextPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(onClick = { showDebugSheet = true }) {
                        Icon(
                            Icons.Rounded.BugReport,
                            contentDescription = "Debug info",
                            tint = ReelColors.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )
        },
        bottomBar = {
            PrevNextBottomBar(
                currentIndex = state.currentIndex,
                totalCount = state.activeList.size,
                currentReel = state.currentReel,
                canPrev = state.prevReel != null,
                canNext = state.nextReel != null,
                isSeriesMode = state.activeMode == ViewMode.SERIES &&
                    (state.detection?.isSeriesDetected == true),
                onPrev = { state.prevReel?.let(onSelectReel) },
                onNext = { state.nextReel?.let(onSelectReel) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Inline Reel WebView player (collapsible so users can browse episodes comfortably)
            val playerHeight = when (playerSizeMode) {
                0 -> 0.dp
                1 -> 265.dp
                else -> 445.dp
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
                    .background(Color.Black)
            ) {
                if (playerHeight > 0.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(playerHeight)
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.mediaPlaybackRequiresUserGesture = false
                                    settings.useWideViewPort = true
                                    settings.loadWithOverviewMode = true
                                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    settings.userAgentString = com.personal.reelseries.instagram.IgSessionManager
                                        .buildUserAgent(settings.userAgentString.orEmpty(), desktop = false)
                                    CookieManager.getInstance().setAcceptCookie(true)
                                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                    webChromeClient = android.webkit.WebChromeClient()
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: android.webkit.WebResourceRequest?
                                        ): Boolean {
                                            return com.personal.reelseries.instagram.IgSessionManager
                                                .isExternalAppScheme(request?.url?.toString())
                                        }
                                    }
                                    tag = playingUrl
                                    loadUrl(playingUrl)
                                }
                            },
                            update = { wv ->
                                if (wv.tag != playingUrl) {
                                    wv.tag = playingUrl
                                    wv.loadUrl(playingUrl)
                                }
                            }
                        )
                    }
                }
                // Slim player resize / Open in IG control strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ReelColors.Surface)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                playerSizeMode = (playerSizeMode + 1) % 3
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (playerSizeMode == 0) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = ReelColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (playerSizeMode) {
                                0 -> "Show player"
                                1 -> "Expand player"
                                else -> "Hide player"
                            },
                            color = ReelColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = onRefresh,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = ReelColors.TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Refresh", color = ReelColors.TextSecondary, fontSize = 12.sp)
                        }
                        TextButton(
                            onClick = { onOpenInInstagram(playingUrl) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(
                                "Open in IG",
                                color = ReelColors.Primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Mode switcher & List/Grid toggle
            val detection = state.detection
            if (detection != null && !state.isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ReelColors.Background)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (detection.isSeriesDetected) {
                            ModePill(
                                label = "Series (${detection.seriesReels.size})",
                                selected = state.activeMode == ViewMode.SERIES,
                                onClick = { onModeChange(ViewMode.SERIES) }
                            )
                        }
                        ModePill(
                            label = "All Reels (${detection.allReelsOrdered.size})",
                            selected = state.activeMode == ViewMode.ALL_REELS || !detection.isSeriesDetected,
                            onClick = { onModeChange(ViewMode.ALL_REELS) }
                        )
                    }
                    IconButton(
                        onClick = { isGridView = !isGridView },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                            contentDescription = "Toggle grid view",
                            tint = ReelColors.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Content body: Loading / Login prompt / Error / List or Grid
            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            CircularProgressIndicator(color = ReelColors.Primary)
                            Text(
                                text = state.statusText,
                                color = ReelColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Finding Reels before & after this one…",
                                color = ReelColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                state.needsLogin -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "Sign in to Instagram once",
                            color = ReelColors.TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            state.errorText ?: "ReelSeries needs your on-device Instagram login to find adjacent Reels.",
                            color = ReelColors.TextSecondary,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onOpenLogin,
                            colors = ButtonDefaults.buttonColors(containerColor = ReelColors.Primary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Sign in to Instagram", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                state.errorText != null && state.activeList.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            state.errorText,
                            color = ReelColors.TextPrimary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(12.dp)) {
                                Text("Retry", color = ReelColors.TextPrimary)
                            }
                            if (!state.fallbackUrl.isNullOrBlank()) {
                                Button(
                                    onClick = { onOpenFallbackProfile(state.fallbackUrl) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ReelColors.Primary),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Open Profile")
                                }
                            }
                        }
                    }
                }

                isGridView -> {
                    val items = state.activeList
                    Column(modifier = Modifier.weight(1f)) {
                        if (state.note.isNotBlank()) {
                            InfoNoteBanner(state.note)
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(items, key = { _, r -> r.shortcode }) { idx, reel ->
                                ReelGridTile(
                                    index = idx + 1,
                                    reel = reel,
                                    isCurrent = reel.shortcode == state.currentShortcode,
                                    isWatched = reel.shortcode in state.watchedShortcodes,
                                    onClick = { onSelectReel(reel) }
                                )
                            }
                        }
                    }
                }

                else -> {
                    val items = state.activeList
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (detection != null && !detection.isSeriesDetected) {
                            item {
                                InfoNoteBanner(
                                    "No caption series spotted — showing All Reels in posting order so Prev / Next still works."
                                )
                            }
                        } else if (state.note.isNotBlank()) {
                            item { InfoNoteBanner(state.note) }
                        }

                        itemsIndexed(items, key = { _, r -> r.shortcode }) { idx, reel ->
                            EpisodeRow(
                                position = idx + 1,
                                reel = reel,
                                isCurrent = reel.shortcode == state.currentShortcode,
                                isWatched = reel.shortcode in state.watchedShortcodes,
                                onClick = { onSelectReel(reel) },
                                onOpenInIg = { onOpenInInstagram(reel.url) }
                            )
                        }

                        if (state.hasMore) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    OutlinedButton(
                                        onClick = onLoadMore,
                                        enabled = !state.isLoadingMore,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        if (state.isLoadingMore) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = ReelColors.Primary
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text("Load older Reels", color = ReelColors.TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDebugSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDebugSheet = false },
            containerColor = ReelColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Diagnostic Info (no cookies or tokens shown)",
                    color = ReelColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Text(
                    "Tier: ${state.tierUsed.ifBlank { "none" }} · Mode: ${state.activeMode.name} · Reels: ${state.activeList.size}",
                    color = ReelColors.TextSecondary,
                    fontSize = 12.sp
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ReelColors.Background)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (diagnostics.isEmpty()) {
                        item {
                            Text(
                                "No diagnostic logs yet.",
                                color = ReelColors.TextSecondary,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    } else {
                        itemsIndexed(diagnostics.reversed()) { _, log ->
                            Text(
                                text = "[${log.timeLabel}] ${log.tier}: ${log.message}",
                                color = if (log.isError) ReelColors.Danger else ReelColors.TextSecondary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) ReelColors.Primary else ReelColors.SurfaceElevated,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else ReelColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun InfoNoteBanner(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(ReelColors.SurfaceElevated)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(text = text, color = ReelColors.TextSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun EpisodeRow(
    position: Int,
    reel: ReelItem,
    isCurrent: Boolean,
    isWatched: Boolean,
    onClick: () -> Unit,
    onOpenInIg: () -> Unit
) {
    val bg = if (isCurrent) ReelColors.Primary.copy(alpha = 0.16f) else ReelColors.Surface
    val borderColor = if (isCurrent) ReelColors.Primary else ReelColors.Border

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 50.dp, height = 68.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(ReelColors.SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            if (reel.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = reel.thumbnailUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = ReelColors.TextSecondary
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = reel.episodeNumber?.let { "#$it" } ?: "$position",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCurrent) {
                    Text(
                        "PLAYING · ",
                        color = ReelColors.Primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = formatDate(reel.timestamp),
                    color = ReelColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = reel.displayCaption(),
                color = ReelColors.TextPrimary,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        if (isWatched) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = "Watched",
                tint = ReelColors.Success,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onOpenInIg, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open in IG",
                tint = ReelColors.TextSecondary,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun ReelGridTile(
    index: Int,
    reel: ReelItem,
    isCurrent: Boolean,
    isWatched: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(0.72f)
            .clip(RoundedCornerShape(10.dp))
            .background(ReelColors.SurfaceElevated)
            .border(
                width = if (isCurrent) 2.dp else 1.dp,
                color = if (isCurrent) ReelColors.Primary else ReelColors.Border,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
    ) {
        if (reel.thumbnailUrl.isNotBlank()) {
            AsyncImage(
                model = reel.thumbnailUrl,
                contentDescription = reel.displayCaption(),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    reel.displayCaption().take(24),
                    color = ReelColors.TextSecondary,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(6.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(5.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isCurrent) ReelColors.Primary else Color.Black.copy(alpha = 0.72f))
                .padding(horizontal = 5.dp, vertical = 2.dp)
        ) {
            Text(
                text = reel.episodeNumber?.let { "Ep $it" } ?: "$index",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (isWatched) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = "Watched",
                tint = ReelColors.Success,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(16.dp)
            )
        }
    }
}

@Composable
private fun PrevNextBottomBar(
    currentIndex: Int,
    totalCount: Int,
    currentReel: ReelItem?,
    canPrev: Boolean,
    canNext: Boolean,
    isSeriesMode: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ReelColors.Surface)
            .border(1.dp, ReelColors.Border)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        OutlinedButton(
            onClick = onPrev,
            enabled = canPrev,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (canPrev) ReelColors.TextPrimary else ReelColors.TextSecondary.copy(alpha = 0.35f)
            )
            Text(
                "Prev",
                color = if (canPrev) ReelColors.TextPrimary else ReelColors.TextSecondary.copy(alpha = 0.35f),
                fontWeight = FontWeight.SemiBold
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val posText = if (currentIndex >= 0 && totalCount > 0) {
                val epLabel = currentReel?.episodeNumber?.let { if (isSeriesMode) "Ep $it · " else "" } ?: ""
                "$epLabel${currentIndex + 1} / $totalCount"
            } else {
                "—"
            }
            Text(
                text = posText,
                color = ReelColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isSeriesMode) "Series" else "Older ‹ › Newer",
                color = ReelColors.TextSecondary,
                fontSize = 10.sp
            )
        }

        Button(
            onClick = onNext,
            enabled = canNext,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ReelColors.Primary,
                disabledContainerColor = ReelColors.SurfaceElevated
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                "Next",
                fontWeight = FontWeight.SemiBold
            )
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun formatDate(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return "Reel"
    return runCatching {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(epochSeconds * 1000L))
    }.getOrDefault("Reel")
}
