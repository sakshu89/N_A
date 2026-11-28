package ai.antigem.A_N.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Path
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Optional device-control service.
 *
 * Android only lets an app read the screen and tap/type in other apps through
 * an accessibility service, and only after the user enables it in system
 * settings. When it is off, every tool that needs it reports exactly that
 * instead of pretending to work.
 */
class ANAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Tools read the tree on demand; no continuous event handling needed.
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    /** All readable text in the active window, top to bottom. */
    fun readScreenText(): String {
        val root = rootInActiveWindow ?: return ""
        val builder = StringBuilder()
        collectText(root, builder, 0)
        return builder.toString().trim()
    }

    fun findText(query: String): String? {
        val root = rootInActiveWindow ?: return null
        val match = findNode(root, query) ?: return null
        val bounds = android.graphics.Rect()
        match.getBoundsInScreen(bounds)
        val cx = bounds.centerX()
        val cy = bounds.centerY()
        return "Found \"$query\" at $cx,$cy"
    }

    /** Find a label on screen and tap it — used for Send/Play/Enter buttons. */
    fun tapText(query: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val match = findNode(root, query) ?: return false
        val bounds = android.graphics.Rect()
        match.getBoundsInScreen(bounds)
        if (bounds.width() <= 0 || bounds.height() <= 0) return false
        return click(bounds.centerX().toFloat(), bounds.centerY().toFloat())
    }

    fun click(x: Float, y: Float): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return false
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 60)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    fun swipe(x1: Float, y1: Float, x2: Float, y2: Float): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return false
        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 300)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    fun setText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
        val args = Bundle().apply {
            putCharSequence(
                AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                text
            )
        }
        return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    /** Screenshot of the default display. Requires Android 11+. Safe from any thread. */
    fun captureScreenshot(): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val latch = CountDownLatch(1)
        var bitmap: Bitmap? = null
        val executor = Executors.newSingleThreadExecutor()
        try {
            val invoke = Runnable {
                try {
                    takeScreenshot(
                        Display.DEFAULT_DISPLAY,
                        executor,
                        object : AccessibilityService.TakeScreenshotCallback {
                            override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                                try {
                                    val hardware = Bitmap.wrapHardwareBuffer(
                                        screenshot.hardwareBuffer,
                                        screenshot.colorSpace
                                    )
                                    bitmap = hardware?.copy(Bitmap.Config.ARGB_8888, false)
                                } catch (_: Throwable) {
                                } finally {
                                    screenshot.hardwareBuffer.close()
                                    latch.countDown()
                                }
                            }

                            override fun onFailure(errorCode: Int) {
                                latch.countDown()
                            }
                        }
                    )
                } catch (_: Throwable) {
                    latch.countDown()
                }
            }
            // takeScreenshot must be called on the main thread; await on ours.
            if (Looper.myLooper() == Looper.getMainLooper()) invoke.run()
            else Handler(Looper.getMainLooper()).post(invoke)
            latch.await(3, TimeUnit.SECONDS)
        } catch (_: Exception) {
            return null
        } finally {
            executor.shutdown()
        }
        return bitmap
    }

    private fun collectText(node: AccessibilityNodeInfo?, builder: StringBuilder, depth: Int) {
        if (node == null || depth > 40) return
        node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.appendLine(it) }
        node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() && node.text.isNullOrEmpty() }
            ?.let { builder.appendLine(it) }
        for (i in 0 until node.childCount) {
            collectText(node.getChild(i), builder, depth + 1)
        }
    }

    private fun findNode(node: AccessibilityNodeInfo?, query: String): AccessibilityNodeInfo? {
        if (node == null) return null
        val text = node.text?.toString() ?: node.contentDescription?.toString()
        if (text != null && text.contains(query, ignoreCase = true)) return node
        for (i in 0 until node.childCount) {
            val found = findNode(node.getChild(i), query)
            if (found != null) return found
        }
        return null
    }

    companion object {
        @Volatile
        var instance: ANAccessibilityService? = null

        fun isEnabled(context: Context): Boolean {
            val enabled = try {
                Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                )
            } catch (_: Exception) {
                null
            } ?: return false

            val expected = ComponentName(context, ANAccessibilityService::class.java)
            return enabled.split(':').any { entry ->
                ComponentName.unflattenFromString(entry) == expected
            }
        }
    }
}
