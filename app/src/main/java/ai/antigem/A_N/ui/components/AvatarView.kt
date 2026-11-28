package ai.antigem.A_N.ui.components

import android.opengl.GLSurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import ai.antigem.A_N.avatar.NativeAvatarRenderer
import ai.antigem.A_N.avatar.AvatarSettings

/**
 * Native holographic avatar view — a real OpenGL view inside the app.
 * No WebView, no image, no GIF.
 */
@Composable
fun AvatarView(
    state: String,
    voiceLevel: Float = 0f,
    modifier: Modifier = Modifier,
    onReady: () -> Unit = {}
) {
    val renderer = remember { NativeAvatarRenderer() }
    val quality by AvatarSettings.quality.collectAsState()

    AndroidView(
        modifier = modifier,
        factory = { context ->
            GLSurfaceView(context).apply {
                setEGLContextClientVersion(2)
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            }
        },
        update = {
            renderer.state = runCatching {
                NativeAvatarRenderer.State.valueOf(state.uppercase())
            }.getOrDefault(NativeAvatarRenderer.State.IDLE)
            renderer.voiceLevel = voiceLevel
            renderer.visible = true
            renderer.setQuality(quality)
        }
    )

    LaunchedEffect(Unit) { onReady() }
}
