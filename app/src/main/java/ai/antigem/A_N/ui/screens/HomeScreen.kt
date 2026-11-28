package ai.antigem.A_N.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.Alignment
import ai.antigem.A_N.ui.components.AvatarView
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.A_N.deps.InstallState
import ai.antigem.A_N.deps.ModelCatalog
import ai.antigem.A_N.ui.models.ComponentUi
import ai.antigem.A_N.ui.theme.BorderColor
import ai.antigem.A_N.ui.theme.NeonCyan
import ai.antigem.A_N.ui.theme.NeonGreen
import ai.antigem.A_N.ui.theme.NeonPurple
import ai.antigem.A_N.ui.theme.NeonYellow
import ai.antigem.A_N.ui.theme.SurfaceElevated
import ai.antigem.A_N.ui.theme.TextMuted
import ai.antigem.A_N.ui.theme.TextPrimary
import ai.antigem.A_N.ui.theme.TextSecondary
import ai.antigem.A_N.ui.viewmodel.MainViewModel

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onOpenTab: (AppTab) -> Unit,
    onOpenVision: () -> Unit
) {
    val components by viewModel.components.collectAsState()
    val stats by viewModel.deviceStats.collectAsState()
    val activity by viewModel.activity.collectAsState()
    val avatarState by viewModel.avatarState.collectAsState()
    val voiceLevel by viewModel.avatarVoiceLevel.collectAsState()
    val handsFree by viewModel.handsFree.collectAsState()
    var avatarFullscreen by remember { mutableStateOf(false) }

    val chatModel = components.firstOrNull { it.component.id == ModelCatalog.CHAT_MODEL.id }
    val ready = chatModel?.state == InstallState.Installed

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "🐧", fontSize = 30.sp)
                Spacer(modifier = Modifier.size(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Linux Assistant",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "A_N · private, on this device",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                Pill(
                    text = if (ready) "AI ready" else "Setup needed",
                    color = if (ready) NeonGreen else NeonYellow
                )
            }
        }

        item {
            Surface(
                color = if (handsFree) NeonPurple.copy(alpha = 0.18f) else SurfaceElevated,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (handsFree) viewModel.setHandsFree(false) else viewModel.startHandsFree()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "🫡", fontSize = 24.sp)
                    Spacer(modifier = Modifier.size(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (handsFree) "ULTRON IS LISTENING" else "ENTER HANDS-FREE MODE",
                            color = if (handsFree) NeonCyan else TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (handsFree) "Tap to stop · avatar and voice are on"
                            else "One tap: avatar appears and Ultron greets you",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Pill(text = if (handsFree) "ON" else "OFF", color = if (handsFree) NeonGreen else TextMuted)
                }
            }
        }

        item {
            if (chatModel != null) {
                ModelStatusCard(
                    item = chatModel,
                    onInstall = { viewModel.install(chatModel.component) },
                    onCancel = { viewModel.cancelInstall(chatModel.component) },
                    onChat = { onOpenTab(AppTab.CHAT) },
                    onDetails = { onOpenTab(AppTab.MODELS) }
                )
            }
        }

        if (handsFree) {
        item {
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clickable { avatarFullscreen = true }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (avatarFullscreen) {
                        Box(modifier = Modifier.fillMaxSize().background(SurfaceElevated))
                    } else {
                        AvatarView(
                            state = avatarState.name,
                            voiceLevel = voiceLevel,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Pill(text = avatarState.name, color = if (avatarState.name == "IDLE") NeonCyan else NeonPurple)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(text = "A_N companion", color = TextSecondary, fontSize = 11.sp)
                    }
                    Text(
                        text = "Expand",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    )
                }
            }
        }
        }

        item {
            Text(
                text = "Quick actions",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionTile(
                    icon = "💬",
                    label = "Chat",
                    hint = if (ready) "Ask anything" else "Needs the AI model",
                    accent = NeonPurple,
                    modifier = Modifier.weight(1f)
                ) { onOpenTab(AppTab.CHAT) }
                ActionTile(
                    icon = "👁️",
                    label = "Vision",
                    hint = "Read images and screens",
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                ) { onOpenVision() }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionTile(
                    icon = "🎤",
                    label = "Voice",
                    hint = "Talk instead of typing",
                    accent = NeonGreen,
                    modifier = Modifier.weight(1f)
                ) { onOpenTab(AppTab.CHAT) }
                ActionTile(
                    icon = "📱",
                    label = "Read screen",
                    hint = "Needs device control",
                    accent = NeonYellow,
                    modifier = Modifier.weight(1f)
                ) {
                    viewModel.readScreen()
                    onOpenTab(AppTab.TOOLS)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionTile(
                    icon = "📸",
                    label = "Screenshot",
                    hint = "Save what's on screen",
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                ) {
                    viewModel.takeScreenshot()
                    onOpenTab(AppTab.TOOLS)
                }
                ActionTile(
                    icon = "🔧",
                    label = "Tools",
                    hint = "Apps, files, screen",
                    accent = NeonPurple,
                    modifier = Modifier.weight(1f)
                ) { onOpenTab(AppTab.TOOLS) }
            }
        }

        item {
            AppCard {
                Text(
                    text = "This device",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                StatBar(
                    label = "Memory",
                    value = "%.1f / %.1f GB".format(
                        stats.ramUsedMb / 1024.0,
                        stats.ramTotalMb / 1024.0
                    ),
                    percent = stats.ramPercent,
                    color = NeonPurple
                )
                StatBar(
                    label = "Storage",
                    value = "%.0f / %.0f GB".format(stats.storageUsedGb, stats.storageTotalGb),
                    percent = if (stats.storageTotalGb <= 0.0) 0 else {
                        ((stats.storageUsedGb / stats.storageTotalGb) * 100).toInt()
                    },
                    color = NeonCyan
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Dot(color = if (stats.charging) NeonGreen else TextMuted)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = if (stats.batteryPercent >= 0) {
                            "Battery ${stats.batteryPercent}%${if (stats.charging) " · charging" else ""}"
                        } else {
                            "Battery status unavailable"
                        },
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Models: ${stats.modelStorageMb} MB",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
            }
        }

        if (activity.isNotEmpty()) {
            item {
                AppCard {
                    Text(
                        text = "Recent activity",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    activity.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = item.icon, fontSize = 15.sp)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = item.action,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(text = item.time, color = TextMuted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Everything runs on this phone. Nothing is sent to a server.",
                color = TextMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }

    if (avatarFullscreen && handsFree) {
        Dialog(onDismissRequest = { avatarFullscreen = false }) {
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(540.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AvatarView(
                        state = avatarState.name,
                        voiceLevel = voiceLevel,
                        modifier = Modifier.fillMaxSize()
                    )
                    Row(modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)) {
                        Pill(text = avatarState.name, color = NeonCyan)
                        Spacer(modifier = Modifier.size(8.dp))
                        androidx.compose.material3.TextButton(onClick = { avatarFullscreen = false }) {
                            Text("Close", color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelStatusCard(
    item: ComponentUi,
    onInstall: () -> Unit,
    onCancel: () -> Unit,
    onChat: () -> Unit,
    onDetails: () -> Unit
) {
    val state = item.state
    val installed = state == InstallState.Installed
    val accent = if (installed) NeonGreen else NeonYellow

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceElevated,
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🧠", fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (installed) "Local AI is ready" else "Set up the AI model",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${item.component.name} · ${item.component.sizeLabel}",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Pill(text = if (installed) "Installed" else "Not installed", color = accent)
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (state) {
                is InstallState.Downloading -> {
                    Text(
                        text = "${state.percent}% · ${state.downloadedBytes / 1_000_000} of " +
                            "${state.totalBytes / 1_000_000} MB · ${formatSpeed(state.bytesPerSecond)}",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = state.percent / 100f,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = NeonPurple,
                        trackColor = BorderColor
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onCancel) {
                        Text("Cancel download", color = NeonYellow)
                    }
                }

                is InstallState.Failed -> {
                    Text(text = state.reason, color = Color(0xFFFF7A7A), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onInstall,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) {
                        Text("Retry download", color = TextPrimary)
                    }
                }

                InstallState.Verifying -> {
                    Text("Finishing the download…", color = TextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = NeonPurple,
                        trackColor = BorderColor
                    )
                }

                else -> {
                    Text(
                        text = if (installed) {
                            "Ask questions, write text and explain what's on screen — all offline."
                        } else {
                            "One download (${item.component.sizeLabel}), then everything works offline. " +
                                "No account, no API key."
                        },
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (installed) {
                            Button(
                                onClick = onChat,
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                            ) {
                                Text("Start chatting", color = TextPrimary)
                            }
                            OutlinedButton(onClick = onDetails) {
                                Text("Manage", color = TextSecondary)
                            }
                        } else {
                            Button(
                                onClick = onInstall,
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                            ) {
                                Text("Install AI model", color = TextPrimary)
                            }
                            OutlinedButton(onClick = onDetails) {
                                Text("Details", color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun formatSpeed(bytesPerSecond: Long): String = when {
    bytesPerSecond <= 0L -> "starting…"
    bytesPerSecond >= 1_000_000L -> "%.1f MB/s".format(bytesPerSecond / 1_000_000.0)
    else -> "%d KB/s".format(bytesPerSecond / 1_000L)
}
