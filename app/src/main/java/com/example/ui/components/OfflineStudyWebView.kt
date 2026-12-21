package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.util.concurrent.atomic.AtomicBoolean
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.ReadingTheme
import com.example.ui.WebViewCommand
import kotlinx.coroutines.flow.SharedFlow
import org.json.JSONObject
import java.io.ByteArrayInputStream

private const val LOCAL_HOST = "appassets.local"
private const val LOCAL_ENTRY_URL = "https://$LOCAL_HOST/study_notes.html"

private class DermJavascriptBridge(
    private val mainHandler: Handler,
    private val onContentReady: () -> Unit,
    private val onScrollProgress: (Float, String, Boolean) -> Unit,
    private val onSearchCountChanged: (Int) -> Unit,
    private val onSearchMatchPosition: (Int, Int) -> Unit,
    private val onSearchCleared: () -> Unit,
    private val onTopicChanged: (String) -> Unit,
    private val onLightboxStateChanged: (Boolean) -> Unit,
    private val onQuizScored: (String, Int, Int) -> Unit
) {
    @JavascriptInterface
    fun onContentReady() {
        mainHandler.post { onContentReady.invoke() }
    }

    @JavascriptInterface
    fun onScrollProgress(progress: Float, activeSectionId: String, showTop: Boolean) {
        mainHandler.post { onScrollProgress.invoke(progress, activeSectionId, showTop) }
    }

    @JavascriptInterface
    fun onSearchCountChanged(count: Int) {
        mainHandler.post { onSearchCountChanged.invoke(count) }
    }

    @JavascriptInterface
    fun onSearchMatchPosition(activeIdx: Int, totalMatches: Int) {
        mainHandler.post { onSearchMatchPosition.invoke(activeIdx, totalMatches) }
    }

    @JavascriptInterface
    fun onSearchCleared() {
        mainHandler.post { onSearchCleared.invoke() }
    }

    @JavascriptInterface
    fun onTopicChanged(topicId: String) {
        mainHandler.post { onTopicChanged.invoke(topicId) }
    }

    @JavascriptInterface
    fun onLightboxStateChanged(isOpen: Boolean) {
        mainHandler.post { onLightboxStateChanged.invoke(isOpen) }
    }

    @JavascriptInterface
    fun onQuizScored(topicId: String, correct: Int, total: Int) {
        mainHandler.post { onQuizScored.invoke(topicId, correct, total) }
    }
}

