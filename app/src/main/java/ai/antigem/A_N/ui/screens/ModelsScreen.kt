package ai.antigem.A_N.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.A_N.deps.ComponentKind
import ai.antigem.A_N.deps.InstallState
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
fun ModelsScreen(viewModel: MainViewModel) {
    val components by viewModel.components.collectAsState()
    val stats by viewModel.deviceStats.collectAsState()

    val downloadable = components.filter { it.component.kind == ComponentKind.DOWNLOAD }
    val missing = downloadable.filter { it.state !is InstallState.Installed && it.state !is InstallState.Downloading }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(
                title = "AI components",
                subtitle = "What this app needs, and what is already here"
            )
        }

        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Model storage",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${stats.modelStorageMb} MB used by A_N",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Pill(text = "On device", color = NeonGreen)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Models live in this app's private storage. Nothing is uploaded, " +
                        "and you can delete a model at any time to free the space.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
                if (missing.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.installAll() },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) {
                        Text("Install everything missing", color = TextPrimary)
                    }
                }
            }
        }

        items(components, key = { it.component.id }) { item ->
            ComponentCard(
                item = item,
                onInstall = { viewModel.install(item.component) },
                onCancel = { viewModel.cancelInstall(item.component) },
                onDelete = { viewModel.deleteModel(item.component) }
            )
        }

        item {
            AppCard {
                Text(
                    text = "How this works",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• Downloads resume where they stopped if the connection drops.\n" +
                        "• The chat model is a single 520 MB file. Wi-Fi is recommended.\n" +
                        "• OCR and voice use what Android already provides, so there is nothing to download.\n" +
                        "• If a model is deleted, the app tells you instead of pretending to answer.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun ComponentCard(
    item: ComponentUi,
    onInstall: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    val state = item.state
    val accent = when {
        state is InstallState.Installed -> NeonGreen
        state is InstallState.Downloading -> NeonPurple
        state is InstallState.Failed -> Color(0xFFFF7A7A)
        else -> NeonYellow
    }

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
                        .background(accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = item.component.icon, fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.size(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.component.name,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = item.component.role,
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Pill(text = statusLabel(item), color = accent)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.component.description,
                color = TextSecondary,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (item.component.kind == ComponentKind.DOWNLOAD) {
                        item.component.sizeLabel
                    } else if (item.component.kind == ComponentKind.BUNDLED) {
                        "Bundled"
                    } else {
                        "Provided by Android"
                    },
                    color = TextMuted,
                    fontSize = 11.sp
                )
                if (item.component.license.isNotEmpty()) {
                    Text(text = "  ·  ${item.component.license}", color = TextMuted, fontSize = 11.sp)
                }
            }

            when (state) {
                is InstallState.Downloading -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = state.percent / 100f,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = NeonPurple,
                        trackColor = BorderColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${state.percent}% · ${state.downloadedBytes / 1_000_000} of " +
                                "${state.totalBytes / 1_000_000} MB · ${formatSpeed(state.bytesPerSecond)}",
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
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = state.reason, color = Color(0xFFFF9A9A), fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row {
                        Button(
                            onClick = onInstall,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                        ) {
                            Text("Resume", color = TextPrimary, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                        TextButton(onClick = onDelete) {
                            Text("Delete partial file", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                InstallState.Verifying -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = NeonPurple,
                        trackColor = BorderColor
                    )
                    Text(
                        text = "Verifying the file…",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                InstallState.Installed -> {
                    if (item.component.kind == ComponentKind.DOWNLOAD) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(onClick = onDelete) {
                            Text("Delete model", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                else -> {
                    if (item.component.kind == ComponentKind.DOWNLOAD) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onInstall,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                        ) {
                            Text("Install · ${item.component.sizeLabel}", color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

private fun statusLabel(item: ComponentUi): String = when (val state = item.state) {
    is InstallState.Downloading -> "${state.percent}%"
    is InstallState.Verifying -> "Verifying"
    is InstallState.Installed -> when (item.component.kind) {
        ComponentKind.DOWNLOAD -> "Installed"
        ComponentKind.BUNDLED -> "Built in"
        ComponentKind.SYSTEM -> "System"
    }
    is InstallState.Failed -> "Failed"
    else -> "Missing"
}
