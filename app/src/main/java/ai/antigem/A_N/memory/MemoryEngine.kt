package ai.antigem.A_N.memory

import java.util.concurrent.ConcurrentHashMap

/**
 * Memory Engine - implements short-term, working, long-term semantic,
 * episodic, and skill memory.
 * Uses local embeddings where possible. Keeps private memory local.
 */
data class ShortTermMemory(
    val conversationId: String,
    val messages: List<MemoryMessage>,
    val maxMessages: Int = 50
)

data class MemoryMessage(
    val role: String,
    val content: String,
    val timestamp: Long,
    val metadata: Map<String, Any> = emptyMap()
)

data class WorkingMemory(
    val taskId: String,
    val goal: String,
    val currentState: String,
    val variables: Map<String, Any> = emptyMap(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class LongTermMemory(
    val id: String,
    val content: String,
    val embedding: FloatArray?,
    val tags: List<String>,
    val importance: Float,
    val createdAt: Long,
    val lastAccessed: Long
)

data class EpisodicMemory(
    val id: String,
    val taskDescription: String,
    val stepsTaken: List<String>,
    val outcome: String,
    val success: Boolean,
    val lessonsLearned: String,
    val timestamp: Long
)

data class SkillMemory(
    val skillName: String,
    val version: String,
    val usageCount: Int,
    val lastUsed: Long,
    val successRate: Float,
    val typicalParameters: Map<String, Any>
)

/**
 * Memory Engine - manages all memory tiers.
 */
class MemoryEngine {

    private val shortTermMemory = ConcurrentHashMap<String, ShortTermMemory>()
    private val workingMemory = ConcurrentHashMap<String, WorkingMemory>()
    private val longTermMemory = ConcurrentHashMap<String, LongTermMemory>()
    private val episodicMemory = ConcurrentHashMap<String, EpisodicMemory>()
    private val skillMemory = ConcurrentHashMap<String, SkillMemory>()

    // Short-term memory
    fun addToShortTerm(conversationId: String, message: MemoryMessage) {
        val current = shortTermMemory[conversationId]
        val updatedMessages = (current?.messages ?: emptyList()) + message
        shortTermMemory[conversationId] = ShortTermMemory(
            conversationId = conversationId,
            messages = updatedMessages.takeLast(current?.maxMessages ?: 50)
        )
    }

    fun getShortTerm(conversationId: String): ShortTermMemory? {
        return shortTermMemory[conversationId]
    }

    // Working memory
    fun setWorkingMemory(taskId: String, memory: WorkingMemory) {
        workingMemory[taskId] = memory
    }

    fun getWorkingMemory(taskId: String): WorkingMemory? {
        return workingMemory[taskId]
    }

    fun clearWorkingMemory(taskId: String) {
        workingMemory.remove(taskId)
    }

    // Long-term semantic memory
    fun storeLongTerm(memory: LongTermMemory) {
        longTermMemory[memory.id] = memory
    }

    fun getLongTerm(id: String): LongTermMemory? {
        val memory = longTermMemory[id]
        return memory?.copy(lastAccessed = System.currentTimeMillis())
    }

    fun searchLongTerm(query: String, limit: Int = 10): List<LongTermMemory> {
        // Would use embeddings for semantic search
        return longTermMemory.values.take(limit).toList()
    }

    // Episodic memory
    fun storeEpisode(episode: EpisodicMemory) {
        episodicMemory[episode.id] = episode
    }

    fun getEpisodes(limit: Int = 20): List<EpisodicMemory> {
        return episodicMemory.values.sortedByDescending { it.timestamp }.take(limit).toList()
    }

    fun getSuccessfulEpisodes(): List<EpisodicMemory> {
        return episodicMemory.values.filter { it.success }.toList()
    }

    // Skill memory
    fun storeSkillMemory(skill: SkillMemory) {
        skillMemory[skill.skillName] = skill
    }

    fun getSkillMemory(skillName: String): SkillMemory? {
        return skillMemory[skillName]
    }

    fun updateSkillUsage(skillName: String, success: Boolean) {
        val current = skillMemory[skillName]
        if (current != null) {
            val newCount = current.usageCount + 1
            val newRate = if (success) {
                (current.successRate * (newCount - 1) + 1.0f) / newCount
            } else {
                (current.successRate * (newCount - 1)) / newCount
            }
            skillMemory[skillName] = current.copy(
                usageCount = newCount,
                successRate = newRate,
                lastUsed = System.currentTimeMillis()
            )
        }
    }

    companion object {
        @Volatile private var instance: MemoryEngine? = null
        fun getInstance(): MemoryEngine {
            return instance ?: synchronized(this) {
                instance ?: MemoryEngine().also { instance = it }
            }
        }
    }
}