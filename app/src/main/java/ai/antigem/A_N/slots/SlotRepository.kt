package ai.antigem.A_N.slots

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** A user-defined tool in the side slot panel. No code edits required. */
data class ToolSlot(
    val id: String,
    val name: String,
    val icon: String = "🧩",
    val action: String = "open_app",
    val app: String = "",
    val params: String = "",
    val enabled: Boolean = true
)

/** A named multi-step routine built from slot tools. */
data class SkillSlot(
    val id: String,
    val name: String,
    val trigger: String,
    val steps: List<String>,
    val enabled: Boolean = true
)

data class SlotPack(val slots: List<ToolSlot>, val skills: List<SkillSlot>)

/**
 * Persists side slots and skills as plain JSON in app-private storage, with
 * import/export so setups can be shared without touching Kotlin code.
 */
class SlotRepository(private val context: Context) {
    private val file: File get() = File(context.filesDir, "slots.json")

    @Volatile
    var pack: SlotPack = load()
        private set

    fun save(pack: SlotPack) {
        this.pack = pack
        val root = JSONObject()
        val slots = JSONArray()
        pack.slots.forEach {
            slots.put(JSONObject().apply {
                put("id", it.id); put("name", it.name); put("icon", it.icon)
                put("action", it.action); put("app", it.app); put("params", it.params)
                put("enabled", it.enabled)
            })
        }
        val skills = JSONArray()
        pack.skills.forEach {
            skills.put(JSONObject().apply {
                put("id", it.id); put("name", it.name); put("trigger", it.trigger)
                put("enabled", it.enabled)
                val a = JSONArray(); it.steps.forEach(a::put); put("steps", a)
            })
        }
        root.put("slots", slots); root.put("skills", skills)
        file.writeText(root.toString())
    }

    fun load(): SlotPack {
        if (!file.exists()) return SlotPack(emptyList(), emptyList())
        return try {
        val root = JSONObject(file.readText())
        val slots = mutableListOf<ToolSlot>()
        val sa = root.optJSONArray("slots") ?: JSONArray()
        for (i in 0 until sa.length()) {
            val o = sa.getJSONObject(i)
            slots.add(ToolSlot(
                o.optString("id", "s$i"), o.optString("name", "Slot $i"),
                o.optString("icon", "🧩"), o.optString("action", "open_app"),
                o.optString("app", ""), o.optString("params", ""),
                o.optBoolean("enabled", true)
            ))
        }
        val skills = mutableListOf<SkillSlot>()
        val ka = root.optJSONArray("skills") ?: JSONArray()
        for (i in 0 until ka.length()) {
            val o = ka.getJSONObject(i)
            val steps = mutableListOf<String>()
            val st = o.optJSONArray("steps") ?: JSONArray()
            for (j in 0 until st.length()) steps.add(st.optString(j))
            skills.add(SkillSlot(
                o.optString("id", "k$i"), o.optString("name", "Skill $i"),
                o.optString("trigger", ""), steps, o.optBoolean("enabled", true)
            ))
        }
        SlotPack(slots, skills)
        } catch (_: Exception) {
            SlotPack(emptyList(), emptyList())
        }
    }

    fun exportJson(): String = try { file.readText() } catch (_: Exception) { "{}" }

    fun importJson(json: String): Boolean = try {
        val root = JSONObject(json)
        root.getJSONArray("slots"); root.getJSONArray("skills")
        file.writeText(json)
        pack = load()
        true
    } catch (_: Exception) {
        false
    }

    fun addSlot(slot: ToolSlot) = save(pack.copy(slots = pack.slots + slot))
    fun removeSlot(id: String) = save(pack.copy(slots = pack.slots.filterNot { it.id == id }))
    fun addSkill(skill: SkillSlot) = save(pack.copy(skills = pack.skills + skill))
    fun removeSkill(id: String) = save(pack.copy(skills = pack.skills.filterNot { it.id == id }))
}
