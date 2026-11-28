package ai.antigem.A_N.brain

import ai.antigem.A_N.model.ModelManager
import ai.antigem.A_N.provider.AIProvider
import ai.antigem.A_N.provider.GenerationOptions
import ai.antigem.A_N.provider.GenerationResult
import ai.antigem.A_N.provider.LocalProvider
import ai.antigem.A_N.tool.ToolRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Main Brain - the central reasoning engine.
 * Responsibilities:
 *   Understand request -> Determine intent -> Check capabilities ->
 *   Select model -> Plan -> Select tools -> Execute -> Observe ->
 *   Reason again -> Recover from failure -> Complete task
 *
 * Does NOT perform every specialized task - delegates to specialists.
 */
class Brain(
    private val modelManager: ModelManager,
    private val toolRegistry: ToolRegistry,
    private val aiProvider: AIProvider
) {

    private val currentTask = MutableStateFlow<TaskState?>(null)
    val taskState: StateFlow<TaskState?> = currentTask

    private val conversationHistory = mutableListOf<Message>()

    /**
     * Process a user request through the full reasoning loop.
     */
    suspend fun processRequest(userInput: String): String {
        currentTask.value = TaskState(
            status = TaskStatus.UNDERSTANDING,
            input = userInput,
            startTime = System.currentTimeMillis()
        )

        try {
            // Step 1: Understand request
            val intent = determineIntent(userInput)
            currentTask.value = currentTask.value?.copy(status = TaskStatus.PLANNING, intent = intent)

            // Step 2: Check available capabilities
            val availableTools = toolRegistry.getAllTools()
            val availableModels = modelManager.getModelsForTask(ai.antigem.A_N.model.ModelTask.BRAIN)

            // Step 3: Select model
            val selectedModel = selectModel(intent, availableModels)
            currentTask.value = currentTask.value?.copy(
                status = TaskStatus.SELECTING_TOOLS,
                selectedModel = selectedModel
            )

            // Step 4: Plan
            val plan = createPlan(userInput, intent, availableTools)
            currentTask.value = currentTask.value?.copy(status = TaskStatus.EXECUTING, plan = plan)

            // Step 5: Execute plan
            val result = executePlan(plan, userInput)

            // Step 6: Observe and reason again
            val finalResult = observeAndReason(result, userInput)

            currentTask.value = currentTask.value?.copy(
                status = TaskStatus.COMPLETED,
                output = finalResult
            )

            // Store in conversation history
            conversationHistory.add(Message(role = "user", content = userInput))
            conversationHistory.add(Message(role = "assistant", content = finalResult))

            return finalResult

        } catch (e: Exception) {
            currentTask.value = currentTask.value?.copy(
                status = TaskStatus.FAILED,
                error = e.message
            )
            return "Error: ${e.message}"
        }
    }

    private fun determineIntent(input: String): String {
        // Simple intent classification - would use a specialist model
        return when {
            input.contains("open") || input.contains("launch") -> "open_app"
            input.contains("search") -> "web_search"
            input.contains("write") || input.contains("create") -> "file_create"
            input.contains("read") -> "file_read"
            input.contains("screenshot") -> "take_screenshot"
            input.contains("click") -> "click"
            else -> "conversation"
        }
    }

    private fun selectModel(intent: String, availableModels: List<ai.antigem.A_N.model.ModelMetadata>): String {
        // Route to appropriate model based on intent
        return availableModels.firstOrNull()?.id ?: "qwen-2.5-0.5b-instruct"
    }

    private fun createPlan(input: String, intent: String, tools: List<ai.antigem.A_N.tool.ToolDefinition>): Plan {
        return Plan(
            steps = listOf(
                PlanStep(stepId = 1, action = "understand", description = "Understand user request"),
                PlanStep(stepId = 2, action = intent, description = "Execute $intent"),
                PlanStep(stepId = 3, action = "respond", description = "Generate response")
            )
        )
    }

    private suspend fun executePlan(plan: Plan, input: String): String {
        var result = ""
        for (step in plan.steps) {
            currentTask.value = currentTask.value?.copy(currentStep = step.stepId)
            when (step.action) {
                "understand" -> result = "Understood: $input"
                "open_app" -> {
                    val toolResult = toolRegistry.executeTool("open_app", mapOf("packageName" to input))
                    result = if (toolResult.success) "App opened successfully" else "Failed to open app: ${toolResult.error}"
                }
                else -> result = "Processed: $input"
            }
        }
        return result
    }

    private suspend fun observeAndReason(result: String, input: String): String {
        // Check if result is satisfactory, if not retry with alternative approach
        return result
    }

    /**
     * Cancel current task.
     */
    fun cancelCurrentTask() {
        currentTask.value = currentTask.value?.copy(status = TaskStatus.CANCELLED)
    }

    companion object {
        @Volatile private var instance: Brain? = null
        fun getInstance(
            modelManager: ModelManager,
            toolRegistry: ToolRegistry,
            aiProvider: AIProvider
        ): Brain {
            return instance ?: synchronized(this) {
                instance ?: Brain(modelManager, toolRegistry, aiProvider).also { instance = it }
            }
        }
    }
}

data class Message(val role: String, val content: String)

enum class TaskStatus {
    UNDERSTANDING,
    PLANNING,
    SELECTING_TOOLS,
    EXECUTING,
    OBSERVING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class TaskState(
    val status: TaskStatus,
    val input: String,
    val startTime: Long,
    val intent: String? = null,
    val selectedModel: String? = null,
    val plan: Plan? = null,
    val currentStep: Int = 0,
    val output: String? = null,
    val error: String? = null
)

data class Plan(val steps: List<PlanStep>)

data class PlanStep(
    val stepId: Int,
    val action: String,
    val description: String
)