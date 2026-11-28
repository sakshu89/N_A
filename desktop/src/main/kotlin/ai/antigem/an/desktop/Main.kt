package ai.antigem.an.desktop

import java.awt.BorderLayout
import java.awt.Color
import java.awt.Component
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JButton
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTextField
import javax.swing.SwingConstants
import javax.swing.SwingUtilities
import javax.swing.UIManager
import javax.swing.border.EmptyBorder

private val BG = Color(0x000000)
private val SURFACE = Color(0x121212)
private val ELEVATED = Color(0x1E1E1E)
private val PURPLE = Color(0x6C5ECF)
private val CYAN = Color(0x00D4FF)
private val GREEN = Color(0x00FF88)
private val TEXT = Color(0xFFFFFF)
private val MUTED = Color(0xB0B0B0)
private val BORDER = Color(0x2A2A2A)

fun main() {
    try {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())
    } catch (_: Exception) {
        // Fall back to the default look and feel.
    }
    SwingUtilities.invokeLater { MainWindow().isVisible = true }
}

class MainWindow : JFrame("A_N — Local AI Engine") {

    private val engine = LocalEngine()
    private val chatPanel = JPanel()
    private val scrollPane: JScrollPane
    private val input = JTextField()
    private val statusLabel = JLabel("Local • No cloud • Offline")

    init {
        defaultCloseOperation = EXIT_ON_CLOSE
        minimumSize = Dimension(900, 600)
        size = Dimension(1100, 720)
        contentPane.background = BG
        layout = BorderLayout()

        chatPanel.layout = BoxLayout(chatPanel, BoxLayout.Y_AXIS)
        chatPanel.background = BG
        chatPanel.border = EmptyBorder(12, 12, 12, 12)

        scrollPane = JScrollPane(chatPanel).apply {
            border = BorderFactory.createEmptyBorder()
            verticalScrollBar.unitIncrement = 16
            viewport.background = BG
            background = BG
        }

        add(buildHeader(), BorderLayout.NORTH)
        add(buildSidebar(), BorderLayout.WEST)
        add(buildCenter(), BorderLayout.CENTER)
        add(buildRightPanel(), BorderLayout.EAST)
        add(buildStatusBar(), BorderLayout.SOUTH)

        addMessage(
            "Welcome to A_N desktop.\n\n" +
                "This is the local desktop shell. Type 'help' to see what works here.\n" +
                "Android-only capabilities (screen control, app automation) are not available on desktop.",
            fromUser = false
        )
    }

    private fun buildHeader(): JPanel = JPanel(BorderLayout()).apply {
        background = SURFACE
        border = EmptyBorder(14, 18, 14, 18)

        val title = JLabel("A_N").apply {
            foreground = TEXT
            font = Font("SansSerif", Font.BOLD, 22)
        }
        val subtitle = JLabel("Local AI Engine • Desktop").apply {
            foreground = MUTED
            font = Font("SansSerif", Font.PLAIN, 12)
        }
        val left = JPanel().apply {
            isOpaque = false
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            add(title)
            add(subtitle)
        }
        val right = JPanel(FlowLayout(FlowLayout.RIGHT, 10, 0)).apply {
            isOpaque = false
            add(pill("Offline ready", GREEN))
            add(pill("v1.0.0", CYAN))
        }

        add(left, BorderLayout.WEST)
        add(right, BorderLayout.EAST)
    }

    private fun pill(text: String, color: Color): JLabel = JLabel("  $text  ").apply {
        foreground = color
        font = Font("SansSerif", Font.PLAIN, 11)
        border = BorderFactory.createLineBorder(color.darker(), 1)
    }

    private fun buildSidebar(): JPanel = JPanel().apply {
        background = SURFACE
        preferredSize = Dimension(180, 0)
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        border = EmptyBorder(12, 10, 12, 10)

        val actions: List<Pair<String, () -> Unit>> = listOf(
            "Chat" to { input.requestFocus(); Unit },
            "System" to { showInfo(systemText()) },
            "Commands" to { showInfo(helpText()) },
            "About" to { showInfo(aboutText()) }
        )
        actions.forEach { (label, action) ->
            add(navButton(label, action))
            add(Box.createVerticalStrut(6))
        }
    }

