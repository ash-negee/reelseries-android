package com.personal.reelseries.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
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
import com.personal.reelseries.instagram.IgSessionManager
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
    var playerSizeMode by remember { mutableIntStateOf(1) } // 0 = hidden, 1 = compact, 2 = full
    var isGridView by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showDebugSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val playingUrl = "https://www.instagram.com/reel/${state.currentShortcode}/"
    val creatorLabel = state.currentReel?.username?.takeIf { it.isNotBlank() }
        ?: state.detection?.allReelsOrdered?.firstOrNull()?.username?.takeIf { it.isNotBlank() }
        ?: "creator"

    LaunchedEffect(state.currentIndex, state.activeMode, isGridView) {
        if (!isGridView && state.currentIndex >= 0) {
            val topOffset = if (state.hasMore) 1 else 0
            listState.animateScrollToItem((state.currentIndex + topOffset - 1).coerceAtLeast(0))
        }
    }

    Scaffold(
        containerColor = ReelColors.Background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ReelColors.Surface)
                    .statusBarsPadding()
            ) {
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
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val sub = when {
                                state.isLoading -> state.statusText
                                state.detection?.isSeriesDetected == true && state.activeMode == ViewMode.SERIES ->
                                    state.detection.title
                                state.activeList.isNotEmpty() ->
                                    "All reels · older to newer"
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
                        IconButton(
                            onClick = { onOpenInInstagram(playingUrl) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open in Instagram",
                                tint = ReelColors.TextPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onToggleSave,
                            enabled = state.detection != null,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                if (state.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Save series",
                                tint = if (state.isSaved) ReelColors.ActionBg else ReelColors.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = "More options",
                                    tint = ReelColors.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                                modifier = Modifier.background(ReelColors.SurfaceElevated)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Refresh list", color = ReelColors.TextPrimary, fontSize = 14.sp) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onRefresh()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Open profile in browser", color = ReelColors.TextPrimary, fontSize = 14.sp) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenFallbackProfile("https://www.instagram.com/$creatorLabel/reels/")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Diagnostics", color = ReelColors.TextSecondary, fontSize = 14.sp) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showDebugSheet = true
                                    }
                                )
                            }
                        }
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = ReelColors.Hairline)
            }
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
            // Inline Reel WebView player (collapsible)
            val playerHeight = when (playerSizeMode) {
                0 -> 0.dp
                1 -> 260.dp
                else -> 440.dp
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
                                    settings.userAgentString = IgSessionManager
                                        .buildUserAgent(settings.userAgentString.orEmpty(), desktop = false)
                                    CookieManager.getInstance().setAcceptCookie(true)
                                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                    webChromeClient = WebChromeClient()
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            return IgSessionManager.isExternalAppScheme(request?.url?.toString())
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
                // Slim utility bar beneath player
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .background(ReelColors.Surface)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { playerSizeMode = (playerSizeMode + 1) % 3 }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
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
                                0 -> "Show video"
                                1 -> "Expand"
                                else -> "Hide video"
                            },
                            color = ReelColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = "Open in Instagram",
                        color = ReelColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onOpenInInstagram(playingUrl) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = ReelColors.Hairline)
            }

            // Recessed segmented mode switcher + List/Grid toggle
            val detection = state.detection
            if (detection != null && !state.isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ReelColors.Background)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (detection.isSeriesDetected) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(ReelColors.SurfaceElevated)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            SegmentButton(
                                label = "Series · ${detection.seriesReels.size}",
                                selected = state.activeMode == ViewMode.SERIES,
                                onClick = { onModeChange(ViewMode.SERIES) }
                            )
                            SegmentButton(
                                label = "All · ${detection.allReelsOrdered.size}",
                                selected = state.activeMode == ViewMode.ALL_REELS,
                                onClick = { onModeChange(ViewMode.ALL_REELS) }
                            )
                        }
                    } else {
                        Text(
                            text = "All reels · ${detection.allReelsOrdered.size}",
                            color = ReelColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }

                    IconButton(
                        onClick = { isGridView = !isGridView },
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ReelColors.SurfaceElevated)
                    ) {
                        Icon(
                            if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                            contentDescription = "Toggle list or grid",
                            tint = ReelColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (state.note.isNotBlank()) {
                    Text(
                        text = state.note,
                        color = ReelColors.TextTertiary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ReelColors.Background)
                            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                    )
                }
            }

            // Body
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
                            CircularProgressIndicator(
                                color = ReelColors.ActionBg,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = state.statusText,
                                color = ReelColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                state.needsLogin -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "Sign in to Instagram",
                            color = ReelColors.TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            state.errorText ?: "Sign in once on your phone so ReelSeries can load creator Reels.",
                            color = ReelColors.TextSecondary,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onOpenLogin,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ReelColors.ActionBg,
                                contentColor = ReelColors.ActionFg
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Sign in", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                state.errorText != null && state.activeList.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(28.dp),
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
                            OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(10.dp)) {
                                Text("Retry", color = ReelColors.TextPrimary)
                            }
                            if (!state.fallbackUrl.isNullOrBlank()) {
                                Button(
                                    onClick = { onOpenFallbackProfile(state.fallbackUrl) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ReelColors.ActionBg,
                                        contentColor = ReelColors.ActionFg
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Open profile")
                                }
                            }
                        }
                    }
                }

                isGridView -> {
                    val items = state.activeList
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (state.hasMore) {
                            item(key = "load_older_grid", span = { GridItemSpan(maxLineSpan) }) {
                                LoadOlderReelsRow(
                                    isLoadingMore = state.isLoadingMore,
                                    onLoadMore = onLoadMore
                                )
                            }
                        }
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

                else -> {
                    val items = state.activeList
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(ReelColors.Surface),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        if (state.hasMore) {
                            item(key = "load_older_list") {
                                LoadOlderReelsRow(
                                    isLoadingMore = state.isLoadingMore,
                                    onLoadMore = onLoadMore
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = ReelColors.Hairline)
                            }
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
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 74.dp),
                                thickness = 0.5.dp,
                                color = ReelColors.Hairline
                            )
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
                    "Diagnostics",
                    color = ReelColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
                Text(
                    "Tier: ${state.tierUsed.ifBlank { "none" }} · Mode: ${state.activeMode.name} · Count: ${state.activeList.size}",
                    color = ReelColors.TextSecondary,
                    fontSize = 12.sp
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ReelColors.Background)
                        .border(0.5.dp, ReelColors.Hairline, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (diagnostics.isEmpty()) {
                        item {
                            Text(
                                "No logs recorded yet.",
                                color = ReelColors.TextTertiary,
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
private fun LoadOlderReelsRow(
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(ReelColors.Surface)
            .clickable(enabled = !isLoadingMore) { onLoadMore() }
            .padding(vertical = 11.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isLoadingMore) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 1.8.dp,
                    color = ReelColors.TextPrimary
                )
                Text(
                    text = "Loading older Reels…",
                    color = ReelColors.TextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = ReelColors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Load older Reels",
                    color = ReelColors.TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun SegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) ReelColors.ActionBg else Color.Transparent,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (selected) ReelColors.ActionFg else ReelColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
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
    val bg = if (isCurrent) ReelColors.SurfaceElevated else ReelColors.Surface
    val cleanCaption = reel.caption.replace(Regex("\\s+"), " ").trim()
    val hasCaption = cleanCaption.isNotEmpty()
    val primaryText = if (hasCaption) cleanCaption else "Reel $position"
    val dateLabel = formatDate(reel.timestamp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg)
            .clickable { onClick() }
            .height(78.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Subtle 3dp active indicator bar on the left edge
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(if (isCurrent) ReelColors.PlayingAccent else Color.Transparent)
        )
        Spacer(modifier = Modifier.width(11.dp))

        Box {
            ThumbnailBox(
                url = reel.thumbnailUrl,
                fallbackLabel = reel.episodeNumber?.toString() ?: position.toString(),
                width = 46,
                height = 60
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = reel.episodeNumber?.let { "$it" } ?: "$position",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCurrent) {
                    Text(
                        text = "Now playing",
                        color = ReelColors.PlayingAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (dateLabel.isNotEmpty()) {
                        Text(
                            text = " · $dateLabel",
                            color = ReelColors.TextTertiary,
                            fontSize = 11.sp
                        )
                    }
                } else {
                    Text(
                        text = if (dateLabel.isNotEmpty()) dateLabel else "#$position",
                        color = ReelColors.TextTertiary,
                        fontSize = 11.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = primaryText,
                color = if (isCurrent) ReelColors.TextPrimary else ReelColors.TextPrimary.copy(alpha = 0.9f),
                fontSize = 13.sp,
                fontWeight = if (isCurrent) FontWeight.Medium else FontWeight.Normal,
                maxLines = 2,
                lineHeight = 17.sp,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isWatched && !isCurrent) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(ReelColors.Success.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Watched",
                    tint = ReelColors.Success,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        IconButton(onClick = onOpenInIg, modifier = Modifier.size(38.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open in Instagram",
                tint = ReelColors.TextTertiary,
                modifier = Modifier.size(16.dp)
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
    var failed by remember(reel.thumbnailUrl) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .aspectRatio(0.75f)
            .background(ReelColors.SurfaceElevated)
            .then(
                if (isCurrent) Modifier.border(2.dp, ReelColors.ActionBg)
                else Modifier
            )
            .clickable { onClick() }
    ) {
        if (reel.thumbnailUrl.isNotBlank() && !failed) {
            AsyncImage(
                model = reel.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { failed = true }
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = reel.episodeNumber?.let { "$it" } ?: "$index",
                    color = ReelColors.TextTertiary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        // Bottom scrim for readable index label
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                    )
                )
        )

        Text(
            text = reel.episodeNumber?.let { "Ep $it" } ?: "$index",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 6.dp, vertical = 5.dp)
        )

        if (isWatched) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Watched",
                    tint = ReelColors.Success,
                    modifier = Modifier.size(11.dp)
                )
            }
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ReelColors.Surface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = ReelColors.Hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .background(ReelColors.Surface)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .height(42.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (canPrev) ReelColors.SurfaceElevated else Color.Transparent)
                    .border(
                        width = 0.5.dp,
                        color = if (canPrev) ReelColors.Hairline else Color.Transparent,
                        shape = RoundedCornerShape(11.dp)
                    )
                    .clickable(enabled = canPrev) { onPrev() }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = if (canPrev) ReelColors.TextPrimary else ReelColors.TextTertiary.copy(alpha = 0.4f),
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "Prev",
                    color = if (canPrev) ReelColors.TextPrimary else ReelColors.TextTertiary.copy(alpha = 0.4f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val posText = if (currentIndex >= 0 && totalCount > 0) {
                    val epPrefix = currentReel?.episodeNumber?.let { if (isSeriesMode) "Ep $it · " else "" } ?: ""
                    "$epPrefix${currentIndex + 1} / $totalCount"
                } else {
                    "—"
                }
                Text(
                    text = posText,
                    color = ReelColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Text(
                    text = if (isSeriesMode) "Series" else "Posting order",
                    color = ReelColors.TextTertiary,
                    fontSize = 11.sp
                )
            }

            Row(
                modifier = Modifier
                    .height(42.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (canNext) ReelColors.ActionBg else ReelColors.SurfaceElevated.copy(alpha = 0.5f))
                    .clickable(enabled = canNext) { onNext() }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Next",
                    color = if (canNext) ReelColors.ActionFg else ReelColors.TextTertiary.copy(alpha = 0.4f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = if (canNext) ReelColors.ActionFg else ReelColors.TextTertiary.copy(alpha = 0.4f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

private fun formatDate(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return ""
    return runCatching {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(epochSeconds * 1000L))
    }.getOrDefault("")
}
