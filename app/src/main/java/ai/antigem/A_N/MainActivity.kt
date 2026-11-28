package ai.antigem.A_N

import android.os.Bundle
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import ai.antigem.A_N.ui.AdaptiveDisplay
import ai.antigem.A_N.ui.screens.ANApp
import ai.antigem.A_N.ui.theme.A_NTheme
import ai.antigem.A_N.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by lazy { ViewModelProvider(this)[MainViewModel::class.java] }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Adaptive rendering: request the fastest refresh mode this panel has.
        window.decorView.post { AdaptiveDisplay.applyAdaptiveRefreshRate(window) }
        setContent {
            A_NTheme(darkTheme = true) {
                ANApp(viewModel = viewModel)
            }
        }
        if (intent?.getBooleanExtra("toggle_handsfree", false) == true) {
            viewModel.setHandsFree(!viewModel.handsFree.value)
            intent.removeExtra("toggle_handsfree")
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("toggle_handsfree", false)) {
            viewModel.setHandsFree(!viewModel.handsFree.value)
            intent.removeExtra("toggle_handsfree")
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Rotation, split-screen, folding... re-apply adaptive rendering.
        AdaptiveDisplay.reapply(window)
    }

    override fun onResume() {
        super.onResume()
        AdaptiveDisplay.applyAdaptiveRefreshRate(window)
    }
}
