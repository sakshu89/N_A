package ai.antigem.A_N.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.A_N.ui.theme.BorderColor
import ai.antigem.A_N.ui.theme.DarkBackground
import ai.antigem.A_N.ui.theme.NeonPurple
import ai.antigem.A_N.ui.theme.SurfaceDark
import ai.antigem.A_N.ui.theme.SurfaceElevated
import ai.antigem.A_N.ui.theme.TextMuted
import ai.antigem.A_N.ui.theme.TextPrimary
import ai.antigem.A_N.ui.theme.TextSecondary
import ai.antigem.A_N.ui.viewmodel.MainViewModel

enum class AppTab(val label: String, val icon: String) {
    HOME("Home", "🏠"),
    CHAT("Chat", "💬"),
    MODELS("AI", "🧠"),
    TOOLS("Tools", "🔧"),
    SLOTS("Slots", "🧩"),
    SETTINGS("More", "⚙️")
}

@Composable
fun ANApp(viewModel: MainViewModel) {
    var tabName by rememberSaveable { mutableStateOf(AppTab.HOME.name) }
    var visionOpen by rememberSaveable { mutableStateOf(false) }
    val current = AppTab.values().firstOrNull { it.name == tabName } ?: AppTab.HOME

    val error by viewModel.error.collectAsState()
    val info by viewModel.info.collectAsState()
    val cameraMode by viewModel.cameraMode.collectAsState()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        val wide = maxWidth >= 720.dp

        Scaffold(
            containerColor = DarkBackground,
            bottomBar = {
                if (!wide) {
                    BottomBar(current) { selected ->
                        tabName = selected.name
                        visionOpen = false
                    }
                }
            }
        ) { padding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (wide) {
                    SideRail(current) { selected ->
                        tabName = selected.name
                        visionOpen = false
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (cameraMode) {
                        CameraScreen(viewModel, onClose = { /* VM closes it */ })
                    } else if (visionOpen) {
                        VisionScreen(viewModel, onBack = { visionOpen = false })
                    } else {
                        when (current) {
                            AppTab.HOME -> HomeScreen(
                                viewModel = viewModel,
                                onOpenTab = { tabName = it.name },
                                onOpenVision = { visionOpen = true }
                            )
                            AppTab.CHAT -> ChatScreen(viewModel)
                            AppTab.MODELS -> ModelsScreen(viewModel)
                            AppTab.TOOLS -> ToolsScreen(viewModel)
                            AppTab.SLOTS -> SlotsScreen(viewModel)
                            AppTab.SETTINGS -> SettingsScreen(viewModel)
                        }
                    }
                }
            }
        }
    }

    error?.let { message ->
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = { Text("A_N", color = TextPrimary) },
            text = { Text(message, color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearError() }) {
                    Text("OK", color = NeonPurple)
                }
            }
        )
    }

    info?.let { message ->
        AlertDialog(
            onDismissRequest = { viewModel.clearInfo() },
            title = { Text("A_N", color = TextPrimary) },
            text = { Text(message, color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearInfo() }) {
                    Text("OK", color = NeonPurple)
                }
            }
        )
    }

    val pending by viewModel.pendingAction.collectAsState()
    pending?.let { action ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelPendingAction() },
            title = { Text(action.title, color = TextPrimary) },
            text = { Text("${action.detail}\n\nThis will act outside A_N. Send it?", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmPendingAction() }) {
                    Text("Send", color = NeonPurple)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelPendingAction() }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun BottomBar(current: AppTab, onSelect: (AppTab) -> Unit) {
    Surface(color = SurfaceDark, modifier = Modifier.fillMaxWidth()) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BorderColor)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTab.values().forEach { tab ->
                    NavButton(tab = tab, selected = tab == current) { onSelect(tab) }
                }
            }
        }
    }
}

@Composable
private fun SideRail(current: AppTab, onSelect: (AppTab) -> Unit) {
    Surface(color = SurfaceDark, modifier = Modifier.fillMaxHeight().width(96.dp)) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = "🐧", fontSize = 26.sp, modifier = Modifier.padding(bottom = 12.dp))
            AppTab.values().forEach { tab ->
                NavButton(tab = tab, selected = tab == current, wide = true) { onSelect(tab) }
            }
        }
    }
}

@Composable
private fun NavButton(tab: AppTab, selected: Boolean, wide: Boolean = false, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .then(if (wide) Modifier.fillMaxWidth().padding(vertical = 8.dp) else Modifier.padding(horizontal = 14.dp, vertical = 4.dp)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = tab.icon, fontSize = if (selected) 21.sp else 19.sp)
        Text(
            text = tab.label,
            fontSize = 10.sp,
            color = if (selected) NeonPurple else TextSecondary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

// ---------------------------------------------------------------------------
// Shared building blocks
// ---------------------------------------------------------------------------

@Composable
fun ScreenHeader(title: String, subtitle: String? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            if (subtitle != null) {
                Text(text = subtitle, fontSize = 12.sp, color = TextSecondary)
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    padding: Int = 16,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceElevated,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(padding.dp), content = content)
    }
}

@Composable
fun Pill(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(20.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun Dot(color: Color) {
    Box(
        modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun StatBar(label: String, value: String, percent: Int, color: Color) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(text = label, fontSize = 12.sp, color = TextSecondary, modifier = Modifier.weight(1f))
            Text(text = value, fontSize = 12.sp, color = TextPrimary)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(BorderColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((percent.coerceIn(0, 100)) / 100f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun ActionTile(
    icon: String,
    label: String,
    hint: String,
    accent: Color = NeonPurple,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = SurfaceElevated,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = icon, fontSize = 17.sp)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(text = hint, color = TextMuted, fontSize = 10.sp, maxLines = 2)
        }
    }
}

@Composable
fun CenteredHint(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = TextSecondary,
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().padding(24.dp)
    )
}

@Composable
fun KeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.sp, color = TextSecondary, modifier = Modifier.weight(1f))
        Text(text = value, fontSize = 12.sp, color = TextPrimary)
    }
}
