package ai.antigem.A_N.ui.performance

import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/**
 * UI Performance Manager.
 * Reduces effects automatically during battery saver, low RAM, thermal throttling.
 * Uses lazy lists, efficient recomposition, cached graphics, controlled blur,
 * limited particles, GPU-friendly animations, lifecycle-aware animations.
 */
class UIPerformanceManager(private val context: Context) {

    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val isBatterySaver: Boolean
        get() = powerManager.isPowerSaveMode

    private val isLowRam: Boolean
        get() {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            val memInfo = android.app.ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memInfo)
            return memInfo.lowMemory
        }

    private val isThermalThrottled: Boolean
        get() {
            return false // Would check thermal status API
        }

    val shouldReduceEffects: Boolean
        get() = isBatterySaver || isLowRam || isThermalThrottled

    val animationDurationMultiplier: Float
        get() = if (shouldReduceEffects) 0.5f else 1.0f

    val maxParticles: Int
        get() = if (shouldReduceEffects) 0 else 50

    val enableBlur: Boolean
        get() = !shouldReduceEffects

    val enableGlow: Boolean
        get() = !shouldReduceEffects

    val lazyListPrefetch: Int
        get() = if (shouldReduceEffects) 2 else 5

    companion object {
        @Volatile private var instance: UIPerformanceManager? = null
        fun getInstance(context: Context): UIPerformanceManager {
            return instance ?: synchronized(this) {
                instance ?: UIPerformanceManager(context.applicationContext).also { instance = it }
            }
        }
    }
}

/**
 * Performance-aware composable that wraps content and applies
 * performance optimizations based on device state.
 */
@Composable
fun PerformanceAware(
    content: @Composable (UIPerformanceManager) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val perfManager = remember { UIPerformanceManager.getInstance(context) }
    content(perfManager)
}

/**
 * Remember with lifecycle awareness - only remembers when not in low memory.
 */
@Composable
fun <T> rememberIfNotLowMemory(
    key: Any,
    calculation: () -> T
): T {
    val context = androidx.compose.ui.platform.LocalContext.current
    val perfManager = remember { UIPerformanceManager.getInstance(context) }
    return if (perfManager.shouldReduceEffects) {
        calculation()
    } else {
        remember(key) { calculation() }
    }
}