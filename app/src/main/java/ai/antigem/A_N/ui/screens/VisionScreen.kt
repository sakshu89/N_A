package ai.antigem.A_N.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.A_N.ui.theme.NeonCyan
import ai.antigem.A_N.ui.theme.NeonPurple
import ai.antigem.A_N.ui.theme.SurfaceDark
import ai.antigem.A_N.ui.theme.TextMuted
import ai.antigem.A_N.ui.theme.TextPrimary
import ai.antigem.A_N.ui.theme.TextSecondary
import ai.antigem.A_N.ui.viewmodel.MainViewModel

@Composable
fun VisionScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val screenText by viewModel.screenText.collectAsState()
    val visionText by viewModel.visionText.collectAsState()
    val enabled by viewModel.deviceControlEnabled.collectAsState()

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) viewModel.recognizeImage(uri)
    }

    val result = visionText ?: screenText

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Vision",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Read screens and images, then ask about them",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Pill(text = if (enabled) "Screen access on" else "Screen access off", color = if (enabled) NeonCyan else TextMuted)
            }
        }

        item {
            AppCard {
                Text(
                    text = "Read the screen",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pulls the text from whatever is on screen right now. " +
                        "Needs device control (Tools tab).",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.readScreen() },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) {
                        Text("Read screen", color = TextPrimary)
                    }
                    OutlinedButton(onClick = { picker.launch("image/*") }) {
                        Text("Pick image", color = TextPrimary)
                    }
                    OutlinedButton(onClick = { viewModel.startCameraMode() }) {
                        Text("Camera mode", color = TextPrimary)
                    }
                }
            }
        }

        if (!result.isNullOrBlank()) {
            item {
                AppCard {
                    Text(
                        text = "Recognised text",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = result,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { viewModel.explainScreenText() },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                    ) {
                        Text("Explain this with AI", color = TextPrimary)
                    }
                }
            }
        }

        item {
            AppCard {
                Text(
                    text = "Private by design",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Text recognition runs on the device. Images you pick are never uploaded; " +
                        "only the recognised text is passed to the local model when you tap Explain.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }
    }
}
