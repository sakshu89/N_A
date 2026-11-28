package ai.antigem.A_N

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import ai.antigem.A_N.ui.screens.ANApp
import ai.antigem.A_N.ui.theme.A_NTheme
import ai.antigem.A_N.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        setContent {
            A_NTheme(darkTheme = true) {
                ANApp(viewModel = viewModel)
            }
        }
    }
}
