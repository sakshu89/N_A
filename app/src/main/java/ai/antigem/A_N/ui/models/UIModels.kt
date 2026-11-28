package ai.antigem.A_N.ui.models

data class NavItem(
    val icon: String,
    val label: String,
    val route: String
)

data class SwarmModule(
    val name: String,
    val subtitle: String,
    val hardware: String,
    val icon: String,
    val color: String
)

data class ChatMessage(
    val id: String,
    val sender: Sender, // "user" or "assistant"
    val text: String,
    val timestamp: String,
    val imageUrl: String? = null,
    val card: CardData? = null,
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