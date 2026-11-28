package ai.antigem.an.desktop

import java.awt.BorderLayout
import java.awt.CardLayout
import java.awt.Color
import java.awt.Component
import java.awt.Cursor
import java.awt.Desktop
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.GridLayout
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JButton
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTextField
import javax.swing.JTextPane
import javax.swing.SwingConstants
import javax.swing.SwingUtilities
import javax.swing.UIManager
import javax.swing.border.EmptyBorder
import javax.swing.text.SimpleAttributeSet
import javax.swing.text.StyleConstants
import javax.swing.text.StyledDocument
import org.json.JSONObject

private val BG = Color(0x000000)
private val SURFACE = Color(0x121212)
private val ELEVATED = Color(0x1B1B1B)
private val BORDER = Color(0x2C2C2C)
private val PURPLE = Color(0x6C5ECF)
private val CYAN = Color(0x00D4FF)
private val GREEN = Color(0x00FF88)
private val YELLOW = Color(0xE8C547)
private val RED = Color(0xFF7A7A)
private val TEXT = Color(0xF2F2F2)
private val MUTED = Color(0x9E9E9E)
private val DIM = Color(0x6E6E6E)

fun main() {
    try {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())
    } catch (_: Exception) {
    }
    SwingUtilities.invokeLater { MainWindow().isVisible = true }
}

class MainWindow : JFrame("A_N — Local AI") {

    private val runtime = LocalAiRuntime()
    private val avatar = DesktopAvatar()
    private var extremeMode = false
    private val cards = CardLayout()
    private val content = JPanel(cards)
    private val navButtons = mutableMapOf<String, JButton>()

    private val chatDocument: StyledDocument
    private val chatPane = JTextPane()
    private val chatScroll: JScrollPane
    private val input = JTextField()
    private val sendButton = JButton("Send")
    private val stopButton = JButton("Stop")
    private val chatStatus = JLabel("")

    private val runtimePill = JLabel("  checking…  ")
    private val homeStatusTitle = JLabel("Checking for a local AI runtime…")
    private val homeStatusBody = JLabel("<html><div style='width:460px'>A_N uses a model server on this machine. Nothing leaves your computer.</div></html>")
    private val homeInstall = JButton("Set up AI")

    private val modelCombo = JComboBox<String>()
    private val modelsStatus = JLabel("Not checked yet.")
    private val modelsList = JLabel("")
    private val installHint = JLabel("")

    private var selectedModel: String? = null
    private var generating = false
    private var stopRequested = false
    private var lastStatus: RuntimeStatus? = null

    private val history = mutableListOf<Pair<String, String>>()

    init {
        defaultCloseOperation = EXIT_ON_CLOSE
        minimumSize = Dimension(760, 620)
        size = Dimension(980, 780)
        contentPane.background = BG
        layout = BorderLayout()

        chatPane.isEditable = false
        chatPane.background = SURFACE
        chatPane.foreground = TEXT
        chatPane.font = Font("SansSerif", Font.PLAIN, 14)
        chatDocument = chatPane.styledDocument
        chatScroll = JScrollPane(chatPane).apply {
            border = BorderFactory.createEmptyBorder()
            viewport.background = SURFACE
            background = SURFACE
            verticalScrollBar.unitIncrement = 18
        }

        add(buildHeader(), BorderLayout.NORTH)
        add(buildCenter(), BorderLayout.CENTER)
        add(buildNav(), BorderLayout.SOUTH)

        // Adaptive display: responsive size, HiDPI, smooth painting, sync to panel.
        AdaptiveDisplay.apply(this)

        appendChat("A_N", "Hi. I'm A_N, running against a local model server on this computer.\n\n" +
            "If this is your first run, open the AI tab and follow the one-time setup.", MUTED)
        showTab("home")
        refreshRuntime()
    }

    // ------------------------------------------------------------------
    // Layout
    // ------------------------------------------------------------------

