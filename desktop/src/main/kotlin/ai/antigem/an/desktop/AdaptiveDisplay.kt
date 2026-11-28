package ai.antigem.an.desktop

import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Toolkit
import javax.swing.JFrame
import javax.swing.RepaintManager

/**
 * Adaptive display support for the desktop builds (Windows + Linux share this
 * code; macOS is not a target).
 *
 *  - responsive sizing from the actual screen bounds + work area,
 *  - HiDPI density awareness (scales from the graphics transform),
 *  - double-buffered smooth painting,
 *  - reads the panel's adaptive refresh rate (e.g. 60/120/144Hz) and renders
 *    in sync with whatever the OS exposes; never hard-codes 60Hz, and never
 *    claims to change the monitor's mode on an OS that does not permit it.
 */
object AdaptiveDisplay {

    @Volatile
    var refreshRateHz: Int = 60
        private set

    @JvmStatic
    fun apply(frame: JFrame) {
        try {
            val gc = frame.graphicsConfiguration
            val toolkit = Toolkit.getDefaultToolkit()
            val screen = toolkit.screenSize
            val insets = toolkit.getScreenInsets(gc)
            val availW = (screen.width - insets.left - insets.right).coerceAtLeast(1)
            val availH = (screen.height - insets.top - insets.bottom).coerceAtLeast(1)

            val targetW = (availW * 0.82f).toInt().coerceAtLeast(760).coerceAtMost(availW)
            val targetH = (availH * 0.82f).toInt().coerceAtLeast(620).coerceAtMost(availH)
            frame.size = Dimension(targetW, targetH)
            frame.setLocationRelativeTo(null)

            // Smooth, tear-free painting.
            try {
                RepaintManager.currentManager(frame).isDoubleBufferingEnabled = true
            } catch (_: Throwable) {
            }

            // HiDPI density scale (Windows 125%, Linux fractional, etc.).
            val scale = try { gc.defaultTransform.scaleX.toFloat() } catch (_: Throwable) { 1f }
            if (scale > 1.01f) applyFontScale(scale)

            // Adaptive refresh rate: read what the panel reports; render in sync.
            refreshRateHz = try {
                val g = GraphicsEnvironment.getLocalGraphicsEnvironment()
                val device = g.defaultScreenDevice
                val mode = device?.displayMode
                val rate = mode?.refreshRate ?: 0
                if (rate > 0) rate else 60
            } catch (_: Throwable) {
                60
            }
        } catch (_: Throwable) {
            // Leave defaults; never block startup on display probing.
        }
    }

    private fun applyFontScale(scale: Float) {
        // Scale default fonts without breaking layout.
        val base = javax.swing.UIManager.getDefaults()
        val keys = listOf("Label.font", "Button.font", "TextField.font", "TextArea.font", "ScrollPane.font")
        keys.forEach { key ->
            val font = base.getFont(key) ?: return@forEach
            base[key] = font.deriveFont(font.size2D * scale.coerceIn(1f, 1.75f))
        }
    }
}
