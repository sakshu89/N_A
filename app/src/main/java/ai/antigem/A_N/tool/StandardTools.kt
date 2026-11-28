package ai.antigem.A_N.tool

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import ai.antigem.A_N.service.ANAccessibilityService
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Standard tool implementations for A_N.
 * These are registered with the Tool Registry.
 */
class StandardTools(
    private val context: Context,
    private val toolRegistry: ToolRegistry
) {

    init {
        registerStandardTools()
    }

    private fun registerStandardTools() {
        toolRegistry.registerTool(ToolDefinition(
            name = "open_app",
            description = "Open an Android application by package name",
            parameters = mapOf(
                "packageName" to ToolParameter("string", "The package name of the app to open", required = true)
            ),
            permissions = listOf(),
            riskLevel = RiskLevel.SAFE,
            executionHandler = { args -> openApp(args["packageName"] as String) },
            resultFormat = "boolean"
        ))

        toolRegistry.registerTool(ToolDefinition(
            name = "close_app",
            description = "Close an Android application by package name",
            parameters = mapOf(
                "packageName" to ToolParameter("string", "The package name of the app to close", required = true)
            ),
            permissions = listOf(),
            riskLevel = RiskLevel.SAFE,
            executionHandler = { args -> closeApp(args["packageName"] as String) },
            resultFormat = "boolean"
        ))

        toolRegistry.registerTool(ToolDefinition(
            name = "take_screenshot",
            description = "Take a screenshot of the current screen",
            parameters = mapOf(),
            permissions = listOf(),
            riskLevel = RiskLevel.SAFE,
            executionHandler = { args -> takeScreenshot() },
            resultFormat = "string" // Returns file path
        ))

        toolRegistry.registerTool(ToolDefinition(
            name = "read_screen",
            description = "Read the current screen content as text",
            parameters = mapOf(),
            permissions = listOf(),
            riskLevel = RiskLevel.SAFE,
            executionHandler = { args -> readScreen() },
            resultFormat = "string"
        ))

        toolRegistry.registerTool(ToolDefinition(
            name = "type_text",
            description = "Type text into the currently focused field",
            parameters = mapOf(
                "text" to ToolParameter("string", "Text to type", required = true)
            ),
            permissions = listOf(),
            riskLevel = RiskLevel.MEDIUM,
            executionHandler = { args -> typeText(args["text"] as String) },
            resultFormat = "boolean"
        ))

        toolRegistry.registerTool(ToolDefinition(
            name = "click",
            description = "Click at screen coordinates",
            parameters = mapOf(
                "x" to ToolParameter("number", "X coordinate", required = true),
                "y" to ToolParameter("number", "Y coordinate", required = true)
            ),
            permissions = listOf(),
            riskLevel = RiskLevel.MEDIUM,
            executionHandler = { args ->
                click(args["x"] as Double, args["y"] as Double)
            },
            resultFormat = "boolean"
        ))

        toolRegistry.registerTool(ToolDefinition(
            name = "swipe",
            description = "Swipe from one point to another",
            parameters = mapOf(
                "x1" to ToolParameter("number", "Start X", required = true),
                "y1" to ToolParameter("number", "Start Y", required = true),
                "x2" to ToolParameter("number", "End X", required = true),
                "y2" to ToolParameter("number", "End Y", required = true)
            ),
            permissions = listOf(),
            riskLevel = RiskLevel.MEDIUM,
            executionHandler = { args ->
                swipe(
                    args["x1"] as Double, args["y1"] as Double,
                    args["x2"] as Double, args["y2"] as Double
                )
            },
            resultFormat = "boolean"
        ))

        toolRegistry.registerTool(ToolDefinition(
            name = "scroll",
            description = "Scroll the screen",
            parameters = mapOf(
                "direction" to ToolParameter("string", "scroll direction (up/down/left/right)", required = true)
            ),
            permissions = listOf(),
            riskLevel = RiskLevel.SAFE,
            executionHandler = { args -> scroll(args["direction"] as String) },
            resultFormat = "boolean"
        ))

        toolRegistry.registerTool(ToolDefinition(
            name = "search_web",
            description = "Search the web using the default browser",
            parameters = mapOf(
                "query" to ToolParameter("string", "Search query", required = true)
            ),
            permissions = listOf("android.permission.INTERNET"),
            riskLevel = RiskLevel.SAFE,
            executionHandler = { args -> searchWeb(args["query"] as String) },
            resultFormat = "string"
        ))

        toolRegistry.registerTool(ToolDefinition(
            name = "open_url",
            description = "Open a URL in the default browser",
            parameters = mapOf(
                "url" to ToolParameter("string", "URL to open", required = true)
            ),
            permissions = listOf("android.permission.INTERNET"),
            riskLevel = RiskLevel.SAFE,
            executionHandler = { args -> openUrl(args["url"] as String) },
            resultFormat = "boolean"
        ))

        toolRegistry.registerTool(ToolDefinition(
            name = "read_file",
            description = "Read contents of a file",
            parameters = mapOf(
                "path" to ToolParameter("string", "File path", required = true)
            ),
            permissions = listOf("android.permission.READ_EXTERNAL_STORAGE"),
            riskLevel = RiskLevel.LOW,
            executionHandler = { args -> readFile(args["path"] as String) },
            resultFormat = "string"
        ))

        toolRegistry.registerTool(ToolDefinition(
            name = "create_file",
            description = "Create a new file with content",
            parameters = mapOf(
                "path" to ToolParameter("string", "File path", required = true),
                "content" to ToolParameter("string", "File content", required = true)
            ),
            permissions = listOf("android.permission.WRITE_EXTERNAL_STORAGE"),
            riskLevel = RiskLevel.LOW,
            executionHandler = { args ->
                createFile(args["path"] as String, args["content"] as String)
            },
            resultFormat = "boolean"
        ))

        toolRegistry.registerTool(ToolDefinition(
            name = "delete_file",
            description = "Delete a file",
            parameters = mapOf(
                "path" to ToolParameter("string", "File path", required = true)
            ),
            permissions = listOf("android.permission.WRITE_EXTERNAL_STORAGE"),
            riskLevel = RiskLevel.HIGH,
            executionHandler = { args -> deleteFile(args["path"] as String) },
            resultFormat = "boolean"
        ))

        toolRegistry.registerTool(ToolDefinition(
            name = "find_text",
            description = "Find text on screen",
            parameters = mapOf(
                "text" to ToolParameter("string", "Text to find", required = true)
            ),
            permissions = listOf(),
            riskLevel = RiskLevel.SAFE,
            executionHandler = { args -> findText(args["text"] as String) },
            resultFormat = "string" // Returns coordinates
        ))
    }

    // Tool implementations
    private fun openApp(packageName: String): ToolResult {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                context.startActivity(intent)
                ToolResult(true, true, null, 0)
            } else {
                ToolResult(false, null, "App not found: $packageName", 0)
            }
        } catch (e: Exception) {
            ToolResult(false, null, e.message, 0)
        }
    }

    private fun closeApp(packageName: String): ToolResult {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            am.killBackgroundProcesses(packageName)
            ToolResult(true, true, null, 0)
        } catch (e: Exception) {
            ToolResult(false, null, e.message, 0)
        }
    }

    private fun takeScreenshot(): ToolResult {
        val service = ANAccessibilityService.instance
            ?: return ToolResult(
                false, null,
                "Device control is off. Enable A_N in Android Settings > Accessibility, then retry.",
                0
            )
        val bitmap = service.captureScreenshot()
            ?: return ToolResult(
                false, null,
                "Screenshot failed. Device control must be enabled (Android 11 or newer).",
                0
            )
        return try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "screenshots")
                .apply { mkdirs() }
            val file = File(dir, "screenshot_$timestamp.png")
            java.io.FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            ToolResult(true, file.absolutePath, null, 0)
        } catch (e: Exception) {
            ToolResult(false, null, e.message, 0)
        }
    }

    private fun readScreen(): ToolResult {
        val service = ANAccessibilityService.instance
            ?: return ToolResult(
                false, null,
                "Device control is off. Enable A_N in Android Settings > Accessibility, then retry.",
                0
            )
        val text = service.readScreenText()
        return if (text.isBlank()) {
            ToolResult(false, null, "The current screen has no readable text.", 0)
        } else {
            ToolResult(true, text, null, 0)
        }
    }

    private fun typeText(text: String): ToolResult {
        val service = ANAccessibilityService.instance
            ?: return ToolResult(false, null, "Device control is off. Enable it in Accessibility settings.", 0)
        return if (service.setText(text)) {
            ToolResult(true, true, null, 0)
        } else {
            ToolResult(false, null, "No text field is focused on the screen.", 0)
        }
    }

    private fun click(x: Double, y: Double): ToolResult {
        val service = ANAccessibilityService.instance
            ?: return ToolResult(false, null, "Device control is off. Enable it in Accessibility settings.", 0)
        return if (service.click(x.toFloat(), y.toFloat())) {
            ToolResult(true, true, null, 0)
        } else {
            ToolResult(false, null, "The tap could not be dispatched.", 0)
        }
    }

    private fun swipe(x1: Double, y1: Double, x2: Double, y2: Double): ToolResult {
        val service = ANAccessibilityService.instance
            ?: return ToolResult(false, null, "Device control is off. Enable it in Accessibility settings.", 0)
        return if (service.swipe(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat())) {
            ToolResult(true, true, null, 0)
        } else {
            ToolResult(false, null, "The swipe could not be dispatched.", 0)
        }
    }

    private fun scroll(direction: String): ToolResult {
        val metrics = context.resources.displayMetrics
        val cx = metrics.widthPixels / 2f
        val upper = metrics.heightPixels * 0.35f
        val lower = metrics.heightPixels * 0.75f
        return when (direction.lowercase()) {
            "down" -> swipe(cx.toDouble(), lower.toDouble(), cx.toDouble(), upper.toDouble())
            "up" -> swipe(cx.toDouble(), upper.toDouble(), cx.toDouble(), lower.toDouble())
            else -> ToolResult(false, null, "Use up or down for scrolling.", 0)
        }
    }

    private fun searchWeb(query: String): ToolResult {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$query"))
            context.startActivity(intent)
            ToolResult(true, true, null, 0)
        } catch (e: Exception) {
            ToolResult(false, null, e.message, 0)
        }
    }

    private fun openUrl(url: String): ToolResult {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
            ToolResult(true, true, null, 0)
        } catch (e: Exception) {
            ToolResult(false, null, e.message, 0)
        }
    }

    private fun readFile(path: String): ToolResult {
        return try {
            val file = File(path)
            if (file.exists()) {
                ToolResult(true, file.readText(), null, 0)
            } else {
                ToolResult(false, null, "File not found: $path", 0)
            }
        } catch (e: Exception) {
            ToolResult(false, null, e.message, 0)
        }
    }

    private fun createFile(path: String, content: String): ToolResult {
        return try {
            val file = File(path)
            file.parentFile.mkdirs()
            file.writeText(content)
            ToolResult(true, true, null, 0)
        } catch (e: Exception) {
            ToolResult(false, null, e.message, 0)
        }
    }

    private fun deleteFile(path: String): ToolResult {
        return try {
            val file = File(path)
            if (file.delete()) {
                ToolResult(true, true, null, 0)
            } else {
                ToolResult(false, null, "Failed to delete: $path", 0)
            }
        } catch (e: Exception) {
            ToolResult(false, null, e.message, 0)
        }
    }

    private fun findText(text: String): ToolResult {
        val service = ANAccessibilityService.instance
            ?: return ToolResult(false, null, "Device control is off. Enable it in Accessibility settings.", 0)
        val found = service.findText(text)
        return if (found != null) {
            ToolResult(true, found, null, 0)
        } else {
            ToolResult(false, null, "\"$text\" is not visible on the screen.", 0)
        }
    }
}