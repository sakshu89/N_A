package ai.antigem.an.desktop

import javafx.application.Platform
import javafx.concurrent.Worker
import javafx.embed.swing.JFXPanel
import javafx.scene.Scene
import javafx.scene.web.WebView
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

/**
 * WebGL host for the shared N_A holographic avatar (Windows + Linux).
 *
 * Uses the same Three.js asset as Android, so the character identity and all
 * six animation states are byte-for-byte identical across targets. This is a
 * real GPU renderer, not an image/GIF/video.
 */
class DesktopAvatar : JFXPanel() {

    private var engine: javafx.scene.web.WebEngine? = null
    private var ready = false
    private val pending = CopyOnWriteArrayList<String>()

    init {
        Platform.runLater {
            try {
                val view = WebView()
                engine = view.engine
                val dir = extractAssets()
                val url = File(dir, "index.html").toURI().toString()
                engine?.loadWorker?.stateProperty()?.addListener { _, _, state ->
                    if (state == Worker.State.SUCCEEDED) {
                        ready = true
                        pending.forEach { execute(it) }
                        pending.clear()
                        execute("window.A_N_Avatar && window.A_N_Avatar.setQuality('medium')")
                    }
                }
                engine?.load(url)
                scene = Scene(view)
            } catch (_: Throwable) {
                // Leave a dark panel; never crash the host app over visuals.
            }
        }
    }

    fun setState(state: String) {
        val safe = state.replace("'", "\\'")
        submit("window.A_N_Avatar && window.A_N_Avatar.setState('$safe')")
    }

    fun setVoiceLevel(level: Float) {
        submit("window.A_N_Avatar && window.A_N_Avatar.setVoiceLevel($level)")
    }

    fun setExtreme(enabled: Boolean) = setState(if (enabled) "EXTREME" else "IDLE")

    private fun submit(js: String) {
        if (!ready) {
            pending.add(js)
            return
        }
        execute(js)
    }

    private fun execute(js: String) {
        Platform.runLater {
            try {
                engine?.executeScript(js)
            } catch (_: Throwable) {
            }
        }
    }

    /** Extract the shared avatar asset from the fat jar to a temp dir. */
    private fun extractAssets(): File {
        val dir = File(System.getProperty("java.io.tmpdir"), "a_n_avatar")
        dir.mkdirs()
        listOf("index.html", "avatar.js", "three.min.js").forEach { name ->
            javaClass.getResourceAsStream("/$name")?.use { input ->
                File(dir, name).outputStream().use { out -> input.copyTo(out) }
            }
        }
        return dir
    }
}
