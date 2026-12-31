package com.personal.reelseries.ui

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.personal.reelseries.data.RecentReelEntry
import com.personal.reelseries.data.SavedSeries
import com.personal.reelseries.domain.UrlExtractor
import com.personal.reelseries.update.AvailableUpdate

sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data object Checking : UpdateUiState()
    data class Available(val update: AvailableUpdate) : UpdateUiState()
    data object UpToDate : UpdateUiState()
    data object Error : UpdateUiState()
}

@Composable
fun HomeScreen(
    isLoggedIn: Boolean,
    savedSeries: List<SavedSeries>,
    recentReels: List<RecentReelEntry>,
    updateState: UpdateUiState = UpdateUiState.Idle,
    onOpenReelInput: (String) -> Unit,
    onResumeSeries: (SavedSeries) -> Unit,
    onDeleteSeries: (String) -> Unit,
    onRemoveRecentReel: (String) -> Unit = {},
    onClearRecentReels: () -> Unit = {},
    onOpenLogin: () -> Unit,
    onCheckForUpdates: () -> Unit = {},
    onDownloadUpdate: (AvailableUpdate) -> Unit = {},
    onDismissUpdate: (AvailableUpdate) -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    var inputText by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }
    var showReleaseNotes by remember { mutableStateOf(false) }
    var showClearRecentConfirm by remember { mutableStateOf(false) }

    fun submitInput() {
        val parsed = UrlExtractor.extractFromText(inputText)
        if (parsed == null) {
            inputError = "Enter a valid instagram.com/reel/ link"
        } else {
            inputError = null
            onOpenReelInput(inputText)
        }
    }

    Scaffold(
        containerColor = ReelColors.Background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Top Header — guaranteed single-line status pill, zero overlap
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ReelSeries",
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Prev & next for any Reel",
                            style = MaterialTheme.typography.bodySmall,
                            color = ReelColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ReelColors.SurfaceElevated,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(0.5.dp, ReelColors.Hairline, RoundedCornerShape(50))
                            .clickable { onOpenLogin() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isLoggedIn) ReelColors.Success else ReelColors.Warning)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isLoggedIn) "Connected" else "Sign in",
                                color = ReelColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Streamlined URL Composer (no chunky card-inside-card)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ReelColors.SurfaceElevated)
                            .border(
                                width = 1.dp,
                                color = if (inputError != null) ReelColors.Danger.copy(alpha = 0.7f) else ReelColors.Hairline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(start = 14.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = ReelColors.TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = "Paste Instagram Reel link",
                                    color = ReelColors.TextTertiary,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = inputText,
                                onValueChange = {
                                    inputText = it
                                    inputError = null
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = ReelColors.TextPrimary,
                                    fontSize = 14.sp
                                ),
                                cursorBrush = SolidColor(ReelColors.ActionBg),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(onGo = { submitInput() }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (inputText.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    inputText = ""
                                    inputError = null
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    tint = ReelColors.TextSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(ReelColors.Surface)
                                    .clickable {
                                        val pasted = clipboard.getText()?.text?.trim().orEmpty()
                                        if (pasted.isNotEmpty()) {
                                            inputText = pasted
                                            inputError = null
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = null,
                                    tint = ReelColors.TextPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Paste",
                                    color = ReelColors.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (inputError != null) {
                        Text(
                            text = inputError.orEmpty(),
                            color = ReelColors.Danger,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }

                    Button(
                        onClick = { submitInput() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ReelColors.ActionBg,
                            contentColor = ReelColors.ActionFg
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Text(
                            text = "Open Reel",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.1).sp
                        )
                    }
                }
            }

            // Quiet sign-in nudge when disconnected
            if (!isLoggedIn) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ReelColors.Surface)
                            .border(0.5.dp, ReelColors.Hairline, RoundedCornerShape(14.dp))
                            .clickable { onOpenLogin() }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ReelColors.Warning)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sign in to Instagram once",
                                color = ReelColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Instagram hides a creator’s Reels list when logged out. Sign in once (a spare account works too) — stays only on your phone.",
                                color = ReelColors.TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = ReelColors.TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Quiet, non-blocking update banner (only consumes space when an update exists)
            if (updateState is UpdateUiState.Available) {
                item(key = "update_banner") {
                    UpdateBanner(
                        update = updateState.update,
                        onShowNotes = { showReleaseNotes = true },
                        onDownload = { onDownloadUpdate(updateState.update) },
                        onDismiss = { onDismissUpdate(updateState.update) }
                    )
                }
            }

            // Saved Series (grouped list)
            if (savedSeries.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = "Saved series", count = savedSeries.size)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ReelColors.Surface)
                                .border(0.5.dp, ReelColors.Hairline, RoundedCornerShape(16.dp))
                        ) {
                            savedSeries.forEachIndexed { index, series ->
                                SavedSeriesRow(
                                    series = series,
                                    onResume = { onResumeSeries(series) },
                                    onDelete = { onDeleteSeries(series.seriesId) }
                                )
                                if (index < savedSeries.lastIndex) {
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

            // Recent Reels (clean grouped list with hairlines — no repetitive glowing cards)
            if (recentReels.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Recent",
                            count = recentReels.size,
                            actionLabel = "Clear all",
                            onAction = { showClearRecentConfirm = true }
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ReelColors.Surface)
                                .border(0.5.dp, ReelColors.Hairline, RoundedCornerShape(16.dp))
                        ) {
                            recentReels.forEachIndexed { index, entry ->
                                RecentReelRow(
                                    entry = entry,
                                    onClick = { onOpenReelInput("https://www.instagram.com/reel/${entry.shortcode}/") },
                                    onRemove = { onRemoveRecentReel(entry.shortcode) }
                                )
                                if (index < recentReels.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 68.dp),
                                        thickness = 0.5.dp,
                                        color = ReelColors.Hairline
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (savedSeries.isEmpty()) {
                // Clean empty tip
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ReelColors.Surface)
                            .border(0.5.dp, ReelColors.Hairline, RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = ReelColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Quick tip",
                                style = MaterialTheme.typography.titleSmall,
                                color = ReelColors.TextPrimary
                            )
                        }
                        Text(
                            text = "Inside Instagram, tap Share → ReelSeries on any Reel to jump straight to the previous or next video from that creator.",
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Quiet footer: tactile Check for updates pill + independence disclaimer
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UpdateFooterPill(
                        updateState = updateState,
                        currentVersion = com.personal.reelseries.BuildConfig.VERSION_NAME,
                        onCheck = onCheckForUpdates,
                        onOpenUpdate = { showReleaseNotes = true }
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "On-device only · Zero tracking",
                            color = ReelColors.TextTertiary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "Independent tool — not affiliated with Instagram or Meta.",
                            color = ReelColors.TextTertiary.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }

    // Release notes dialog opens ONLY when the user explicitly taps the banner/pill
    val availableUpdate = (updateState as? UpdateUiState.Available)?.update
    if (showReleaseNotes && availableUpdate != null) {
        AlertDialog(
            onDismissRequest = { showReleaseNotes = false },
            containerColor = ReelColors.Surface,
            titleContentColor = ReelColors.TextPrimary,
            textContentColor = ReelColors.TextSecondary,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = "ReelSeries ${availableUpdate.tagName}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = availableUpdate.releaseNotes.ifBlank {
                        "A newer version of ReelSeries is ready to download."
                    },
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            dismissButton = {
                TextButton(onClick = { showReleaseNotes = false }) {
                    Text("Close", color = ReelColors.TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReleaseNotes = false
                        onDownloadUpdate(availableUpdate)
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

    if (showClearRecentConfirm) {
        AlertDialog(
            onDismissRequest = { showClearRecentConfirm = false },
            containerColor = ReelColors.Surface,
            titleContentColor = ReelColors.TextPrimary,
            textContentColor = ReelColors.TextSecondary,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = "Clear recent Reels?",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = "This removes all ${recentReels.size} items from your Recent list. Your saved series stay untouched.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            dismissButton = {
                TextButton(onClick = { showClearRecentConfirm = false }) {
                    Text("Cancel", color = ReelColors.TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearRecentConfirm = false
                        onClearRecentReels()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ReelColors.Danger,
                        contentColor = ReelColors.TextPrimary
                    )
                ) {
                    Text("Clear all", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun UpdateBanner(
    update: AvailableUpdate,
    onShowNotes: () -> Unit,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    val firstLine = update.releaseNotes
        .lineSequence()
        .map { it.removePrefix("• ").trim() }
        .firstOrNull { it.isNotBlank() }
        ?: "Tap to see what's new."

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ReelColors.Surface)
            .border(0.5.dp, ReelColors.Hairline, RoundedCornerShape(14.dp))
            .clickable { onShowNotes() }
            .padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(ReelColors.Success)
        )
        Spacer(modifier = Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Update available · ${update.tagName}",
                color = ReelColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = firstLine,
                color = ReelColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = ReelColors.ActionBg,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { onDownload() }
        ) {
            Text(
                text = "Download",
                color = ReelColors.ActionFg,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                maxLines = 1,
                softWrap = false
            )
        }
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(30.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dismiss update",
                tint = ReelColors.TextTertiary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun UpdateFooterPill(
    updateState: UpdateUiState,
    currentVersion: String,
    onCheck: () -> Unit,
    onOpenUpdate: () -> Unit
) {
    val isChecking = updateState is UpdateUiState.Checking
    val label = when (updateState) {
        is UpdateUiState.Idle -> "v$currentVersion · Check for updates"
        is UpdateUiState.Checking -> "Checking for updates…"
        is UpdateUiState.UpToDate -> "Up to date · v$currentVersion"
        is UpdateUiState.Error -> "Couldn't check · Tap to retry"
        is UpdateUiState.Available -> "v$currentVersion · ${updateState.update.tagName} available"
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = ReelColors.Surface,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(0.5.dp, ReelColors.Hairline, RoundedCornerShape(50))
            .clickable(enabled = !isChecking) {
                if (updateState is UpdateUiState.Available) onOpenUpdate() else onCheck()
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when (updateState) {
                is UpdateUiState.Checking -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 1.5.dp,
                        color = ReelColors.TextSecondary
                    )
                }
                is UpdateUiState.UpToDate -> {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        tint = ReelColors.Success,
                        modifier = Modifier.size(13.dp)
                    )
                }
                is UpdateUiState.Available -> {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(ReelColors.Success)
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = ReelColors.TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Text(
                text = label,
                color = if (updateState is UpdateUiState.Available) ReelColors.TextPrimary else ReelColors.TextSecondary,
                fontSize = 11.5.sp,
                fontWeight = if (updateState is UpdateUiState.Available) FontWeight.Medium else FontWeight.Normal,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                color = ReelColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = count.toString(),
                color = ReelColors.TextTertiary,
                fontSize = 12.sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                color = ReelColors.TextTertiary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onAction() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun SavedSeriesRow(
    series: SavedSeries,
    onResume: () -> Unit,
    onDelete: () -> Unit
) {
    val total = series.orderedShortcodes.size.coerceAtLeast(1)
    val watched = series.watchedShortcodes.count { it in series.orderedShortcodes }
    val progress = (watched.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onResume() }
            .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ThumbnailBox(
            url = series.coverThumbnailUrl,
            fallbackLabel = series.username,
            width = 50,
            height = 64
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = series.title,
                color = ReelColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "@${series.username} · $watched of $total watched",
                color = ReelColors.TextSecondary,
                fontSize = 12.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(7.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = ReelColors.ActionBg,
                trackColor = ReelColors.Hairline
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Remove saved series",
                tint = ReelColors.TextTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun RecentReelRow(
    entry: RecentReelEntry,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val cleanCaption = entry.caption.replace(Regex("\\s+"), " ").trim()
    val hasCaption = cleanCaption.isNotEmpty()
    val title = if (hasCaption) cleanCaption else "Reel"
    val timeText = formatRelativeTime(entry.watchedAtMs)
    val meta = buildString {
        if (entry.username.isNotBlank()) append("@${entry.username}")
        else append(entry.shortcode)
        if (timeText.isNotEmpty()) {
            append(" · ")
            append(timeText)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ThumbnailBox(
            url = entry.thumbnailUrl,
            fallbackLabel = entry.username,
            width = 44,
            height = 56
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = ReelColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = meta,
                color = ReelColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove from recent",
                tint = ReelColors.TextTertiary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
internal fun ThumbnailBox(
    url: String,
    fallbackLabel: String,
    width: Int,
    height: Int
) {
    var loadFailed by remember(url) { mutableStateOf(false) }
    val showImage = url.isNotBlank() && !loadFailed
    val monogram = fallbackLabel.trimStart('@').firstOrNull()?.uppercaseChar()?.toString()

    Box(
        modifier = Modifier
            .size(width = width.dp, height = height.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ReelColors.SurfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        if (showImage) {
            AsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { loadFailed = true }
            )
        } else if (monogram != null) {
            Text(
                text = monogram,
                color = ReelColors.TextTertiary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = ReelColors.TextTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun formatRelativeTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return ""
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        diffSec < 172800L -> "Yesterday"
        else -> "${diffSec / 86400L}d ago"
    }
}
