package ai.antigem.A_N.cactus

import ai.antigem.A_N.deps.DependencyManager
import ai.antigem.A_N.deps.ModelCatalog
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Cactus engine wrapper. Needle 3 and Mirage are loaded once into the shared
 * native runtime and used as workers by the boss planner.
 */
object CactusEngine {

    @Volatile
    private var ready = false

    fun isReady(): Boolean = ready

    fun load(dependencies: DependencyManager, toolsJson: String = "{}") {
        if (ready) return
        try {
            listOf(ModelCatalog.NEEDLE3, ModelCatalog.MIRAGE).forEach { model ->
                val file = dependencies.fileFor(model)
                if (file.exists()) {
                    CactusNative.load(file.readBytes())
                }
            }
            CactusNative.initNative(
                "You are a precise tool dispatcher. Reply with compact JSON only.",
                toolsJson
            )
            ready = true
        } catch (_: Throwable) {
            ready = false
        }
    }

    suspend fun toolCall(prompt: String, toolsJson: String = "{}"): String = withContext(Dispatchers.IO) {
        if (!ready) load(DependencyManagerHolder.get() ?: return@withContext "Cactus engine is not installed.", toolsJson)
        CactusNative.completeNative(prompt, 160)
    }

    suspend fun describe(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        if (!ready) load(DependencyManagerHolder.get() ?: return@withContext "Cactus engine is not installed.")
        val w = bitmap.width
        val h = bitmap.height
        val argb = IntArray(w * h)
        bitmap.getPixels(argb, 0, w, 0, 0, w, h)
        val rgb = ByteArray(w * h * 3)
        var i = 0
        for (pixel in argb) {
            rgb[i++] = ((pixel shr 16) and 0xFF).toByte()
            rgb[i++] = ((pixel shr 8) and 0xFF).toByte()
            rgb[i++] = (pixel and 0xFF).toByte()
        }
        CactusNative.describeNative(rgb, w, h)
    }

    /** JSON schema for the current tool list, fed to Needle 3. */
    fun toolsJson(names: List<String>): String {
        val arr = JSONArray()
        names.forEach { n ->
            arr.put(JSONObject().apply {
                put("name", n)
                put("description", "Call $n with the required arguments")
            })
        }
        return JSONObject().put("tools", arr).toString()
    }

    internal object DependencyManagerHolder {
        @Volatile
        var instance: DependencyManager? = null
        fun get(): DependencyManager? = instance
    }
}