    private fun navButton(label: String, action: () -> Unit): JButton = JButton(label).apply {
        alignmentX = Component.LEFT_ALIGNMENT
        maximumSize = Dimension(Int.MAX_VALUE, 38)
        horizontalAlignment = SwingConstants.LEFT
        background = ELEVATED
        foreground = TEXT
        isOpaque = true
        isFocusPainted = false
        border = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            EmptyBorder(8, 12, 8, 12)
        )
        addActionListener { action() }
    }

    private fun buildCenter(): JPanel = JPanel(BorderLayout()).apply {
        background = BG
        border = EmptyBorder(12, 12, 12, 12)
        add(scrollPane, BorderLayout.CENTER)
        add(buildInputBar(), BorderLayout.SOUTH)
    }

    private fun buildInputBar(): JPanel = JPanel(BorderLayout(8, 0)).apply {
        background = BG
        border = EmptyBorder(10, 0, 0, 0)

        input.apply {
            background = ELEVATED
            foreground = TEXT
            caretColor = TEXT
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                EmptyBorder(10, 12, 10, 12)
            )
            font = Font("SansSerif", Font.PLAIN, 14)
            addActionListener { send() }
        }

        val send = JButton("Send").apply {
            background = PURPLE
            foreground = TEXT
            isOpaque = true
            isFocusPainted = false
            border = EmptyBorder(10, 18, 10, 18)
            addActionListener { send() }
        }

        add(input, BorderLayout.CENTER)
        add(send, BorderLayout.EAST)
    }

    private fun buildRightPanel(): JPanel = JPanel().apply {
        background = SURFACE
        preferredSize = Dimension(260, 0)
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        border = EmptyBorder(12, 12, 12, 12)

        add(sectionTitle("System"))
        add(infoLine("OS", System.getProperty("os.name")))
        add(infoLine("Arch", System.getProperty("os.arch")))
        add(infoLine("Cores", Runtime.getRuntime().availableProcessors().toString()))
        add(infoLine("Max RAM", "${Runtime.getRuntime().maxMemory() / (1024 * 1024)} MB"))

        add(Box.createVerticalStrut(14))
        add(sectionTitle("Commands"))
        add(infoLine("help", "list commands"))
        add(infoLine("system", "runtime details"))
        add(infoLine("models", "model registry"))
        add(infoLine("tools", "tool registry"))

        add(Box.createVerticalStrut(14))
        add(sectionTitle("Note"))
        add(wrapped("Model inference and Android automation are not bundled in the desktop build."))
        add(Box.createVerticalGlue())
    }

    private fun sectionTitle(text: String): JLabel = JLabel(text).apply {
        foreground = TEXT
        font = Font("SansSerif", Font.BOLD, 14)
        alignmentX = Component.LEFT_ALIGNMENT
        border = EmptyBorder(0, 0, 8, 0)
    }

    private fun infoLine(label: String, value: String): JPanel = JPanel(BorderLayout()).apply {
        isOpaque = false
        alignmentX = Component.LEFT_ALIGNMENT
        maximumSize = Dimension(Int.MAX_VALUE, 24)
        val name = JLabel(label).apply {
            foreground = MUTED
            font = Font("SansSerif", Font.PLAIN, 12)
        }
        val content = JLabel(value).apply {
            foreground = TEXT
            font = Font("SansSerif", Font.PLAIN, 12)
        }
        add(name, BorderLayout.WEST)
        add(content, BorderLayout.EAST)
    }

    private fun wrapped(text: String): JLabel =
        JLabel("<html><div style='width:210px'>${escapeHtml(text)}</div></html>").apply {
            foreground = MUTED
            font = Font("SansSerif", Font.PLAIN, 12)
            alignmentX = Component.LEFT_ALIGNMENT
        }

    private fun buildStatusBar(): JPanel = JPanel(BorderLayout()).apply {
        background = SURFACE
        border = EmptyBorder(8, 16, 8, 16)

        statusLabel.foreground = GREEN
        statusLabel.font = Font("SansSerif", Font.PLAIN, 11)
        add(statusLabel, BorderLayout.WEST)

        val right = JLabel("A_N desktop • artifacts: apk / exe / deb").apply {
            foreground = MUTED
            font = Font("SansSerif", Font.PLAIN, 11)
        }
        add(right, BorderLayout.EAST)
    }

    private fun send() {
        val text = input.text.trim()
        if (text.isEmpty()) return
        input.text = ""
        addMessage(text, fromUser = true)
        statusLabel.text = "Thinking…"
        Thread {
            val reply = engine.respond(text)
            SwingUtilities.invokeLater {
                addMessage(reply, fromUser = false)
                statusLabel.text = "Local • No cloud • Offline"
            }
        }.start()
    }

    private fun addMessage(text: String, fromUser: Boolean) {
        val bubble = JPanel(BorderLayout()).apply {
            background = if (fromUser) PURPLE else ELEVATED
            border = EmptyBorder(10, 14, 10, 14)
            val label = JLabel(
                "<html><div style='width:460px'>${escapeHtml(text).replace("\n", "<br>")}</div></html>"
            ).apply {
                foreground = TEXT
                font = Font("SansSerif", Font.PLAIN, 13)
            }
            add(label, BorderLayout.CENTER)
        }
        val row = JPanel(FlowLayout(if (fromUser) FlowLayout.RIGHT else FlowLayout.LEFT, 8, 4)).apply {
            isOpaque = false
            add(bubble)
        }
        chatPanel.add(row)
        chatPanel.revalidate()
        chatPanel.repaint()
        SwingUtilities.invokeLater {
            val bar = scrollPane.verticalScrollBar
            bar.value = bar.maximum
        }
    }

    private fun showInfo(text: String) {
        JOptionPane.showMessageDialog(this, text, "A_N", JOptionPane.INFORMATION_MESSAGE)
    }

    private fun systemText(): String = buildString {
        appendLine("A_N desktop 1.0.0")
        appendLine()
        appendLine("OS: ${System.getProperty("os.name")} ${System.getProperty("os.version")}")
        appendLine("Arch: ${System.getProperty("os.arch")}")
        appendLine("Java: ${System.getProperty("java.version")}")
        appendLine("Cores: ${Runtime.getRuntime().availableProcessors()}")
        appendLine("Max RAM: ${Runtime.getRuntime().maxMemory() / (1024 * 1024)} MB")
    }

    private fun helpText(): String = """
        Available desktop commands:
          help      show this list
          system    runtime and hardware details
          models    model registry names
          tools     tool registry names
          version   app version
          echo X    repeat X

        Free-form inference and Android automation require a model runtime
        and are not bundled in this desktop build.
    """.trimIndent()

    private fun aboutText(): String = """
        A_N — Local AI Engine
        Version 1.0.0 (desktop)

        Cross-platform artifacts:
          Android  .apk
          Windows  .exe
          Linux    .deb

        The desktop build is a local shell. Android-specific systems
        (screen control, app automation, accessibility) run only in the APK.
    """.trimIndent()

    private fun escapeHtml(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}