    private fun buildHeader(): JPanel = JPanel(BorderLayout()).apply {
        background = SURFACE
        border = EmptyBorder(14, 22, 14, 22)

        val left = JPanel().apply {
            isOpaque = false
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            add(JLabel("A_N").apply {
                foreground = TEXT
                font = Font("SansSerif", Font.BOLD, 22)
            })
            add(JLabel("Local AI engine · desktop").apply {
                foreground = MUTED
                font = Font("SansSerif", Font.PLAIN, 12)
            })
        }

        val right = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 0)).apply {
            isOpaque = false
            runtimePill.apply {
                foreground = YELLOW
                font = Font("SansSerif", Font.PLAIN, 11)
                border = BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER, 1),
                    EmptyBorder(4, 10, 4, 10)
                )
            }
            avatar.preferredSize = Dimension(88, 132)
            avatar.maximumSize = Dimension(88, 132)
            add(avatar)
            add(runtimePill)
            add(pill("Offline by default", CYAN))
        }

        add(left, BorderLayout.WEST)
        add(right, BorderLayout.EAST)
    }

    private fun buildCenter(): JPanel {
        content.background = BG
        content.add(buildHome(), "home")
        content.add(buildChat(), "chat")
        content.add(buildModels(), "models")
        content.add(buildMore(), "more")

        val wrapper = JPanel(GridLayout(1, 1)).apply { background = BG }
        wrapper.add(content)

        return JPanel(BorderLayout()).apply {
            background = BG
            border = EmptyBorder(8, 16, 8, 16)
            add(wrapper, BorderLayout.CENTER)
        }
    }

    private fun buildNav(): JPanel = JPanel(BorderLayout()).apply {
        background = SURFACE
        border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
            EmptyBorder(6, 12, 8, 12)
        )
        val row = JPanel(FlowLayout(FlowLayout.CENTER, 18, 0)).apply { isOpaque = false }
        listOf(
            "home" to "Home",
            "chat" to "Chat",
            "models" to "AI",
            "more" to "More"
        ).forEach { (id, label) ->
            val button = JButton(label).apply {
                foreground = MUTED
                background = SURFACE
                isOpaque = true
                isBorderPainted = false
                isFocusPainted = false
                font = Font("SansSerif", Font.PLAIN, 12)
                preferredSize = Dimension(84, 34)
                cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                addActionListener { showTab(id) }
            }
            navButtons[id] = button
            row.add(button)
        }
        add(row, BorderLayout.CENTER)
    }

    private fun showTab(id: String) {
        cards.show(content, id)
        navButtons.forEach { (key, button) ->
            button.foreground = if (key == id) PURPLE else MUTED
            button.font = Font("SansSerif", if (key == id) Font.BOLD else Font.PLAIN, 12)
        }
    }

    // ------------------------------------------------------------------
    // Home
    // ------------------------------------------------------------------

    private fun buildHome(): JComponent {
        val column = JPanel().apply {
            background = BG
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = EmptyBorder(6, 4, 6, 4)
        }

        column.add(Box.createVerticalStrut(4))

        val statusCard = card().apply {
            val top = JPanel(BorderLayout()).apply { isOpaque = false }
            homeStatusTitle.apply {
                foreground = TEXT
                font = Font("SansSerif", Font.BOLD, 16)
            }
            homeStatusBody.foreground = MUTED
            val textColumn = JPanel().apply {
                isOpaque = false
                layout = BoxLayout(this, BoxLayout.Y_AXIS)
                alignmentX = Component.LEFT_ALIGNMENT
                add(homeStatusTitle)
                add(Box.createVerticalStrut(6))
                add(homeStatusBody)
            }
            top.add(textColumn, BorderLayout.CENTER)

            homeInstall.apply {
                background = PURPLE
                foreground = TEXT
                isOpaque = true
                isBorderPainted = false
                isFocusPainted = false
                cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                addActionListener { showTab("models") }
            }
            top.add(homeInstall, BorderLayout.EAST)

            add(top)
            add(Box.createVerticalStrut(12))

            val row = JPanel(GridLayout(1, 3, 10, 0)).apply { isOpaque = false }
            row.add(actionButton("Start chatting", "Ask the local model") { showTab("chat") })
            row.add(actionButton("AI setup", "Runtime and models") { showTab("models") })
            row.add(actionButton("System", "Runtime details") { showTab("more") })
            add(row)
        }
        column.add(statusCard)
        column.add(Box.createVerticalStrut(12))

        column.add(card().apply {
            add(sectionTitle("How this works"))
            add(Box.createVerticalStrut(6))
            add(wrapped(
                "The desktop app connects to a model server on this computer — Ollama or LM Studio. " +
                    "That keeps inference local: no account, no API key, no cloud. " +
                    "The app detects the server automatically and lists the models you have installed."
            ))
            add(Box.createVerticalStrut(8))
            add(wrapped(
                "Android features (screen reading, app automation, accessibility) exist only in the APK. " +
                    "This build is honest about that instead of faking them."
            ))
        })

        column.add(Box.createVerticalStrut(12))
        column.add(card().apply {
            add(sectionTitle("This machine"))
            add(Box.createVerticalStrut(6))
            add(infoRow("OS", System.getProperty("os.name") + " " + System.getProperty("os.version")))
            add(infoRow("Architecture", System.getProperty("os.arch")))
            add(infoRow("Java", System.getProperty("java.version")))
            add(infoRow("Cores", Runtime.getRuntime().availableProcessors().toString()))
            add(infoRow("Max heap", (Runtime.getRuntime().maxMemory() / (1024 * 1024)).toString() + " MB"))
        })

        column.add(Box.createVerticalGlue())
        return scroll(column)
    }

    // ------------------------------------------------------------------
    // Chat
    // ------------------------------------------------------------------

    private fun buildChat(): JPanel {
        val panel = JPanel(BorderLayout()).apply {
            background = BG
            border = EmptyBorder(6, 4, 6, 4)
        }

        val top = JPanel(BorderLayout()).apply {
            isOpaque = false
            border = EmptyBorder(0, 4, 8, 4)
        }
        top.add(JLabel("Chat").apply {
            foreground = TEXT
            font = Font("SansSerif", Font.BOLD, 18)
        }, BorderLayout.WEST)

        chatStatus.apply {
            foreground = MUTED
            font = Font("SansSerif", Font.PLAIN, 11)
            horizontalAlignment = SwingConstants.RIGHT
        }
        top.add(chatStatus, BorderLayout.EAST)
        panel.add(top, BorderLayout.NORTH)

        panel.add(chatScroll, BorderLayout.CENTER)

        val bar = JPanel(BorderLayout(8, 0)).apply {
            background = BG
            border = EmptyBorder(10, 0, 0, 0)
        }
        input.apply {
            background = ELEVATED
            foreground = TEXT
            caretColor = TEXT
            font = Font("SansSerif", Font.PLAIN, 14)
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                EmptyBorder(9, 12, 9, 12)
            )
            addActionListener { send() }
        }
        sendButton.apply {
            background = PURPLE
            foreground = TEXT
            isOpaque = true
            isBorderPainted = false
            isFocusPainted = false
            preferredSize = Dimension(88, 38)
            cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            addActionListener { send() }
        }
        stopButton.apply {
            background = YELLOW
            foreground = Color.BLACK
            isOpaque = true
            isBorderPainted = false
            isFocusPainted = false
            preferredSize = Dimension(72, 38)
            isEnabled = false
            cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            addActionListener { requestStop() }
        }
        val buttons = JPanel(FlowLayout(FlowLayout.RIGHT, 6, 0)).apply {
            isOpaque = false
            add(stopButton)
            add(sendButton)
        }
        bar.add(input, BorderLayout.CENTER)
        bar.add(buttons, BorderLayout.EAST)
        panel.add(bar, BorderLayout.SOUTH)

        return panel
    }

    private fun send() {
        if (generating) return
        val text = input.text.trim()
        if (text.isEmpty()) return

        val status = lastStatus
        if (status == null || !status.available) {
            appendChat("A_N", "No local model server is running yet. Open the AI tab to set it up.", YELLOW)
            showTab("models")
            return
        }
        val model = selectedModel
        if (model.isNullOrBlank()) {
            appendChat("A_N", "The server is running but has no model installed. Open the AI tab to see the one-line command.", YELLOW)
            showTab("models")
            return
        }

        input.text = ""
        appendChat("You", text, PURPLE)
        history.add("user" to text)

        generating = true
        stopRequested = false
        avatar.setState("THINKING")
        sendButton.isEnabled = false
        stopButton.isEnabled = true
        chatStatus.text = "thinking with $model…"

        Thread {
            val answer = StringBuilder()
            var started = false
            try {
                runtime.chat(status.kind, model, history) { delta ->
                    if (!started) {
                        started = true
                        avatar.setState("PROCESSING")
                        SwingUtilities.invokeLater {
                            appendChat("A_N", "", CYAN)
                        }
                    }
                    answer.append(delta)
                    SwingUtilities.invokeLater { appendToLast(delta) }
                }
                history.add("assistant" to answer.toString())
                if (history.size > 24) {
                    repeat(history.size - 24) { history.removeAt(0) }
                }
            } catch (e: Exception) {
                val message = if (stopRequested) "Stopped." else (e.message ?: "The model server returned an error.")
                SwingUtilities.invokeLater {
                    if (!started) appendChat("A_N", message, RED) else appendChat("A_N", "\n[$message]", RED)
                }
            } finally {
                SwingUtilities.invokeLater {
                    generating = false
                    avatar.setState("IDLE")
                    sendButton.isEnabled = true
                    stopButton.isEnabled = false
                    chatStatus.text = ""
                    input.requestFocus()
                }
            }
        }.start()
    }

    private fun requestStop() {
        stopRequested = true
        runtime.stop()
        avatar.setState("IDLE")
    }

    private fun appendChat(speaker: String, text: String, color: Color) {
        try {
            val label = SimpleAttributeSet().apply {
                StyleConstants.setForeground(this, color)
                StyleConstants.setBold(this, true)
                StyleConstants.setFontSize(this, 11)
            }
            val body = SimpleAttributeSet().apply {
                StyleConstants.setForeground(this, if (speaker == "You") TEXT else Color(0xE4E4E4))
                StyleConstants.setFontSize(this, 14)
            }
            chatDocument.insertString(chatDocument.length, "$speaker\n", label)
            chatDocument.insertString(chatDocument.length, text + "\n\n", body)
            chatPane.setCaretPosition(chatDocument.length)
        } catch (_: Exception) {
        }
    }

    private fun appendToLast(delta: String) {
        try {
            val body = SimpleAttributeSet().apply {
                StyleConstants.setForeground(this, Color(0xE4E4E4))
                StyleConstants.setFontSize(this, 14)
            }
            chatDocument.insertString(chatDocument.length, delta, body)
            chatPane.setCaretPosition(chatDocument.length)
        } catch (_: Exception) {
        }
    }

    // ------------------------------------------------------------------
    // AI / models
    // ------------------------------------------------------------------

    private fun buildModels(): JComponent {
        val column = JPanel().apply {
            background = BG
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = EmptyBorder(6, 4, 6, 4)
        }

        column.add(card().apply {
            add(sectionTitle("Local AI runtime"))
            add(Box.createVerticalStrut(6))
            modelsStatus.foreground = MUTED
            modelsStatus.font = Font("SansSerif", Font.PLAIN, 12)
            add(modelsStatus)
            add(Box.createVerticalStrut(10))

            val row = JPanel(FlowLayout(FlowLayout.LEFT, 8, 0)).apply { isOpaque = false }
            row.add(primaryButton("Recheck") { refreshRuntime() })
            row.add(ghostButton("Get Ollama") { openUrl("https://ollama.com/download") })
            row.add(ghostButton("Get LM Studio") { openUrl("https://lmstudio.ai") })
            add(row)
            add(Box.createVerticalStrut(10))
            modelsList.foreground = MUTED
            modelsList.font = Font("SansSerif", Font.PLAIN, 12)
            add(modelsList)
        })

        column.add(Box.createVerticalStrut(12))

        column.add(card().apply {
            add(sectionTitle("Installed models"))
            add(Box.createVerticalStrut(8))
            modelCombo.apply {
                background = ELEVATED
                foreground = TEXT
                font = Font("SansSerif", Font.PLAIN, 13)
                maximumSize = Dimension(Int.MAX_VALUE, 32)
                alignmentX = Component.LEFT_ALIGNMENT
                addActionListener {
                    selectedModel = modelCombo.selectedItem as? String
                    chatStatus.text = selectedModel?.let { "model: $it" } ?: ""
                }
            }
            add(modelCombo)
            add(Box.createVerticalStrut(8))
            add(wrapped(
                "The model list comes from the server. If it is empty, install one model with the command below " +
                    "(about 400 MB) and tap Recheck."
            ))
            add(Box.createVerticalStrut(8))
            installHint.foreground = YELLOW
            installHint.font = Font("Monospaced", Font.PLAIN, 12)
            add(installHint)
            add(Box.createVerticalStrut(8))
            add(ghostButton("Copy command") {
                val command = "ollama pull qwen2.5:0.5b"
                Toolkit.getDefaultToolkit().systemClipboard
                    .setContents(StringSelection(command), null)
                JOptionPane.showMessageDialog(this@MainWindow, "Copied:\n$command", "A_N", JOptionPane.INFORMATION_MESSAGE)
            })
        })

        column.add(Box.createVerticalStrut(12))
        column.add(card().apply {
            add(sectionTitle("Why a server?"))
            add(Box.createVerticalStrut(6))
            add(wrapped(
                "Running a language model needs a native runtime. Ollama and LM Studio provide one for " +
                    "Windows, macOS and Linux, and keep everything on this machine. A_N talks to that " +
                    "runtime over 127.0.0.1 only."
            ))
        })

        column.add(Box.createVerticalGlue())
        return scroll(column)
    }

    private fun refreshRuntime() {
        modelsStatus.text = "Checking 127.0.0.1:11434 (Ollama) and :1234 (LM Studio)…"
        Thread {
            val status = runtime.probe()
            SwingUtilities.invokeLater { applyStatus(status) }
        }.start()
    }

    private fun applyStatus(status: RuntimeStatus) {
        lastStatus = status

        runtimePill.text = if (status.available) "  ${status.kind} connected  " else "  no runtime  "
        runtimePill.foreground = if (status.available) GREEN else YELLOW

        homeStatusTitle.text = if (status.available) {
            "Local AI is ready"
        } else {
            "Set up a local AI runtime"
        }
        homeStatusBody.text = if (status.available) {
            "<html><div style='width:460px'>${escape(status.kind)} is running at ${escape(status.baseUrl)} " +
                "with ${status.models.size} model(s). Everything stays on this computer.</div></html>"
        } else {
            "<html><div style='width:460px'>A_N needs Ollama or LM Studio to run a model. " +
                "Install one, then tap Recheck. One-time setup, no account.</div></html>"
        }
        homeInstall.text = if (status.available) "Open AI tab" else "Set up AI"

        modelsStatus.text = if (status.available) {
            "${status.kind} responded at ${status.baseUrl}. ${status.detail}"
        } else {
            "No local model server answered. ${status.detail}"
        }

        modelCombo.removeAllItems()
        status.models.forEach { modelCombo.addItem(it) }
        selectedModel = status.models.firstOrNull()
        modelsList.text = if (status.models.isEmpty()) {
            "The server is running but no models are installed."
        } else {
            "Models: " + status.models.joinToString(", ")
        }
        installHint.text = if (status.models.isEmpty()) {
            "ollama pull qwen2.5:0.5b"
        } else {
            ""
        }
    }

    // ------------------------------------------------------------------
    // More
    // ------------------------------------------------------------------

    private fun buildMore(): JComponent {
        val column = JPanel().apply {
            background = BG
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = EmptyBorder(6, 4, 6, 4)
        }

        column.add(card().apply {
            add(sectionTitle("This computer"))
            add(Box.createVerticalStrut(6))
            add(infoRow("OS", System.getProperty("os.name") + " " + System.getProperty("os.version")))
            add(infoRow("Architecture", System.getProperty("os.arch")))
            add(infoRow("Java", System.getProperty("java.home")))
            add(infoRow("Cores", Runtime.getRuntime().availableProcessors().toString()))
            add(infoRow("Max heap", (Runtime.getRuntime().maxMemory() / (1024 * 1024)).toString() + " MB"))
        })

        column.add(Box.createVerticalStrut(12))
        column.add(card().apply {
            add(sectionTitle("A_N"))
            add(Box.createVerticalStrut(6))
            add(wrapped("Version 1.0.0 (desktop)\n\n" +
                "Same product as the Android build, with the same mobile-style layout. " +
                "Android-only capabilities — accessibility, screen control, app automation — " +
                "are not present on desktop and are never simulated."))
        })

        column.add(Box.createVerticalStrut(12))
        column.add(card().apply {
            add(sectionTitle("Avatar"))
            add(Box.createVerticalStrut(6))
            add(wrapped("The holographic companion shares the same Three.js renderer as Android. " +
                "It reflects chat state: idle, thinking, processing, and extreme mode."))
            add(Box.createVerticalStrut(8))
            val extremeButton = JButton("Extreme mode: OFF").apply {
                background = SURFACE; foreground = TEXT; isOpaque = true; isBorderPainted = false
                isFocusPainted = false; cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                addActionListener {
                    extremeMode = !extremeMode
                    avatar.setExtreme(extremeMode)
                    text = "Extreme mode: " + if (extremeMode) "ON" else "OFF"
                }
            }
            add(extremeButton)
        })

        column.add(Box.createVerticalStrut(12))
        column.add(card().apply {
            add(sectionTitle("Artifacts"))
            add(Box.createVerticalStrut(6))
            add(infoRow("Android", ".apk"))
            add(infoRow("Windows", ".exe installer"))
            add(infoRow("Linux", ".deb package"))
        })

        column.add(Box.createVerticalGlue())
        return scroll(column)
    }

    // ------------------------------------------------------------------
    // Small widgets
    // ------------------------------------------------------------------

    private fun card(): JPanel = JPanel().apply {
        background = ELEVATED
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        alignmentX = Component.LEFT_ALIGNMENT
        border = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            EmptyBorder(16, 16, 16, 16)
        )
        maximumSize = Dimension(Int.MAX_VALUE, Int.MAX_VALUE)
    }

    private fun sectionTitle(text: String): JLabel = JLabel(text).apply {
        foreground = TEXT
        font = Font("SansSerif", Font.BOLD, 14)
        alignmentX = Component.LEFT_ALIGNMENT
    }

    private fun wrapped(text: String): JLabel = JLabel(
        "<html><div style='width:520px'>${escape(text).replace("\n", "<br>")}</div></html>"
    ).apply {
        foreground = MUTED
        font = Font("SansSerif", Font.PLAIN, 12)
        alignmentX = Component.LEFT_ALIGNMENT
    }

    private fun infoRow(label: String, value: String): JPanel = JPanel(BorderLayout()).apply {
        isOpaque = false
        alignmentX = Component.LEFT_ALIGNMENT
        maximumSize = Dimension(Int.MAX_VALUE, 26)
        border = EmptyBorder(3, 0, 3, 0)
        add(JLabel(label).apply {
            foreground = MUTED
            font = Font("SansSerif", Font.PLAIN, 12)
        }, BorderLayout.WEST)
        add(JLabel(value).apply {
            foreground = TEXT
            font = Font("SansSerif", Font.PLAIN, 12)
        }, BorderLayout.EAST)
    }

    private fun actionButton(title: String, subtitle: String, action: () -> Unit): JButton =
        JButton("<html><b>$title</b><br><font size='2' color='#9E9E9E'>$subtitle</font></html>").apply {
            background = SURFACE
            foreground = TEXT
            isOpaque = true
            horizontalAlignment = SwingConstants.LEFT
            isBorderPainted = true
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                EmptyBorder(10, 12, 10, 12)
            )
            isFocusPainted = false
            cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            addActionListener { action() }
        }

    private fun primaryButton(text: String, action: () -> Unit): JButton = JButton(text).apply {
        background = PURPLE
        foreground = TEXT
        isOpaque = true
        isBorderPainted = false
        isFocusPainted = false
        border = EmptyBorder(8, 16, 8, 16)
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        addActionListener { action() }
    }

    private fun ghostButton(text: String, action: () -> Unit): JButton = JButton(text).apply {
        background = SURFACE
        foreground = TEXT
        isOpaque = true
        isBorderPainted = true
        border = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            EmptyBorder(7, 14, 7, 14)
        )
        isFocusPainted = false
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        addActionListener { action() }
    }

    private fun pill(text: String, color: Color): JLabel = JLabel("  $text  ").apply {
        foreground = color
        font = Font("SansSerif", Font.PLAIN, 11)
        border = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            EmptyBorder(4, 6, 4, 6)
        )
    }

    private fun scroll(inner: JPanel): JScrollPane = JScrollPane(inner).apply {
        border = BorderFactory.createEmptyBorder()
        viewport.background = BG
        background = BG
        verticalScrollBar.unitIncrement = 18
        horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
    }

    private fun openUrl(url: String) {
        try {
            Desktop.getDesktop().browse(URI(url))
        } catch (_: Exception) {
            JOptionPane.showMessageDialog(
                this,
                "Open this address in a browser:\n$url",
                "A_N",
                JOptionPane.INFORMATION_MESSAGE
            )
        }
    }

    private fun escape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}

