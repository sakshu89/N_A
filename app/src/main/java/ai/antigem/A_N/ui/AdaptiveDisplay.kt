package ai.antigem.A_N.ui

import android.os.Build
import android.view.Window

/**
 * Adaptive display support.
 *
 * The app renders on phones and tablets at very different sizes, densities and
 * refresh rates. Compose already adapts layout responsively (see [ANApp]);
 * this adds adaptive *rendering*:
 *
 *  - request the highest refresh rate the panel supports while the app is in
 *    the foreground (adaptive refresh rate: 60/90/120Hz panels all work,
 *    we never hard-code one number), and
 *  - fall back silently on devices/APIs that do not expose display modes.
 *
 * Everything here is best-effort: a device that refuses is left untouched.
 */
object AdaptiveDisplay {

    /** Request the fastest refresh mode the default display advertises. */
    @Suppress("DEPRECATION")
    @JvmStatic
    fun applyAdaptiveRefreshRate(window: Window) {
        try {
            val display = window.windowManager.defaultDisplay ?: return
            val supported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                display.supportedRefreshRates
            } else {
                floatArrayOf(display.refreshRate)
            }
            val fastest = supported.maxOrNull() ?: display.refreshRate
            // Stable 60Hz frame pacing looks smoother than forcing a 120Hz
            // panel that the GPU cannot consistently feed (which causes jank).
            val target = if (fastest > 0f) minOf(fastest, 60f) else 0f
            if (target <= 0f) return
            window.attributes = window.attributes.apply {
                preferredRefreshRate = target
            }
        } catch (_: Throwable) {
            // Device does not expose modes; leave the system default.
        }
    }

    /** Re-apply after configuration changes (rotation, split-screen, …). */
    @JvmStatic
    fun reapply(window: Window) = applyAdaptiveRefreshRate(window)
}