class LocalEngine {

    fun respond(input: String): String {
        val t = input.trim()
        return when {
            t.equals("help", true) -> help()
            t.equals("system", true) || t.equals("info", true) -> system()
            t.equals("version", true) -> "A_N 1.0.0 (desktop)"
            t.equals("models", true) -> models()
            t.equals("tools", true) -> tools()
            t.startsWith("echo ", true) -> t.substring(5)
            t.contains("hello", true) || t.contains("hi", true) ->
                "Hello. I'm the A_N desktop shell. Type 'help' for commands."
            else -> "Received: \"$t\"\n\n" +
                "This desktop build runs in local command mode. " +
                "Type 'help' to see what is available. " +
                "Free-form inference needs a model runtime that is not bundled here."
        }
    }

    private fun help(): String = """
        Commands:
          help      show this list
          system    runtime and hardware details
          models    model registry names
          tools     tool registry names
          version   app version
          echo X    repeat X
    """.trimIndent()

    private fun system(): String = buildString {
        appendLine("OS: ${System.getProperty("os.name")} ${System.getProperty("os.version")}")
        appendLine("Arch: ${System.getProperty("os.arch")}")
        appendLine("Java: ${System.getProperty("java.version")}")
        appendLine("Cores: ${Runtime.getRuntime().availableProcessors()}")
        appendLine("Max RAM: ${Runtime.getRuntime().maxMemory() / (1024 * 1024)} MB")
    }.trimEnd()

    private fun models(): String = """
        Model registry (names only; files are not bundled):
          qwen-2.5-0.5b-instruct   BRAIN
          smolvlm-256m             VISION
          tesseract-edge           OCR
          whisper-tiny             STT
          kokoro-82m               TTS
          all-minilm-l6-v2         EMBEDDINGS
    """.trimIndent()

    private fun tools(): String = """
        Tool registry:
          open_app, close_app, take_screenshot, read_screen, type_text,
          click, swipe, scroll, search_web, open_url, read_file,
          create_file, delete_file, find_text

        Note: Android-only tools are unavailable on desktop.
    """.trimIndent()
}
