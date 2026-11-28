package ai.antigem.A_N.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Hosts the shared Three.js holographic avatar in a WebView.
 * Real WebGL (GPU shaders + GPU particles), not an image/GIF/video.
 */
@Composable
fun AvatarView(
    state: String,
    voiceLevel: Float = 0f,
    modifier: Modifier = Modifier,
    onReady: () -> Unit = {}
) {
    val webViewRef = remember { mutableStateOf<WebView?>(null) }
    val bridge = remember {
        AvatarBridge(
            onReady = onReady,
            onPageReady = {
                webViewRef.value?.post {
                    // Phones: start at the low tier for iPhone-like frame pacing.
                    webViewRef.value?.evaluateJavascript(
                        "window.A_N_Avatar && window.A_N_Avatar.setQuality('low')", null
                    )
                }
            }
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> webViewRef.value?.onPause()
                Lifecycle.Event.ON_RESUME -> webViewRef.value?.onResume()
                Lifecycle.Event.ON_DESTROY -> webViewRef.value?.destroy()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                val webView = this
                webViewRef.value = this
                @SuppressLint("SetJavaScriptEnabled")
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                @Suppress("DEPRECATION")
                settings.allowFileAccessFromFileURLs = true
                @Suppress("DEPRECATION")
                settings.allowUniversalAccessFromFileURLs = true
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                setBackgroundColor(Color.TRANSPARENT)
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                webViewClient = object : WebViewClient() {
                    override fun onReceivedError(
                        view: WebView?, errorCode: Int, description: String?, failingUrl: String?
                    ) {
                        showDiagnostic(webView, "Load failed: $description ($failingUrl)")
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(message: ConsoleMessage?): Boolean {
                        if (message?.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                            showDiagnostic(webView, "JS: ${message.message()}")
                        }
                        return true
                    }
                }
                addJavascriptInterface(bridge, "AvatarBridge")
                loadUrl("file:///android_asset/index.html")
            }
        },
        update = { webView ->
            val safeState = state.replace("'", "\\'")
            webView.evaluateJavascript(
                "if(window.A_N_Avatar){window.A_N_Avatar.setState('$safeState');" +
                    "window.A_N_Avatar.setVoiceLevel($voiceLevel);}",
                null
            )
        }
    )
}

private fun showDiagnostic(view: WebView?, message: String) {
    val safe = message.replace("'", "\\'")
    view?.evaluateJavascript(
        "var d=document.getElementById('err'); if(!d){d=document.createElement('div');" +
            "d.id='err';d.style.cssText='position:fixed;top:8px;left:8px;right:8px;" +
            "color:#ff9a9a;font:11px monospace;background:#220000;padding:6px;z-index:99';" +
            "document.body.appendChild(d);} d.textContent='$safe';",
        null
    )
}

class AvatarBridge(
    private val onReady: () -> Unit,
    private val onPageReady: () -> Unit
) {
    @JavascriptInterface
    fun onReady(state: String, quality: String) {
        onReady()
        onPageReady()
    }
}
