package com.personal.reelseries.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.personal.reelseries.instagram.IgSessionManager

/**
 * Serves two purposes:
 *  1. One-time Instagram login screen using Android's real Chromium WebView cookies (on-device only).
 *  2. Fallback browser screen if a user taps "Open Profile" to inspect /{username}/reels/ directly.
 */
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LoginWebScreen(
    initialUrl: String = IgSessionManager.IG_LOGIN_URL,
    title: String = "Instagram Sign In",
    onBack: () -> Unit,
    onLoginStateChanged: (Boolean) -> Unit
) {
    var loggedIn by remember { mutableStateOf(IgSessionManager.isLoggedIn()) }
    var currentUrl by remember { mutableStateOf(initialUrl) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Scaffold(
        containerColor = ReelColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ReelColors.Surface),
                navigationIcon = {
                    IconButton(onClick = {
                        IgSessionManager.flushCookies()
                        onLoginStateChanged(IgSessionManager.isLoggedIn())
                        onBack()
                    }) {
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
                            text = title,
                            color = ReelColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (loggedIn) "Session active on this device" else "Sign in once — stays local",
                            color = if (loggedIn) ReelColors.Success else ReelColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                },
                actions = {
                    if (loggedIn) {
                        IconButton(onClick = {
                            IgSessionManager.clearSession {
                                loggedIn = false
                                onLoginStateChanged(false)
                                webViewRef?.post { webViewRef?.loadUrl(IgSessionManager.IG_LOGIN_URL) }
                            }
                        }) {
                            Icon(
                                Icons.Rounded.Logout,
                                contentDescription = "Sign out",
                                tint = ReelColors.TextSecondary
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (loggedIn && title == "Instagram Sign In") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ReelColors.Surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Button(
                        onClick = {
                            IgSessionManager.flushCookies()
                            onLoginStateChanged(true)
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ReelColors.Success)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Signed in — Continue to ReelSeries", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    ) { innerPadding ->
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            currentUrl = url.orEmpty()
                            IgSessionManager.flushCookies()
                            val nowLoggedIn = IgSessionManager.isLoggedIn()
                            if (nowLoggedIn != loggedIn) {
                                loggedIn = nowLoggedIn
                                onLoginStateChanged(nowLoggedIn)
                            }
                        }
                    }
                    loadUrl(initialUrl)
                    webViewRef = this
                }
            }
        )
    }
}
