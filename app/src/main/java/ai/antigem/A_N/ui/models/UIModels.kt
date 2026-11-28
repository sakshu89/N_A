package ai.antigem.A_N.ui.models

import ai.antigem.A_N.deps.AiComponent
import ai.antigem.A_N.deps.InstallState

data class NavItem(
    val icon: String,
    val label: String,
    val route: String
)

data class ChatMessage(
    val id: String,
    val sender: Sender,
    val text: String,
    val timestamp: String,
    val imageUrl: String? = null,
    val status: MessageStatus = MessageStatus.Done
)

enum class Sender {
    User, Assistant
}

enum class MessageStatus {
    Done, Typing, Error
}

data class CardData(
    val title: String,
    val subtitle: String,
    val imageUrl: String? = null,
    val actionText: String? = null
)

data class QuickControl(
    val icon: String,
    val label: String,
    val color: String
)

data class CurrentTask(
    val appName: String,
    val action: String,
    val status: String
)

data class ModelInfo(
    val label: String,
    val value: String,
    val detail: String?,
    val icon: String
)

data class RecentActivity(
    val time: String,
    val action: String,
    val icon: String
)

data class SystemStatus(
    val ramUsed: String,
    val ramTotal: String,
    val ramPercent: Int,
    val storageUsed: String,
    val storageTotal: String,
    val storagePercent: Int,
    val batteryPercent: Int,
    val batteryTime: String
)

data class ComponentUi(
    val component: AiComponent,
    val state: InstallState
)

data class DeviceStats(
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val storageUsedGb: Double = 0.0,
    val storageTotalGb: Double = 0.0,
    val batteryPercent: Int = -1,
    val charging: Boolean = false,
    val modelStorageMb: Long = 0L
) {
    val ramPercent: Int
        get() = if (ramTotalMb <= 0L) 0 else ((ramUsedMb * 100) / ramTotalMb).toInt().coerceIn(0, 100)
}

/** States driving the holographic avatar. Mirrors avatar/avatar.js. */
enum class AvatarState {
    IDLE, LISTENING, THINKING, PROCESSING, SPEAKING, EXTREME
}
