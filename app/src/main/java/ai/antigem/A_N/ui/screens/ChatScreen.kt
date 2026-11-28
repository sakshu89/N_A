package ai.antigem.A_N.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import ai.antigem.A_N.deps.InstallState
import ai.antigem.A_N.deps.ModelCatalog
import ai.antigem.A_N.ui.models.ChatMessage
import ai.antigem.A_N.ui.models.MessageStatus
import ai.antigem.A_N.ui.models.Sender
import ai.antigem.A_N.ui.theme.BorderColor
import ai.antigem.A_N.ui.theme.ChatAssistantBubble
import ai.antigem.A_N.ui.theme.NeonCyan
import ai.antigem.A_N.ui.theme.NeonGreen
import ai.antigem.A_N.ui.theme.NeonPurple
import ai.antigem.A_N.ui.theme.NeonYellow
import ai.antigem.A_N.ui.theme.SurfaceDark
import ai.antigem.A_N.ui.theme.SurfaceElevated
import ai.antigem.A_N.ui.theme.TextMuted
import ai.antigem.A_N.ui.theme.TextPrimary
import ai.antigem.A_N.ui.theme.TextSecondary
import ai.antigem.A_N.ui.viewmodel.MainViewModel

@Composable
fun ChatScreen(viewModel: MainViewModel) {
    val messages by viewModel.chatMessages.collectAsState()
    val processing by viewModel.isProcessing.collectAsState()
    val components by viewModel.components.collectAsState()
    val listening by viewModel.voiceListening.collectAsState()
    val partial by viewModel.voicePartial.collectAsState()

    val context = LocalContext.current
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }

    val chatModel = components.firstOrNull { it.component.id == ModelCatalog.CHAT_MODEL.id }
    val installed = chatModel?.state == InstallState.Installed

    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoice()
        } else {
            viewModel.showError("Microphone permission is needed for voice input. You can grant it in Android settings.")
        }
    }

    val lastLength = messages.lastOrNull()?.text?.length ?: 0
    LaunchedEffect(messages.size, lastLength) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Chat",
            subtitle = if (installed) "On-device · private" else "AI model not installed"
        ) {
            TextButton(onClick = { viewModel.newChat() }) {
                Text("New", color = NeonCyan)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                MessageBubble(message)
            }

            if (!installed && chatModel != null) {
                item {
                    ChatInstallCard(
                        item = chatModel,
                        onInstall = { viewModel.install(chatModel.component) },
                        onCancel = { viewModel.cancelInstall(chatModel.component) }
                    )
                }
            }

            if (installed && messages.size <= 1) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Try one of these",
                            color = TextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        listOf(
                            "Explain what a neural network is in simple words",
                            "Write a short, polite email asking for a meeting",
                            "Give me three ideas to save battery on my phone"
                        ).forEach { suggestion ->
                            Surface(
                                color = SurfaceElevated,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.clickable {
                                    if (!processing) viewModel.sendMessage(suggestion)
                                }
                            ) {
                                Text(
                                    text = suggestion,
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (listening) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceElevated)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Dot(color = NeonGreen)
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = partial.ifBlank { "Listening… speak now" },
                    color = if (partial.isBlank()) TextSecondary else TextPrimary,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { viewModel.stopVoice() }) {
                    Text("Stop", color = NeonYellow)
                }
            }
        }

        InputBar(
            value = input,
            onValueChange = { input = it },
            enabled = installed,
            processing = processing,
            listening = listening,
            onSend = {
                val text = input.trim()
                if (text.isNotEmpty()) {
                    input = ""
                    viewModel.sendMessage(text)
                }
            },
            onStop = { viewModel.stopGeneration() },
            onMic = {
                if (listening) {
                    viewModel.stopVoice()
                } else {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) viewModel.startVoice() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        )
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val fromUser = message.sender == Sender.User
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = when {
                fromUser -> NeonPurple
                message.status == MessageStatus.Error -> Color(0xFF3A1A1A)
                else -> ChatAssistantBubble
            },
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (fromUser) 16.dp else 4.dp,
                bottomEnd = if (fromUser) 4.dp else 16.dp
            ),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (message.status == MessageStatus.Typing && message.text.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            color = NeonCyan,
                            strokeWidth = 1.5.dp
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Thinking…", color = TextSecondary, fontSize = 12.sp)
                    }
                } else {
                    Text(
                        text = message.text,
                        color = if (message.status == MessageStatus.Error) Color(0xFFFFB4B4) else TextPrimary,
                        fontSize = 14.sp
                    )
                }
                if (message.status == MessageStatus.Typing && message.text.isNotEmpty()) {
                    Text(text = "▍", color = NeonCyan, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ChatInstallCard(
    item: ai.antigem.A_N.ui.models.ComponentUi,
    onInstall: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Install the AI model to continue",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${item.component.name} · ${item.component.sizeLabel} · runs offline",
                color = TextSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            when (val state = item.state) {
                is InstallState.Downloading -> {
                    LinearProgressIndicator(
                        progress = state.percent / 100f,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = NeonPurple,
                        trackColor = BorderColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${state.percent}% · ${formatSpeed(state.bytesPerSecond)}",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onCancel) {
                            Text("Cancel", color = NeonYellow, fontSize = 12.sp)
                        }
                    }
                }

                is InstallState.Failed -> {
                    Text(text = state.reason, color = Color(0xFFFF9A9A), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onInstall,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) {
                        Text("Retry", color = TextPrimary)
                    }
                }

                else -> {
                    Button(
                        onClick = onInstall,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) {
                        Text("Install AI model", color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun InputBar(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    processing: Boolean,
    listening: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onMic: () -> Unit
) {
    Surface(color = SurfaceDark) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BorderColor)
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Surface(
                    color = if (listening) NeonGreen.copy(alpha = 0.2f) else SurfaceElevated,
                    shape = CircleShape,
                    modifier = Modifier.size(44.dp).clickable(onClick = onMic)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = if (listening) "■" else "🎤", fontSize = 16.sp)
                    }
                }
                Spacer(modifier = Modifier.size(8.dp))
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = if (enabled) "Ask A_N…" else "Install the model first",
                                color = TextMuted,
                                fontSize = 13.sp
                            )
                        },
                        maxLines = 4,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = TextPrimary,
                            fontSize = 14.sp
                        ),
                        shape = RoundedCornerShape(22.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { if (enabled && !processing) onSend() })
                    )
                }
                Spacer(modifier = Modifier.size(8.dp))
                Surface(
                    color = if (processing) NeonYellow else NeonPurple,
                    shape = CircleShape,
                    modifier = Modifier.size(44.dp).clickable {
                        if (processing) onStop() else if (enabled) onSend()
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (processing) {
                            Text(text = "■", color = TextPrimary, fontSize = 14.sp)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Send",
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
