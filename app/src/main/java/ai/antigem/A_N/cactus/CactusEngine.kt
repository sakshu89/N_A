package ai.antigem.A_N.cactus

import ai.antigem.A_N.deps.DependencyManager
import ai.antigem.A_N.deps.ModelCatalog
import ai.antigem.A_N.tool.ToolDefinition
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Cactus engine wrapper. Needle 3 and Mirage are loaded once into the shared
 * native runtime and used as workers by the boss planner.
 */
object CactusEngine {

    @Volatile
    private var ready = false
    @Volatile
    private var lastError: String = ""
    @Volatile
    private var activeToolsJson: String = "[]"

    fun isReady(): Boolean = ready

    fun lastError(): String = lastError.ifBlank { "unknown native error" }

    fun load(dependencies: DependencyManager, toolsJson: String = "[]") {
        if (ready) return
        DependencyManagerHolder.instance = dependencies
        activeToolsJson = toolsJson
        lastError = ""
        try {
            val loaded = mutableListOf<String>()
            listOf(ModelCatalog.NEEDLE3, ModelCatalog.MIRAGE).forEach { model ->
                val file = dependencies.fileFor(model)
                if (!file.exists() || file.length() < 1000L) {
                    lastError += "${model.name}: file missing. "
                    return@forEach
                }
                val code = CactusNative.load(file.readBytes())
                if (code < 0) {
                    lastError += "${model.name}: native load returned $code. "
                } else {
                    loaded.add(model.name)
                }
            }
            if (loaded.isEmpty()) {
                lastError += "No Cactus model could be loaded. "
                ready = false
                return
            }
            // Needle's system turn holds session facts; a date line is what the
            // reference runtime renders there.
            val date = SimpleDateFormat("yyyy-MM-dd EEE", Locale.US).format(Date())
            val init = CactusNative.initNative("date: $date", toolsJson)
            if (init < 0) {
                lastError += "init returned $init: ${CactusNative.lastError()}"
                ready = false
                return
            }
            ready = true
        } catch (t: Throwable) {
            lastError = t.message ?: t.javaClass.simpleName
            ready = false
        }
    }

    suspend fun toolCall(prompt: String): String = withContext(Dispatchers.IO) {
        if (!ready) {
            load(
                DependencyManagerHolder.get() ?: return@withContext "Cactus engine is not installed.",
                activeToolsJson
            )
        }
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

    /**
     * Needle 3 expects one minified JSON ARRAY of tool definitions, e.g.
     * [{"name":"open_app","description":"...","parameters":{"type":"object",
     * "properties":{...},"required":[...]}}]. A {"tools":[...]} wrapper is not
     * recognised and makes Needle answer "no tools declared, returning the
     * empty call" for every request.
     */
    fun toolsJson(tools: List<ToolDefinition>): String {
        val arr = JSONArray()
        // Needle was trained on small tool sets; accuracy drops past ~2 dozen.
        tools.take(20).forEach { tool ->
            val props = JSONObject()
            val required = JSONArray()
            tool.parameters.forEach { (paramName, param) ->
                val prop = JSONObject()
                    .put("type", param.type)
                    .put("description", param.description)
                param.enumValues?.let { values ->
                    prop.put("enum", JSONArray(values))
                }
                props.put(paramName, prop)
                if (param.required) required.put(paramName)
            }
            val schema = JSONObject()
                .put("type", "object")
                .put("properties", props)
            if (required.length() > 0) schema.put("required", required)
            arr.put(JSONObject()
                .put("name", tool.name)
                .put("description", tool.description)
                .put("parameters", schema))
        }
        return arr.toString()
    }

    internal object DependencyManagerHolder {
        @Volatile
        var instance: DependencyManager? = null
        fun get(): DependencyManager? = instance
    }
}
