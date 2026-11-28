package ai.antigem.A_N.needle

import ai.antigem.A_N.tool.ToolRegistry
import ai.antigem.A_N.tool.ToolResult

/**
 * Needle - the action/tool specialist.
 * Architecture: Brain -> Structured action -> Needle -> Tool Registry -> Android -> Result -> Brain
 * Needle should NOT perform main long-form reasoning - it executes actions.
 */
class Needle(private val toolRegistry: ToolRegistry) {

    /**
     * Execute a structured action from the Brain.
     */
    fun executeAction(actionName: String, parameters: Map<String, Any>): ToolResult {
        return toolRegistry.executeTool(actionName, parameters)
    }

    /**
     * Execute a sequence of actions with error recovery.
     */
    fun executeActionSequence(actions: List<ActionStep>): ActionSequenceResult {
        val results = mutableListOf<ToolResult>()
        for (action in actions) {
            val result = toolRegistry.executeTool(action.toolName, action.parameters)
            results.add(result)
            if (!result.success && action.critical) {
                return ActionSequenceResult(
                    success = false,
                    results = results,
                    failedAt = action.stepNumber,
                    error = result.error
                )
            }
        }
        return ActionSequenceResult(
            success = true,
            results = results,
            failedAt = null,
            error = null
        )
    }

    /**
     * Get available actions (tools) that Needle can execute.
     */
    fun getAvailableActions(): List<String> {
        return toolRegistry.getAllTools().map { it.name }
    }
}

data class ActionStep(
    val stepNumber: Int,
    val toolName: String,
    val parameters: Map<String, Any>,
    val critical: Boolean = false,
    val retryCount: Int = 0,
    val maxRetries: Int = 3
)

data class ActionSequenceResult(
    val success: Boolean,
    val results: List<ToolResult>,
    val failedAt: Int?,
    val error: String?
)