// ---------------------------------------------------------------------------
// Local model server client (Ollama + OpenAI-compatible)
// ---------------------------------------------------------------------------

data class RuntimeStatus(
    val available: Boolean,
    val kind: String,
    val baseUrl: String,
    val models: List<String>,
    val detail: String
)

class LocalAiRuntime {

    @Volatile
    private var connection: HttpURLConnection? = null

    fun probe(): RuntimeStatus {
        // Ollama first.
        try {
            val body = get("http://127.0.0.1:11434/api/tags", 1500)
            val json = JSONObject(body)
            val models = mutableListOf<String>()
            val array = json.optJSONArray("models")
            if (array != null) {
                for (i in 0 until array.length()) {
                    val name = array.getJSONObject(i).optString("name")
                    if (name.isNotBlank()) models.add(name)
                }
            }
            return RuntimeStatus(true, "Ollama", "127.0.0.1:11434", models, "Ready.")
        } catch (_: Exception) {
        }

        // Then any OpenAI-compatible server (LM Studio, llama.cpp server, vLLM).
        try {
            val body = get("http://127.0.0.1:1234/v1/models", 1500)
            val json = JSONObject(body)
            val models = mutableListOf<String>()
            val array = json.optJSONArray("data")
            if (array != null) {
                for (i in 0 until array.length()) {
                    val id = array.getJSONObject(i).optString("id")
                    if (id.isNotBlank()) models.add(id)
                }
            }
            return RuntimeStatus(true, "LM Studio", "127.0.0.1:1234", models, "Ready.")
        } catch (_: Exception) {
        }

        return RuntimeStatus(
            false, "none", "",
            emptyList(),
            "Start Ollama (or LM Studio's local server) and try again."
        )
    }

