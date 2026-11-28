package ai.antigem.A_N.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.A_N.ui.theme.*
import ai.antigem.A_N.ui.models.*
import ai.antigem.A_N.ui.viewmodel.MainViewModel
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke

@Composable
fun HomeScreen(viewModel: MainViewModel) {
    val chatMessages by viewModel.chatMessages.collectAsState()
    val isProcessing by viewModel.isProcessing.collectAsState()
    val systemStatus by viewModel.systemStatus.collectAsState()
    val swarmModules by viewModel.swarmModules.collectAsState()
    val recentActivity by viewModel.recentActivity.collectAsState()
    val modelInfo by viewModel.modelInfo.collectAsState()
    val memoryUsagePercent by viewModel.memoryUsagePercent.collectAsState()
    val error by viewModel.error.collectAsState()

    var selectedTab by remember { mutableStateOf("home") }
    var selectedNav by remember { mutableStateOf("chat") }
    var inputText by remember { mutableStateOf("") }

    val navItems = listOf(
        NavItem("💬", "Chat", "chat"),
        NavItem("👁️", "Vision", "vision"),
        NavItem("🎤", "Voice", "voice"),
        NavItem("🔧", "Tools", "tools"),
        NavItem("📱", "Apps", "apps"),
        NavItem("🧠", "Memory", "memory"),
        NavItem("📁", "Files", "files"),
        NavItem("🌐", "Browser", "browser"),
        NavItem("⚡", "Automation", "automation"),
        NavItem("⚙️", "Settings", "settings"),
    )

    val quickControls = listOf(
        QuickControl("📸", "Screenshot", "0xFF6C5ECF"),
        QuickControl("🎥", "Record Screen", "0xFF00D4FF"),
        QuickControl("🎤", "Voice Mode", "0xFF00FF88"),
        QuickControl("🌙", "Dark Mode", "0xFF6C5ECF"),
        QuickControl("🔔", "Do Not Disturb", "0xFFFFD700"),
        QuickControl("🔋", "Power Saver", "0xFF00FF88"),
    )

    val currentTasks = listOf(
        CurrentTask("YouTube", "Playing", "Playing")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Top header
        TopHeader()

        // Main content
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Left navigation sidebar
            NavigationSidebar(navItems, selectedNav) { selectedNav = it }

            // Main content area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                // Hero banner
                HeroBanner()

                // AI Swarm Modules
                SwarmModulesSection(swarmModules)

                // Chat area
                ChatSection(chatMessages, isProcessing, inputText, onInputChange = { inputText = it },
                    onSend = { viewModel.sendMessage(it); inputText = "" },
                    onAction = { viewModel.executeChatAction(it) }
                )
            }

            // Right panel
            RightPanel(quickControls, modelInfo, recentActivity, systemStatus, memoryUsagePercent,
                onQuickControl = { viewModel.executeQuickControl(it) }
            )
        }

        // Bottom system status
        BottomSystemStatus(systemStatus)

        // Bottom navigation bar
        BottomNavigationBar(selectedTab) { selectedTab = it }
    }

    // Show error if any
    error?.let { errorMsg ->
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = { Text("Error", color = TextPrimary) },
            text = { Text(errorMsg, color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearError() }) {
                    Text("OK", color = NeonPurple)
                }
            }
        )
    }
}

@Composable
fun TopHeader() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp),
        color = DarkBackground
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: App logo + name
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "🐧", fontSize = 32.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Linux Assistant",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Your Local AI Swarm • 100% Free • Offline Ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Center: Status pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill("GT 6T | 8GB + 8GB SWAP", NeonGreen)
                StatusPill("Ultra Mode", NeonYellow)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(NeonGreen)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Online", style = MaterialTheme.typography.bodySmall, color = NeonGreen)
                }
            }

            // Right: Icons
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = TextSecondary
                )
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = "Notifications",
                    tint = TextSecondary
                )
            }
        }
    }
}

@Composable
fun StatusPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun NavigationSidebar(navItems: List<NavItem>, selected: String, onSelect: (String) -> Unit) {
    Surface(
        modifier = Modifier.width(200.dp).fillMaxHeight(),
        color = SurfaceDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            navItems.forEach { item ->
                NavItemRow(item, selected == item.route) { onSelect(item.route) }
            }
        }
    }
}

@Composable
fun NavItemRow(item: NavItem, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = if (isSelected) NeonPurple.copy(alpha = 0.2f) else Color.Transparent,
        border = if (isSelected) BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f)) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = item.icon, fontSize = 18.sp)
            Text(
                text = item.label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isSelected) NeonPurple else TextSecondary
            )
        }
    }
}

@Composable
fun HeroBanner() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .padding(16.dp),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceElevated
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(NeonPurple.copy(alpha = 0.3f), NeonCyan.copy(alpha = 0.1f))
                    )
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(NeonPurple.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🐧", fontSize = 32.sp)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hello, I'm Linux ✨",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Your intelligent local assistant. Ask me anything, control your device, or explore the web!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Button(
                onClick = {},
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = "What can I do?", color = TextPrimary)
            }
        }
    }
}

@Composable
fun SwarmModulesSection(modules: List<SwarmModule>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "AI Swarm Modules",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NeonGreen.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "Active",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonGreen,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(modules) { module ->
                SwarmModuleCard(module)
            }
        }
    }
}

