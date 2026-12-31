package com.personal.reelseries.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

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
    onOpenFallbackProfile: (String) -> Unit,
    initialPreviewHeightDp: Float? = null,
    onPreviewHeightChanged: (Float) -> Unit = {}
) {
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val density = LocalDensity.current
            val haptic = LocalHapticFeedback.current
            val scope = rememberCoroutineScope()

            val handleHeightDp = 40.dp
            val availableHeightDp = (maxHeight - handleHeightDp).coerceAtLeast(240.dp)
            val maxDragPx = with(density) { (availableHeightDp * 0.76f).coerceAtLeast(220.dp).toPx() }
            val minDragPx = with(density) { 120.dp.toPx().coerceAtMost(maxDragPx) }
            val collapseSnapPx = with(density) { 88.dp.toPx().coerceAtMost(minDragPx * 0.75f) }
            val compactPx = with(density) { (availableHeightDp * 0.36f).coerceIn(200.dp, 290.dp).toPx().coerceAtMost(maxDragPx) }
            val expandedPx = with(density) { (availableHeightDp * 0.64f).coerceIn(360.dp, 560.dp).toPx().coerceIn(compactPx, maxDragPx) }
            val initialPx = with(density) {
                initialPreviewHeightDp?.dp?.toPx()?.coerceIn(minDragPx, maxDragPx) ?: compactPx
            }

            val previewHeightPx = remember { Animatable(initialPx) }
            var isDragging by remember { mutableStateOf(false) }
            var webViewRef by remember { mutableStateOf<WebView?>(null) }
            var crossedCollapseZone by remember { mutableStateOf(false) }
            val isCollapsed by remember { derivedStateOf { previewHeightPx.value <= 2f } }

            // Re-clamp smoothly if window size changes (e.g. split-screen / rotation)
            LaunchedEffect(maxDragPx) {
                if (previewHeightPx.value > maxDragPx) {
                    previewHeightPx.snapTo(maxDragPx)
                }
            }

            // Pause inline video cleanly when collapsed so no phantom audio plays behind the list
            LaunchedEffect(isCollapsed) {
                if (isCollapsed) {
                    webViewRef?.evaluateJavascript(
                        "document.querySelectorAll('video').forEach(function(v){try{v.pause();}catch(e){}});",
                        null
                    )
                }
            }

            val snapSpring = remember {
                spring<Float>(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            }

            fun animatePreviewTo(targetPx: Float, persist: Boolean = true) {
                val clamped = targetPx.coerceIn(0f, maxDragPx)
                scope.launch {
                    previewHeightPx.animateTo(clamped, animationSpec = snapSpring)
                }
                if (persist && clamped >= minDragPx) {
                    onPreviewHeightChanged(with(density) { clamped.toDp().value })
                }
            }

            val pillWidth by animateDpAsState(
                targetValue = if (isDragging) 48.dp else 36.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "grabberWidth"
            )
            val pillHeight by animateDpAsState(
                targetValue = if (isDragging) 4.5.dp else 4.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "grabberHeight"
            )
            val pillColor by animateColorAsState(
                targetValue = if (isDragging) ReelColors.ActionBg.copy(alpha = 0.85f) else Color(0xFF3F3F48),
                label = "grabberColor"
            )

            Column(modifier = Modifier.fillMaxSize()) {
                // Inline Reel WebView player — resized strictly in the layout phase (0 recompositions per drag frame)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clipToBounds()
                            .layout { measurable, constraints ->
                                val h = previewHeightPx.value.roundToInt().coerceIn(0, constraints.maxHeight)
                                val placeable = measurable.measure(
                                    constraints.copy(minHeight = h, maxHeight = h)
                                )
                                layout(placeable.width, h) {
                                    placeable.placeRelative(0, 0)
                                }
                            }
                            .background(Color.Black)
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
                                    webViewRef = this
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

                    // Tactile full-width drag handle bar with centered grabber pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(handleHeightDp)
                            .background(ReelColors.Surface)
                            .draggable(
                                orientation = Orientation.Vertical,
                                state = rememberDraggableState { delta ->
                                    val next = (previewHeightPx.value + delta).coerceIn(0f, maxDragPx)
                                    val inCollapseZone = next < collapseSnapPx
                                    if (inCollapseZone != crossedCollapseZone && next > 0f) {
                                        crossedCollapseZone = inCollapseZone
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    scope.launch {
                                        previewHeightPx.snapTo(next)
                                    }
                                },
                                onDragStarted = {
                                    isDragging = true
                                    crossedCollapseZone = previewHeightPx.value < collapseSnapPx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onDragStopped = { velocity ->
                                    isDragging = false
                                    val cur = previewHeightPx.value
                                    val target = when {
                                        velocity < -950f -> {
                                            if (cur > compactPx + 60f) compactPx else 0f
                                        }
                                        velocity > 950f -> {
                                            if (cur < compactPx - 40f) compactPx else expandedPx
                                        }
                                        cur < collapseSnapPx -> 0f
                                        cur < minDragPx -> compactPx
                                        else -> cur
                                    }
                                    if (target == 0f || target == compactPx || target == expandedPx) {
                                        animatePreviewTo(target, persist = target >= minDragPx)
                                    } else {
                                        onPreviewHeightChanged(with(density) { target.toDp().value })
                                    }
                                }
                            )
                            .padding(horizontal = 12.dp)
                    ) {
                        // Left: quick collapse / reveal toggle
                        Row(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    if (isCollapsed) {
                                        animatePreviewTo(compactPx)
                                    } else {
                                        animatePreviewTo(0f, persist = false)
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (isCollapsed) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                                contentDescription = if (isCollapsed) "Show video" else "Hide video",
                                tint = ReelColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (isCollapsed) "Show video" else "Hide",
                                color = ReelColors.TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        // Center: draggable grabber pill (tap toggles compact <-> expanded)
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val next = when {
                                        isCollapsed -> compactPx
                                        previewHeightPx.value < (compactPx + expandedPx) / 2f -> expandedPx
                                        else -> compactPx
                                    }
                                    animatePreviewTo(next)
                                }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(pillWidth)
                                    .height(pillHeight)
                                    .clip(RoundedCornerShape(50))
                                    .background(pillColor)
                            )
                        }

                        // Right: external handoff
                        Text(
                            text = "Open in IG",
                            color = ReelColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenInInstagram(playingUrl) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }

                    HorizontalDivider(
                        thickness = if (isDragging) 1.dp else 0.5.dp,
                        color = if (isDragging) ReelColors.Border else ReelColors.Hairline
                    )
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
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.hasMore) {
                            item(key = "load_older_grid", span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(0.5.dp, ReelColors.Hairline, RoundedCornerShape(10.dp))
                                ) {
                                    LoadOlderReelsRow(
                                        isLoadingMore = state.isLoadingMore,
                                        onLoadMore = onLoadMore
                                    )
                                }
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
                val thumbUrlCount = state.activeList.count { it.thumbnailUrl.isNotBlank() }
                Text(
                    "Tier: ${state.tierUsed.ifBlank { "none" }} · Mode: ${state.activeMode.name} · Count: ${state.activeList.size} · Thumbs: $thumbUrlCount/${state.activeList.size}",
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
            if (reel.thumbnailUrl.isNotBlank()) {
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
    val showCover = reel.thumbnailUrl.isNotBlank() && !failed
    val cleanCaption = reel.caption.replace(Regex("\\s+"), " ").trim()
    val dateShort = remember(reel.timestamp) {
        if (reel.timestamp <= 0L) ""
        else runCatching {
            SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(reel.timestamp * 1000L))
        }.getOrDefault("")
    }
    val badgeText = reel.episodeNumber?.let { "Ep $it" } ?: "$index"
    val tileShape = RoundedCornerShape(10.dp)

    Box(
        modifier = Modifier
            .aspectRatio(0.75f)
            .clip(tileShape)
            .background(
                if (showCover) {
                    Brush.verticalGradient(listOf(ReelColors.SurfaceElevated, ReelColors.Surface))
                } else {
                    Brush.verticalGradient(
                        if (isCurrent) listOf(Color(0xFF231D22), Color(0xFF151316))
                        else listOf(Color(0xFF1C1C22), Color(0xFF121216))
                    )
                }
            )
            .border(
                width = if (isCurrent) 1.5.dp else 0.5.dp,
                color = if (isCurrent) ReelColors.PlayingAccent else ReelColors.Hairline,
                shape = tileShape
            )
            .clickable { onClick() }
    ) {
        if (showCover) {
            AsyncImage(
                model = reel.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { failed = true }
            )

            // Bottom scrim for readable index label over cover photo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.76f))
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(ReelColors.PlayingAccent)
                    )
                }
                Text(
                    text = badgeText,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        } else {
            // Editorial fallback poster card — single clean badge, caption excerpt, date footer
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                if (isCurrent) ReelColors.PlayingAccent.copy(alpha = 0.2f)
                                else Color.White.copy(alpha = 0.06f)
                            )
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(ReelColors.PlayingAccent)
                            )
                        }
                        Text(
                            text = badgeText,
                            color = if (isCurrent) ReelColors.PlayingAccent else ReelColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }

                if (cleanCaption.isNotEmpty()) {
                    Text(
                        text = cleanCaption,
                        color = ReelColors.TextPrimary.copy(alpha = 0.86f),
                        fontSize = 11.sp,
                        lineHeight = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.05f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = ReelColors.TextTertiary.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Text(
                    text = dateShort.ifEmpty { if (cleanCaption.isEmpty()) "No preview" else "Reel" },
                    color = ReelColors.TextTertiary,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        if (isWatched) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (showCover) Color.Black.copy(alpha = 0.65f) else ReelColors.Success.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Watched",
                    tint = ReelColors.Success,
                    modifier = Modifier.size(10.dp)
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
