package ai.antigem.A_N.tool

/**
 * Universal dynamic Tool Registry.
 * Each tool exposes name, description, parameters, permissions, risk level,
 * execution handler, and result format.
 * The Brain dynamically discovers available tools.
 */
data class ToolDefinition(
    val name: String,
    val description: String,
    val parameters: Map<String, ToolParameter>,
    val permissions: List<String>,
    val riskLevel: RiskLevel,
    val executionHandler: ToolHandler,
    val resultFormat: String
)

data class ToolParameter(
    val type: String, // "string", "number", "boolean", "array", "object"
    val description: String,
    val required: Boolean = false,
    val defaultValue: Any? = null,
    val enumValues: List<String>? = null
)

enum class RiskLevel {
    SAFE,        // Automatically installable
    LOW,         // May require notification
    MEDIUM,      // Requires user approval
    HIGH,        // Requires explicit user approval + audit log
    CRITICAL     // Emergency stop required, never auto-approved
}

typealias ToolHandler = (Map<String, Any>) -> ToolResult

data class ToolResult(
    val success: Boolean,
    val data: Any?,
    val error: String?,
    val executionTimeMs: Long
)

/**
 * Tool Registry - manages registration, discovery, and execution of tools.
 */
class ToolRegistry {

    private val tools = mutableMapOf<String, ToolDefinition>()
    private val executionHistory = mutableListOf<ToolExecutionRecord>()

    fun registerTool(definition: ToolDefinition) {
        tools[definition.name] = definition
    }

    fun unregisterTool(name: String) {
        tools.remove(name)
    }

    fun getTool(name: String): ToolDefinition? {
        return tools[name]
    }

    fun getAllTools(): List<ToolDefinition> {
        return tools.values.toList()
    }

    fun getToolsByRiskLevel(riskLevel: RiskLevel): List<ToolDefinition> {
        return tools.values.filter { it.riskLevel == riskLevel }.toList()
    }

    fun executeTool(name: String, arguments: Map<String, Any>): ToolResult {
        val startTime = System.currentTimeMillis()
        val tool = tools[name] ?: return ToolResult(
            success = false,
            data = null,
            error = "Tool not found: $name",
            executionTimeMs = 0
        )

        // Validate required parameters
        for ((paramName, paramDef) in tool.parameters) {
            if (paramDef.required && !arguments.containsKey(paramName)) {
                return ToolResult(
                    success = false,
                    data = null,
                    error = "Missing required parameter: $paramName",
                    executionTimeMs = System.currentTimeMillis() - startTime
                )
            }
        }

        val result = tool.executionHandler(arguments)
        val record = ToolExecutionRecord(
            toolName = name,
            arguments = arguments,
            result = result,
            timestamp = System.currentTimeMillis()
        )
        executionHistory.add(record)
        return result
    }

    fun getExecutionHistory(): List<ToolExecutionRecord> {
        return executionHistory.toList()
    }
}

data class ToolExecutionRecord(
    val toolName: String,
    val arguments: Map<String, Any>,
    val result: ToolResult,
    val timestamp: Long
)