@Composable
fun SwarmModuleCard(module: SwarmModule) {
    Surface(
        modifier = Modifier
            .width(140.dp)
            .height(100.dp),
        shape = RoundedCornerShape(12.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, Color(AndroidColor.parseColor(module.color)).copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = module.icon, fontSize = 16.sp)
                Text(
                    text = module.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(AndroidColor.parseColor(module.color))
                )
            }
            Column {
                Text(
                    text = module.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = module.hardware,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
fun ChatSection(
    messages: List<ChatMessage>,
    isProcessing: Boolean,
    inputText: String,
    onInputChange: (String) -> Unit,
    onSend: (String) -> Unit,
    onAction: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(horizontal = 16.dp)
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { message ->
                ChatMessageBubble(message)
            }
            if (isProcessing) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = NeonPurple,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Thinking...",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Input bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceElevated,
            border = BorderStroke(1.dp, BorderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Attach",
                    tint = TextMuted
                )
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                    decorationBox = { innerTextField ->
                        if (inputText.isEmpty()) {
                            Text(
                                text = "Type your command...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                        innerTextField()
                    }
                )
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send",
                    tint = NeonPurple,
                    modifier = Modifier.clickable {
                        if (inputText.isNotBlank()) {
                            onSend(inputText)
                        }
                    }
                )
            }
        }

        // Bottom action buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionButton("🔍", "Search Web") { onAction("Search Web") }
            ActionButton("📸", "Take Screenshot") { onAction("Take Screenshot") }
            ActionButton("📱", "Open App") { onAction("Open App") }
            ActionButton("⚙️", "Settings") { onAction("Settings") }
        }
    }
}

@Composable
fun ChatMessageBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.sender == Sender.User) Arrangement.End else Arrangement.Start
    ) {
        if (message.sender == Sender.Assistant) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(NeonPurple.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🐧", fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = 300.dp),
            horizontalAlignment = if (message.sender == Sender.User) Alignment.End else Alignment.Start
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (message.sender == Sender.User) ChatUserBubble else ChatAssistantBubble
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(12.dp)
                )
            }

            message.card?.let { card ->
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceElevated
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = card.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text(text = card.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        card.actionText?.let { action ->
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {},
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(text = action, color = TextPrimary)
                            }
                        }
                    }
                }
            }

            Text(
                text = message.timestamp,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        if (message.sender == Sender.User) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(NeonPurple),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "U", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ActionButton(icon: String, label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderColor),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = icon, fontSize = 14.sp)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
fun RightPanel(
    quickControls: List<QuickControl>,
    modelInfo: List<ModelInfo>,
    recentActivity: List<RecentActivity>,
    systemStatus: SystemStatus,
    memoryUsagePercent: Int,
    onQuickControl: (QuickControl) -> Unit
) {
    Surface(
        modifier = Modifier.width(300.dp).fillMaxHeight(),
        color = SurfaceDark
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Quick Controls
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceElevated
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Quick Controls",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickControls) { control ->
                                QuickControlButton(control) { onQuickControl(control) }
                            }
                        }
                    }
                }
            }

            // Current Tasks
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceElevated
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Current Tasks",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "1 Running",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonGreen
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "▶️", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "YouTube", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text(text = "Playing", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            IconButton(onClick = {}) {
                                Icon(Icons.Default.Pause, contentDescription = "Pause", tint = TextSecondary)
                            }
                        }
                    }
                }
            }

            // Memory Usage
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceElevated
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Memory Usage",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier.size(80.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                progress = memoryUsagePercent / 100f,
                                modifier = Modifier.size(80.dp),
                                color = NeonPurple,
                                strokeWidth = 8.dp
                            )
                            Text(
                                text = "$memoryUsagePercent%",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "RAM: ${systemStatus.ramUsed} / ${systemStatus.ramTotal}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Model Info
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceElevated
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Model Info",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        modelInfo.forEach { info ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = info.icon, fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = info.label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text(text = info.value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    info.detail?.let { detail ->
                                        Text(text = detail, style = MaterialTheme.typography.labelSmall, color = NeonGreen)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Activity
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceElevated
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Recent Activity",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        recentActivity.forEach { activity ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = activity.icon, fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = activity.action, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                                Text(text = activity.time, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickControlButton(control: QuickControl, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(60.dp).clickable(onClick = onClick)
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = Color(AndroidColor.parseColor(control.color)).copy(alpha = 0.2f),
            border = BorderStroke(1.dp, Color(AndroidColor.parseColor(control.color)).copy(alpha = 0.5f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = control.icon, fontSize = 20.sp)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = control.label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
fun BottomSystemStatus(status: SystemStatus) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp),
        color = SurfaceDark
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(NeonGreen)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "All Systems Healthy",
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonGreen
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Text(
                    text = "RAM: ${status.ramUsed} / ${status.ramTotal} (${status.ramPercent}%)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "Storage: ${status.storageUsed} / ${status.storageTotal} (${status.storagePercent}%)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "Battery: ${status.batteryPercent}% • ${status.batteryTime}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun BottomNavigationBar(selected: String, onSelect: (String) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp),
        color = SurfaceDark
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val items = listOf(
                "🏠" to "Home",
                "🔍" to "Search",
                "⚡" to "Shortcuts",
                "🕐" to "History",
                "✨" to "Discover",
                "⋯" to "More"
            )

            items.forEachIndexed { index, (icon, label) ->
                if (index == 3) {
                    Surface(
                        modifier = Modifier.size(56.dp),
                        shape = CircleShape,
                        color = NeonPurple,
                        shadowElevation = 8.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = icon, fontSize = 24.sp)
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onSelect(label.lowercase()) }
                    ) {
                        Text(text = icon, fontSize = 20.sp)
                        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}