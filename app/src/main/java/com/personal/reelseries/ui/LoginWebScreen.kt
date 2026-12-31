package com.personal.reelseries.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.personal.reelseries.instagram.IgSessionManager
import kotlinx.coroutines.delay

/**
 * One-time Instagram WebView login screen (also used as a fallback profile browser).
 *
 * Key compatibility fixes for Instagram's SPA in Android WebView:
 *  - Defaults to Desktop Chrome UA for sign-in (mobile WebView triggers IG's broken app-handoff flow).
 *  - Intercepts intent://, instagram://, and custom schemes so IG doesn't blank the screen.
 *  - Adds WebChromeClient + loading bar + obsidian background + cookie polling for SPA logins.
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
    val isSignInMode = title == "Instagram Sign In"
    var loggedIn by remember { mutableStateOf(IgSessionManager.isLoggedIn()) }
    var desktopMode by remember { mutableStateOf(isSignInMode) }
    var defaultUa by remember { mutableStateOf("") }
    var loadProgress by remember { mutableIntStateOf(0) }
    var statusError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Poll cookies lightly while on the login screen in case IG finishes login via SPA fetch
    LaunchedEffect(Unit) {
        while (true) {
            delay(1500)
            val now = IgSessionManager.isLoggedIn()
            if (now != loggedIn) {
                loggedIn = now
                IgSessionManager.flushCookies()
                onLoginStateChanged(now)
            }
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
                                text = if (loggedIn) {
                                    "Session active on this device"
                                } else if (desktopMode) {
                                    "Desktop view · Sign in once"
                                } else {
                                    "Mobile view · Sign in once"
                                },
                                color = if (loggedIn) ReelColors.Success else ReelColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            val nextDesktop = !desktopMode
                            desktopMode = nextDesktop
                            statusError = null
                            webViewRef?.let { wv ->
                                val baseUa = defaultUa.ifBlank { wv.settings.userAgentString }
                                wv.settings.userAgentString = IgSessionManager.buildUserAgent(baseUa, desktop = nextDesktop)
                                wv.settings.useWideViewPort = true
                                wv.settings.loadWithOverviewMode = true
                                wv.loadUrl(initialUrl)
                            }
                        }) {
                            Icon(
                                if (desktopMode) Icons.Rounded.PhoneAndroid else Icons.Rounded.DesktopWindows,
                                contentDescription = "Toggle desktop site",
                                tint = if (desktopMode) ReelColors.Primary else ReelColors.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = {
                            statusError = null
                            webViewRef?.reload()
                        }) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Reload",
                                tint = ReelColors.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (loggedIn) {
                            IconButton(onClick = {
                                IgSessionManager.clearSession {
                                    loggedIn = false
                                    statusError = null
                                    onLoginStateChanged(false)
                                    webViewRef?.post { webViewRef?.loadUrl(IgSessionManager.IG_LOGIN_URL) }
                                }
                            }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Sign out",
                                    tint = ReelColors.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = ReelColors.Hairline)
                if (loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = ReelColors.Primary,
                        trackColor = ReelColors.SurfaceElevated
                    )
                }
                if (!statusError.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ReelColors.Danger.copy(alpha = 0.16f))
                            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = statusError.orEmpty(),
                            color = ReelColors.TextPrimary,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (desktopMode) "Try Mobile" else "Try Desktop",
                            color = ReelColors.Primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable {
                                    desktopMode = !desktopMode
                                    statusError = null
                                    webViewRef?.let { wv ->
                                        val baseUa = defaultUa.ifBlank { wv.settings.userAgentString }
                                        wv.settings.userAgentString = IgSessionManager.buildUserAgent(baseUa, desktop = desktopMode)
                                        wv.loadUrl(initialUrl)
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                        IconButton(
                            onClick = { statusError = null },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Dismiss error",
                                tint = ReelColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (loggedIn && title == "Instagram Sign In") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ReelColors.Surface)
                        .navigationBarsPadding()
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
            } else if (title == "Instagram Sign In") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ReelColors.Surface)
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Page not loading? Switch view here.",
                        color = ReelColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = if (desktopMode) "Use Mobile" else "Use Desktop",
                        color = ReelColors.Primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable {
                                val nextDesktop = !desktopMode
                                desktopMode = nextDesktop
                                statusError = null
                                webViewRef?.let { wv ->
                                    val baseUa = defaultUa.ifBlank { wv.settings.userAgentString }
                                    wv.settings.userAgentString = IgSessionManager.buildUserAgent(baseUa, desktop = nextDesktop)
                                    wv.loadUrl(initialUrl)
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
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
                    setBackgroundColor(Color.rgb(9, 9, 11))
                    val originalUa = settings.userAgentString.orEmpty()
                    defaultUa = originalUa

                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    settings.setSupportMultipleWindows(false)
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.userAgentString = IgSessionManager.buildUserAgent(originalUa, desktop = desktopMode)

                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            loadProgress = newProgress
                        }

                        override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                            if (consoleMessage?.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                                val msg = consoleMessage.message().orEmpty()
                                if (msg.isNotBlank()) {
                                    // Instagram's SPA logs non-fatal internal errors (e.g. "ErrorUtils caught an error")
                                    // during normal login/2FA flows; keep them in logcat instead of alarming the user.
                                    Log.d("ReelSeriesLogin", msg.take(240))
                                }
                            }
                            return true
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val target = request?.url?.toString().orEmpty()
                            // Prevent Instagram app deep-link redirects from blanking out the WebView
                            if (IgSessionManager.isExternalAppScheme(target)) {
                                return true
                            }
                            return false
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            statusError = null
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            loadProgress = 100
                            IgSessionManager.flushCookies()
                            val nowLoggedIn = IgSessionManager.isLoggedIn()
                            if (nowLoggedIn != loggedIn) {
                                loggedIn = nowLoggedIn
                                onLoginStateChanged(nowLoggedIn)
                            }
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true) {
                                val url = request.url?.toString().orEmpty()
                                val code = error?.errorCode
                                if (!IgSessionManager.isExternalAppScheme(url) &&
                                    code != WebViewClient.ERROR_UNSUPPORTED_SCHEME
                                ) {
                                    statusError = "Load error ($code): ${error?.description}"
                                }
                            }
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?
                        ): Boolean {
                            statusError = "WebView restarted — tap Reload."
                            return true
                        }
                    }

                    loadUrl(initialUrl)
                    webViewRef = this
                }
            }
        )
    }
}
