package ai.antigem.A_N.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.A_N.tool.RiskLevel
import ai.antigem.A_N.tool.ToolDefinition
import ai.antigem.A_N.ui.theme.BorderColor
import ai.antigem.A_N.ui.theme.NeonCyan
import ai.antigem.A_N.ui.theme.NeonGreen
import ai.antigem.A_N.ui.theme.NeonPurple
import ai.antigem.A_N.ui.theme.NeonRed
import ai.antigem.A_N.ui.theme.NeonYellow
import ai.antigem.A_N.ui.theme.SurfaceDark
import ai.antigem.A_N.ui.theme.SurfaceElevated
import ai.antigem.A_N.ui.theme.TextMuted
import ai.antigem.A_N.ui.theme.TextPrimary
import ai.antigem.A_N.ui.theme.TextSecondary
import ai.antigem.A_N.ui.viewmodel.MainViewModel

@Composable
fun ToolsScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val enabled by viewModel.deviceControlEnabled.collectAsState()
    val output by viewModel.toolOutput.collectAsState()
    val screenText by viewModel.screenText.collectAsState()
    val tools = viewModel.tools

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(
                title = "Tools",
                subtitle = "Actions A_N can perform on this phone"
            )
        }

        item {
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    (if (enabled) NeonGreen else NeonYellow).copy(alpha = 0.15f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "📱", fontSize = 18.sp)
                        }
                        Spacer(modifier = Modifier.size(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Device control",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (enabled) "Enabled" else "Off — required for screen actions",
                                color = if (enabled) NeonGreen else TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Pill(
                            text = if (enabled) "On" else "Off",
                            color = if (enabled) NeonGreen else NeonYellow
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Android only allows reading the screen and tapping in other apps " +
                            "through an accessibility service. A_N uses it for read_screen, " +
                            "screenshot, click, swipe and type. You can turn it off at any time.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            try {
                                context.startActivity(
                                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (_: Exception) {
                                viewModel.showError("Could not open accessibility settings on this device.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) {
                        Text(
                            text = if (enabled) "Manage in settings" else "Enable device control",
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { viewModel.readScreen() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Read screen", color = TextPrimary, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { viewModel.takeScreenshot() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Screenshot", color = TextPrimary, fontSize = 12.sp)
                }
            }
        }

        val visibleOutput = output ?: screenText
        if (!visibleOutput.isNullOrBlank()) {
            item {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Result",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.clearToolOutput() }) {
                            Text("Clear", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = visibleOutput,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "All tools",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(tools, key = { it.name }) { tool ->
            ToolRow(tool)
        }

        item {
            Text(
                text = "Tools that need a value (an app name, a file path, coordinates) " +
                    "are called from chat with that value.",
                color = TextMuted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun ToolRow(tool: ToolDefinition) {
    val riskColor = when (tool.riskLevel) {
        RiskLevel.SAFE -> NeonGreen
        RiskLevel.LOW -> NeonCyan
        RiskLevel.MEDIUM -> NeonYellow
        RiskLevel.HIGH, RiskLevel.CRITICAL -> NeonRed
    }
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = tool.name,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f)
                )
                Pill(text = tool.riskLevel.name.lowercase(), color = riskColor)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = tool.description, color = TextSecondary, fontSize = 11.sp)
            if (tool.parameters.isNotEmpty()) {
                Text(
                    text = "Needs: " + tool.parameters.keys.joinToString(", "),
                    color = TextMuted,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
