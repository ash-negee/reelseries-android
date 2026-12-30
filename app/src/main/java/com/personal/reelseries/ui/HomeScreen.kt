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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.personal.reelseries.data.RecentReelEntry
import com.personal.reelseries.data.SavedSeries
import com.personal.reelseries.domain.UrlExtractor

@Composable
fun HomeScreen(
    isLoggedIn: Boolean,
    savedSeries: List<SavedSeries>,
    recentReels: List<RecentReelEntry>,
    onOpenReelInput: (String) -> Unit,
    onResumeSeries: (SavedSeries) -> Unit,
    onDeleteSeries: (String) -> Unit,
    onOpenLogin: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var inputText by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = ReelColors.Background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header + Login status pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "ReelSeries",
                            color = ReelColors.TextPrimary,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Jump to Prev / Next Reel in any creator's feed",
                            color = ReelColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ReelColors.SurfaceElevated,
                        modifier = Modifier
                            .border(
                                1.dp,
                                if (isLoggedIn) ReelColors.Success.copy(alpha = 0.5f)
                                else ReelColors.Warning.copy(alpha = 0.6f),
                                RoundedCornerShape(50)
                            )
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenLogin() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isLoggedIn) ReelColors.Success else ReelColors.Warning)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isLoggedIn) "IG Connected" else "Sign in IG",
                                color = ReelColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Paste Reel URL Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ReelColors.Surface)
                        .border(1.dp, ReelColors.Border, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Open a Reel Link",
                        color = ReelColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = {
                            inputText = it
                            inputError = null
                        },
                        placeholder = {
                            Text(
                                "https://www.instagram.com/reel/...",
                                color = ReelColors.TextSecondary.copy(alpha = 0.7f),
                                fontSize = 14.sp
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ReelColors.Primary,
                            unfocusedBorderColor = ReelColors.Border,
                            focusedTextColor = ReelColors.TextPrimary,
                            unfocusedTextColor = ReelColors.TextPrimary,
                            cursorColor = ReelColors.Primary
                        ),
                        isError = inputError != null,
                        supportingText = inputError?.let { msg ->
                            { Text(msg, color = ReelColors.Danger, fontSize = 12.sp) }
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val pasted = clipboard.getText()?.text.orEmpty()
                                if (pasted.isNotBlank()) {
                                    inputText = pasted.trim()
                                    inputError = null
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ContentPaste,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = ReelColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Paste", color = ReelColors.TextPrimary)
                        }
                        Button(
                            onClick = {
                                val parsed = UrlExtractor.extractFromText(inputText)
                                if (parsed == null) {
                                    inputError = "Paste a valid Instagram Reel link"
                                } else {
                                    onOpenReelInput(inputText)
                                }
                            },
                            modifier = Modifier.weight(1.4f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ReelColors.Primary)
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Find Next / Prev", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // One-time login nudge if not signed in
            if (!isLoggedIn) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ReelColors.Primary.copy(alpha = 0.2f),
                                        ReelColors.Secondary.copy(alpha = 0.18f)
                                    )
                                )
                            )
                            .border(1.dp, ReelColors.Primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .clickable { onOpenLogin() }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Sign in to Instagram once",
                                color = ReelColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "Your login stays only on your phone and lets ReelSeries list a creator's Reels.",
                                color = ReelColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "Sign in ›",
                            color = ReelColors.Primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Quick How-To card
            if (savedSeries.isEmpty() && recentReels.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ReelColors.Surface)
                            .border(1.dp, ReelColors.Border, RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = null,
                                tint = ReelColors.Secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Fastest way to use",
                                color = ReelColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                        Text(
                            "1. Watch any Reel inside the Instagram app.\n" +
                                "2. Tap Share → Share to… → ReelSeries.\n" +
                                "3. Tap Previous / Next — works for numbered series AND Reels with no caption at all.",
                            color = ReelColors.TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // Continue Watching (Saved Series)
            if (savedSeries.isNotEmpty()) {
                item {
                    Text(
                        text = "Continue Watching",
                        color = ReelColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(savedSeries, key = { it.seriesId }) { series ->
                    SavedSeriesCard(
                        series = series,
                        onResume = { onResumeSeries(series) },
                        onDelete = { onDeleteSeries(series.seriesId) }
                    )
                }
            }

            // Recent Reels History
            if (recentReels.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.History,
                            contentDescription = null,
                            tint = ReelColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Recent Reels",
                            color = ReelColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )
                    }
                }
                items(recentReels, key = { it.shortcode }) { entry ->
                    RecentReelRow(
                        entry = entry,
                        onClick = { onOpenReelInput("https://www.instagram.com/reel/${entry.shortcode}/") }
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedSeriesCard(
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
            .clip(RoundedCornerShape(16.dp))
            .background(ReelColors.Surface)
            .border(1.dp, ReelColors.Border, RoundedCornerShape(16.dp))
            .clickable { onResume() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 54.dp, height = 74.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ReelColors.SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            if (series.coverThumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = series.coverThumbnailUrl,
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
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = series.title,
                color = ReelColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "@${series.username} · $watched / $total watched",
                color = ReelColors.TextSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = ReelColors.Primary,
                trackColor = ReelColors.SurfaceElevated
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Rounded.BookmarkRemove,
                contentDescription = "Remove saved series",
                tint = ReelColors.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun RecentReelRow(
    entry: RecentReelEntry,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ReelColors.Surface)
            .clickable { onClick() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 58.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ReelColors.SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            if (entry.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = entry.thumbnailUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = ReelColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (entry.username.isNotBlank()) "@${entry.username}" else "Instagram Reel",
                color = ReelColors.TextPrimary,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp
            )
            Text(
                text = entry.caption.replace(Regex("\\s+"), " ").trim().ifBlank { entry.shortcode },
                color = ReelColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.Rounded.PlayArrow,
            contentDescription = "Open",
            tint = ReelColors.Primary,
            modifier = Modifier.size(20.dp)
        )
    }
}
