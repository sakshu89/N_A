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
import androidx.compose.material3.Slider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.A_N.ui.theme.BorderColor
import ai.antigem.A_N.avatar.AvatarSettings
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
    val handsFree by viewModel.handsFree.collectAsState()
    val wakeWord by viewModel.wakeWord.collectAsState()
    val collaboration by viewModel.collaboration.collectAsState()
    val avatarQuality by AvatarSettings.quality.collectAsState()
    val stats by viewModel.deviceStats.collectAsState()
    val audit by viewModel.activity.collectAsState()
    var shizukuStatus by remember { mutableStateOf(viewModel.shizukuStatus()) }
    val updateUi by viewModel.updateUi.collectAsState()
    val autoUpdate by viewModel.autoUpdate.collectAsState()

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
                    text = "Hands-free companion",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Hey Ultron / hands-free", color = TextPrimary, fontSize = 13.sp)
                        Text(
                            text = "Avatar only while on. Speaks replies in your language.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = handsFree,
                        onCheckedChange = { viewModel.setHandsFree(it) },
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Hey Ultron wake word", color = TextPrimary, fontSize = 13.sp)
                        Text(
                            text = "Continuous listening for the wake phrase",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = wakeWord,
                        onCheckedChange = { viewModel.setWakeWord(it) },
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Needle 3 + Mirage workers", color = TextPrimary, fontSize = 13.sp)
                        Text(
                            text = "Boss planner dispatches tool calls and vision to Cactus workers",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = collaboration,
                        onCheckedChange = { viewModel.setCollaboration(it) },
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
                    text = "Shell control (Shizuku)",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = shizukuStatus, color = TextSecondary, fontSize = 11.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.requestShizuku()
                            shizukuStatus = viewModel.shizukuStatus()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) {
                        Text("Grant access", color = TextPrimary, fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { shizukuStatus = viewModel.shizukuStatus() }) {
                        Text("Refresh", color = TextSecondary, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Add a slot with action 'shell' to run any shell command by voice.",
                    color = TextMuted,
                    fontSize = 10.sp
                )
            }
        }

        item {
            AppCard {
                Text(
                    text = "Avatar rendering",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("low", "medium", "high", "ultra").forEach { p ->
                        OutlinedButton(onClick = { AvatarSettings.applyProfile(p) }) {
                            Text(p, color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Resolution ${(avatarQuality.scale * 100).toInt()}%", color = TextSecondary, fontSize = 11.sp)
                Slider(
                    value = avatarQuality.scale,
                    onValueChange = { AvatarSettings.setQuality(avatarQuality.copy(scale = it)) },
                    valueRange = 0.25f..1f
                )
                Text("Particles ${avatarQuality.particles}", color = TextSecondary, fontSize = 11.sp)
                Slider(
                    value = avatarQuality.particles.toFloat(),
                    onValueChange = { AvatarSettings.setQuality(avatarQuality.copy(particles = it.toInt())) },
                    valueRange = 200f..12000f,
                    steps = 20
                )
                Text("Glow ${(avatarQuality.glow * 100).toInt()}%", color = TextSecondary, fontSize = 11.sp)
                Slider(
                    value = avatarQuality.glow,
                    onValueChange = { AvatarSettings.setQuality(avatarQuality.copy(glow = it)) },
                    valueRange = 0.4f..2f
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { AvatarSettings.setQuality(avatarQuality.copy(fps = 30)) }) {
                        Text("30 FPS", color = TextSecondary, fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = { AvatarSettings.setQuality(avatarQuality.copy(fps = 60)) }) {
                        Text("60 FPS", color = TextSecondary, fontSize = 11.sp)
                    }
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
                    text = "Updates",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Auto-check for updates", color = TextPrimary, fontSize = 13.sp)
                        Text(
                            text = "Your chats, models, slots and settings are preserved",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = autoUpdate,
                        onCheckedChange = { viewModel.setAutoUpdate(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = TextPrimary,
                            checkedTrackColor = NeonPurple,
                            uncheckedTrackColor = BorderColor
                        )
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = updateUi.message, color = TextSecondary, fontSize = 11.sp)
                if (updateUi.progress > 0 && updateUi.progress < 100) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(progress = updateUi.progress / 100f)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.checkForUpdate() }) {
                        Text("Check", color = TextSecondary, fontSize = 12.sp)
                    }
                    if (updateUi.release != null) {
                        Button(
                            onClick = { viewModel.downloadAndInstall() },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                        ) {
                            Text("Download & install", color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                    if (updateUi.needsRepair) {
                        Button(
                            onClick = { viewModel.repairInstall() },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                        ) {
                            Text("Repair install (keeps data)", color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Privacy / action log",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    androidx.compose.material3.TextButton(onClick = { viewModel.clearActivity() }) {
                        Text("Clear", color = TextSecondary, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Every action the agent takes is recorded here. Nothing is hidden.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (audit.isEmpty()) {
                    Text("No actions yet.", color = TextSecondary, fontSize = 11.sp)
                } else {
                    audit.take(8).forEach { entry ->
                        Text("${entry.time}  ${entry.icon}  ${entry.action}", color = TextSecondary, fontSize = 11.sp)
                    }
                }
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
