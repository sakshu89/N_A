package ai.antigem.A_N.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.A_N.ui.theme.BorderColor
import ai.antigem.A_N.ui.theme.NeonGreen
import ai.antigem.A_N.ui.theme.NeonPurple
import ai.antigem.A_N.ui.theme.TextMuted
import ai.antigem.A_N.ui.theme.TextPrimary
import ai.antigem.A_N.ui.theme.TextSecondary
import ai.antigem.A_N.ui.viewmodel.MainViewModel

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val ttsEnabled by viewModel.ttsEnabled.collectAsState()
    val extreme by viewModel.extremeMode.collectAsState()
    val stats by viewModel.deviceStats.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(title = "More", subtitle = "Settings and device information")
        }

        item {
            AppCard {
                Text(
                    text = "Voice",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Speak replies", color = TextPrimary, fontSize = 13.sp)
                        Text(
                            text = "Read answers aloud with the system voice",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = ttsEnabled,
                        onCheckedChange = { viewModel.setTtsEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = TextPrimary,
                            checkedTrackColor = NeonPurple,
                            uncheckedTrackColor = BorderColor
                        )
                    )
                }
            }
        }

        item {
            AppCard {
                Text(
                    text = "Avatar",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Extreme mode", color = TextPrimary, fontSize = 13.sp)
                        Text(
                            text = "Maximum holographic energy, particles and rings",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = extreme,
                        onCheckedChange = { viewModel.setExtremeMode(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = TextPrimary,
                            checkedTrackColor = NeonPurple,
                            uncheckedTrackColor = BorderColor
                        )
                    )
                }
            }
        }

        item {
            AppCard {
                Text(
                    text = "AI model",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "The model loads when you first chat and stays in memory while you use " +
                        "the app. Release it here to free RAM; it reloads automatically next time.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.unloadModel() },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) {
                        Text("Unload from memory", color = TextPrimary, fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { viewModel.clearChat() }) {
                        Text("Clear chat", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            AppCard {
                Text(
                    text = "Device",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                KeyValueRow(
                    "Memory",
                    "%.1f / %.1f GB".format(stats.ramUsedMb / 1024.0, stats.ramTotalMb / 1024.0)
                )
                KeyValueRow(
                    "Storage",
                    "%.0f GB free".format(stats.storageTotalGb - stats.storageUsedGb)
                )
                KeyValueRow(
                    "Battery",
                    if (stats.batteryPercent >= 0) {
                        "${stats.batteryPercent}%${if (stats.charging) " · charging" else ""}"
                    } else {
                        "unavailable"
                    }
                )
                KeyValueRow("Models on disk", "${stats.modelStorageMb} MB")
            }
        }

        item {
            AppCard {
                Text(
                    text = "About",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Linux Assistant (A_N) 1.0.0\n" +
                        "A local-first assistant. Chat, vision and voice run on this device; " +
                        "nothing is sent to a cloud service.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Dot(color = NeonGreen)
                    Spacer(modifier = Modifier.height(0.dp))
                    Text(
                        text = "  Privacy: no analytics, no accounts, no API keys",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