    fun chat(kind: String, model: String, messages: List<Pair<String, String>>, onDelta: (String) -> Unit) {
        if (kind == "Ollama") {
            streamOllama(model, messages, onDelta)
        } else {
            streamOpenAi(model, messages, onDelta)
        }
    }

    fun stop() {
        try {
            connection?.disconnect()
        } catch (_: Exception) {
        }
    }

    private fun streamOllama(model: String, messages: List<Pair<String, String>>, onDelta: (String) -> Unit) {
        val payload = JSONObject().apply {
            put("model", model)
            put("stream", true)
            val array = org.json.JSONArray()
            messages.forEach { (role, content) ->
                array.put(JSONObject().apply {
                    put("role", role)
                    put("content", content)
                })
            }
            put("messages", array)
        }

        val conn = post("http://127.0.0.1:11434/api/chat", payload.toString())
        connection = conn
        try {
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    if (line.isNotBlank()) {
                        val json = JSONObject(line)
                        if (json.has("error")) throw IllegalStateException(json.optString("error"))
                        val message = json.optJSONObject("message")
                        val piece = message?.optString("content").orEmpty()
                        if (piece.isNotEmpty()) onDelta(piece)
                        if (json.optBoolean("done")) break
                    }
                    line = reader.readLine()
                }
            }
        } finally {
            connection = null
            conn.disconnect()
        }
    }

    private fun streamOpenAi(model: String, messages: List<Pair<String, String>>, onDelta: (String) -> Unit) {
        val payload = JSONObject().apply {
            put("model", model)
            put("stream", true)
            val array = org.json.JSONArray()
            messages.forEach { (role, content) ->
                array.put(JSONObject().apply {
                    put("role", role)
                    put("content", content)
                })
            }
            put("messages", array)
        }

        val conn = post("http://127.0.0.1:1234/v1/chat/completions", payload.toString())
        connection = conn
        try {
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    val trimmed = line.trim()
                    if (trimmed.startsWith("data:")) {
                        val data = trimmed.removePrefix("data:").trim()
                        if (data != "[DONE]" && data.isNotEmpty()) {
                            try {
                                val json = JSONObject(data)
                                val choices = json.optJSONArray("choices")
                                val delta = choices?.optJSONObject(0)?.optJSONObject("delta")
                                val piece = delta?.optString("content").orEmpty()
                                if (piece.isNotEmpty()) onDelta(piece)
                            } catch (_: Exception) {
                            }
                        }
                    }
                    line = reader.readLine()
                }
            }
        } finally {
            connection = null
            conn.disconnect()
        }
    }

    private fun get(url: String, timeoutMs: Int): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun post(url: String, body: String): HttpURLConnection {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 3000
            readTimeout = 120_000
            setRequestProperty("Content-Type", "application/json")
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        if (code !in 200..299) {
            val text = try {
                conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            } catch (_: Exception) {
                ""
            }
            conn.disconnect()
            throw IllegalStateException("HTTP $code ${text.take(200)}")
        }
        return conn
    }
}
