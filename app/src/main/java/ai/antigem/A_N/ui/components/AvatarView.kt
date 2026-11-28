package ai.antigem.A_N.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Hosts the shared Three.js holographic avatar in a WebView.
 *
 * This is a real WebGL renderer (GPU shaders + GPU particles), not an image,
 * GIF or video. The character and its state machine live in `avatar/avatar.js`;
 * this file only forwards N_A's existing assistant state to it.
 */
@Composable
fun AvatarView(
    state: String,
    voiceLevel: Float = 0f,
    modifier: Modifier = Modifier,
    onReady: () -> Unit = {}
) {
    val bridge = remember { AvatarBridge(onReady) }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                @SuppressLint("SetJavaScriptEnabled")
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                setBackgroundColor(Color.TRANSPARENT)
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                webViewClient = WebViewClient()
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

class AvatarBridge(private val onReady: () -> Unit) {
    @JavascriptInterface
    fun onReady(state: String, quality: String) {
        onReady()
    }
}