private class OfflineAssetWebViewClient(
    private val context: Context,
    private val onPageLoaded: () -> Unit
) : WebViewClient() {

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        onPageLoaded()
    }

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val url = request?.url ?: return true
        // Only allow same-origin anchor/asset navigation; block all external links
        return url.host != LOCAL_HOST
    }

    override fun shouldInterceptRequest(
        view: WebView?,
        request: WebResourceRequest?
    ): WebResourceResponse? {
        val uri = request?.url ?: return blockedOfflineResponse()
        if (uri.host != LOCAL_HOST) {
            return blockedOfflineResponse()
        }
        val rawPath = (uri.path ?: "").trimStart('/')
        if (rawPath.isEmpty() || rawPath.contains("..")) {
            return blockedOfflineResponse()
        }
        return try {
            val stream = context.assets.open(rawPath)
            val mimeType = guessMimeType(rawPath)
            val encoding = if (mimeType.startsWith("text/") || mimeType == "application/javascript" || mimeType == "image/svg+xml") {
                "UTF-8"
            } else {
                null
            }
            WebResourceResponse(mimeType, encoding, stream)
        } catch (_: Exception) {
            blockedOfflineResponse()
        }
    }

    private fun guessMimeType(path: String): String {
        val lower = path.lowercase()
        return when {
            lower.endsWith(".html") -> "text/html"
            lower.endsWith(".css") -> "text/css"
            lower.endsWith(".js") -> "application/javascript"
            lower.endsWith(".json") -> "application/json"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".webp") -> "image/webp"
            lower.endsWith(".gif") -> "image/gif"
            lower.endsWith(".svg") -> "image/svg+xml"
            lower.endsWith(".ttf") -> "font/ttf"
            lower.endsWith(".woff2") -> "font/woff2"
            else -> "application/octet-stream"
        }
    }

    private fun blockedOfflineResponse(): WebResourceResponse =
        WebResourceResponse(
            "text/plain",
            "UTF-8",
            403,
            "Offline Mode",
            emptyMap(),
            ByteArrayInputStream(ByteArray(0))
        )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OfflineStudyWebView(
    readingTheme: ReadingTheme,
    isVisible: Boolean,
    commands: SharedFlow<WebViewCommand>,
    onContentReady: () -> Unit,
    onScrollProgress: (Float, String, Boolean) -> Unit,
    onSearchCountChanged: (Int) -> Unit,
    onSearchMatchPosition: (Int, Int) -> Unit,
    onSearchCleared: () -> Unit,
    onTopicChanged: (String) -> Unit,
    onLightboxStateChanged: (Boolean) -> Unit,
    onQuizScored: (String, Int, Int) -> Unit,
    onVerticalScrollChanged: (scrollYDp: Float, deltaYDp: Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val readySignaled = remember { AtomicBoolean(false) }
    val latestOnVerticalScrollChanged by rememberUpdatedState(onVerticalScrollChanged)

    val signalReadyOnce = remember(onContentReady) {
        {
            if (readySignaled.compareAndSet(false, true)) {
                mainHandler.post { onContentReady() }
            }
        }
    }

    val webView = remember(context) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(themeBackgroundColorInt(readingTheme))
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                builtInZoomControls = false
                displayZoomControls = false
                useWideViewPort = true
                loadWithOverviewMode = true
                cacheMode = WebSettings.LOAD_NO_CACHE
                textZoom = textZoom.coerceIn(90, 120)
            }
            isVerticalScrollBarEnabled = true
            webChromeClient = WebChromeClient()
            webViewClient = OfflineAssetWebViewClient(
                context = context,
                onPageLoaded = {
                    // Safety fallback for older Android WebViews if the JS bridge ready callback is delayed
                    mainHandler.postDelayed({ signalReadyOnce() }, 350L)
                }
            )
            addJavascriptInterface(
                DermJavascriptBridge(
                    mainHandler = mainHandler,
                    onContentReady = { signalReadyOnce() },
                    onScrollProgress = onScrollProgress,
                    onSearchCountChanged = onSearchCountChanged,
                    onSearchMatchPosition = onSearchMatchPosition,
                    onSearchCleared = onSearchCleared,
                    onTopicChanged = onTopicChanged,
                    onLightboxStateChanged = onLightboxStateChanged,
                    onQuizScored = onQuizScored
                ),
                "DermBridge"
            )
            val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
            setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                val scrollYDp = scrollY / density
                val deltaYDp = (scrollY - oldScrollY) / density
                latestOnVerticalScrollChanged(scrollYDp, deltaYDp)
            }
            loadUrl(LOCAL_ENTRY_URL)
        }
    }

    LaunchedEffect(readingTheme) {
        webView.setBackgroundColor(themeBackgroundColorInt(readingTheme))
    }

    LaunchedEffect(webView, commands) {
        commands.collect { cmd ->
            val script = when (cmd) {
                is WebViewCommand.ApplyAllPreferences -> {
                    val p = cmd.prefs
                    buildString {
                        append("if(window.DermApp){")
                        append("window.DermApp.setTheme(${JSONObject.quote(p.theme.jsKey)});")
                        append("window.DermApp.setFontSize(${JSONObject.quote(p.textSize.jsKey)});")
                        append("window.DermApp.setDensity(${JSONObject.quote(p.density.jsKey)});")
                        append("window.DermApp.setImageMode(${JSONObject.quote(p.imageMode.jsKey)});")
                        if (p.activeTopic != "all" || cmd.restoreScrollYDp > 0f) {
                            append("window.DermApp.setTopic(${JSONObject.quote(p.activeTopic)}, ${cmd.restoreScrollYDp});")
                        }
                        append("}")
                    }
                }
                is WebViewCommand.SetTheme ->
                    "window.DermApp && window.DermApp.setTheme(${JSONObject.quote(cmd.theme.jsKey)});"
                is WebViewCommand.SetTextSize ->
                    "window.DermApp && window.DermApp.setFontSize(${JSONObject.quote(cmd.size.jsKey)});"
                is WebViewCommand.SetDensity ->
                    "window.DermApp && window.DermApp.setDensity(${JSONObject.quote(cmd.density.jsKey)});"
                is WebViewCommand.SetImageMode ->
                    "window.DermApp && window.DermApp.setImageMode(${JSONObject.quote(cmd.mode.jsKey)});"
                is WebViewCommand.SetTopic ->
                    "window.DermApp && window.DermApp.setTopic(${JSONObject.quote(cmd.topicId)}, ${cmd.restoreScrollYDp});"
                is WebViewCommand.SetSearch ->
                    "window.DermApp && window.DermApp.setSearch(${JSONObject.quote(cmd.query)});"
                is WebViewCommand.JumpSearchMatch ->
                    "window.DermApp && window.DermApp.jumpSearchMatch(${cmd.delta});"
                is WebViewCommand.JumpToSection ->
                    "window.DermApp && window.DermApp.jumpToSection(${JSONObject.quote(cmd.sectionId)});"
                WebViewCommand.ScrollToTop ->
                    "window.DermApp && window.DermApp.scrollToTop();"
                WebViewCommand.CloseLightbox ->
                    "window.DermApp && window.DermApp.closeLightbox();"
            }
            webView.evaluateJavascript(script, null)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.removeJavascriptInterface("DermBridge")
            webView.stopLoading()
            webView.destroy()
        }
    }

    AndroidView(
        factory = { webView },
        update = { view ->
            val targetVisibility = if (isVisible) View.VISIBLE else View.INVISIBLE
            if (view.visibility != targetVisibility) {
                view.visibility = targetVisibility
            }
        },
        modifier = modifier
    )
}

private fun themeBackgroundColorInt(theme: ReadingTheme): Int = when (theme) {
    ReadingTheme.LIGHT -> AndroidColor.parseColor("#F6F7F6")
    ReadingTheme.WARM -> AndroidColor.parseColor("#F4EEE1")
    ReadingTheme.DARK -> AndroidColor.parseColor("#040A12")
}
