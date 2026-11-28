package ai.antigem.A_N.brain

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle

/**
 * Acceleration Manager - detects CPU, GPU, NPU and supported runtime backends.
 * Benchmarks available backends and chooses fastest stable configuration.
 * Does NOT assume GPU is always faster.
 */
enum class AccelerationBackend {
    CPU,
    GPU,
    NPU,
    AUTO
}

enum class BackendStatus {
    AVAILABLE,
    UNAVAILABLE,
    UNSUPPORTED,
    THROTTLED
}

/**
 * Hardware capabilities of the device.
 */
data class HardwareProfile(
    val cpuCores: Int,
    val cpuArchitecture: String,
    val totalRamMB: Long,
    val availableRamMB: Long,
    val gpuAvailable: Boolean,
    val gpuName: String?,
    val npuAvailable: Boolean,
    val npuName: String?,
    val supportsOpenCL: Boolean,
    val supportsVulkan: Boolean,
    val supportsNNIAPI: Boolean,
    val thermalThrottled: Boolean,
    val batteryLevel: Int,
    val isBatterySaver: Boolean
)

/**
 * Performance metrics for a backend.
 */
data class BackendMetrics(
    val backend: AccelerationBackend,
    val tokensPerSecond: Double,
    val latencyMs: Long,
    val ramUsageMB: Int,
    val modelLoadTimeMs: Long,
    val cpuUtilization: Float,
    val gpuUtilization: Float?,
    val temperatureCelsius: Float?,
    val isStable: Boolean
)

/**
 * Acceleration Manager - detects hardware, benchmarks backends,
 * and selects the fastest stable configuration.
 */
class AccelerationManager(private val context: Context) {

    private val hardwareProfile: HardwareProfile
    private val backendMetrics = mutableMapOf<AccelerationBackend, BackendMetrics>()
    private var selectedBackend: AccelerationBackend = AccelerationBackend.CPU

    init {
        hardwareProfile = detectHardware()
    }

    private fun detectHardware(): HardwareProfile {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val memInfo = android.app.ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)

        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager

        return HardwareProfile(
            cpuCores = Runtime.getRuntime().availableProcessors(),
            cpuArchitecture = Build.CPU_ABI,
            totalRamMB = memInfo.totalMem / 1024 / 1024,
            availableRamMB = memInfo.availMem / 1024 / 1024,
            gpuAvailable = true, // Would check OpenGL ES / Vulkan support
            gpuName = null,
            npuAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P, // NNAPI available
            npuName = null,
            supportsOpenCL = false, // Would check
            supportsVulkan = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
            supportsNNIAPI = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
            thermalThrottled = false, // Would check thermal status
            batteryLevel = 100, // Would check battery
            isBatterySaver = false // Would check battery saver mode
        )
    }

    /**
     * Get the hardware profile.
     */
    fun getHardwareProfile(): HardwareProfile {
        return hardwareProfile
    }

    /**
     * Benchmark all available backends with a model.
     */
    suspend fun benchmarkBackends(modelId: String): Map<AccelerationBackend, BackendMetrics> {
        val results = mutableMapOf<AccelerationBackend, BackendMetrics>()

        // Benchmark CPU (always available)
        results[AccelerationBackend.CPU] = runBenchmark(AccelerationBackend.CPU, modelId)

        // Benchmark GPU if available
        if (hardwareProfile.gpuAvailable && !hardwareProfile.isBatterySaver) {
            results[AccelerationBackend.GPU] = runBenchmark(AccelerationBackend.GPU, modelId)
        }

        // Benchmark NPU if available
        if (hardwareProfile.npuAvailable) {
            results[AccelerationBackend.NPU] = runBenchmark(AccelerationBackend.NPU, modelId)
        }

        backendMetrics.putAll(results)
        return results
    }

    private suspend fun runBenchmark(backend: AccelerationBackend, modelId: String): BackendMetrics {
        // Would run actual benchmark: load model, generate tokens, measure performance
        return BackendMetrics(
            backend = backend,
            tokensPerSecond = 0.0,
            latencyMs = 0,
            ramUsageMB = 0,
            modelLoadTimeMs = 0,
            cpuUtilization = 0f,
            gpuUtilization = null,
            temperatureCelsius = null,
            isStable = true
        )
    }

    /**
     * Select the fastest stable backend.
     * Does NOT assume GPU is always faster.
     */
    fun selectBestBackend(): AccelerationBackend {
        if (hardwareProfile.isBatterySaver || hardwareProfile.thermalThrottled) {
            return AccelerationBackend.CPU
        }

        var best: BackendMetrics? = null
        for (metrics in backendMetrics.values) {
            if (metrics.isStable) {
                if (best == null || metrics.tokensPerSecond > best!!.tokensPerSecond) {
                    best = metrics
                }
            }
        }

        selectedBackend = best?.backend ?: AccelerationBackend.CPU
        return selectedBackend
    }

    fun getSelectedBackend(): AccelerationBackend {
        return selectedBackend
    }

    fun getBackendMetrics(backend: AccelerationBackend): BackendMetrics? {
        return backendMetrics[backend]
    }

    /**
     * Check if low-memory protection should activate.
     */
    fun shouldUseLowMemoryMode(): Boolean {
        return hardwareProfile.availableRamMB < 512 || hardwareProfile.isBatterySaver
    }

    companion object {
        @Volatile private var instance: AccelerationManager? = null
        fun getInstance(context: Context): AccelerationManager {
            return instance ?: synchronized(this) {
                instance ?: AccelerationManager(context.applicationContext).also { instance = it }
            }
        }
    }
}