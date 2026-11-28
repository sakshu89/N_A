package ai.antigem.A_N.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.app.Notification

/**
 * Reads notification text so hands-free mode can tell you what just arrived.
 * Only enabled by the user in Android settings; nothing is uploaded.
 */
class ANNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (text.isBlank() && title.isBlank()) return
        val line = if (title.isBlank() || title == text) "[$pkg] $text" else "[$pkg] $title: $text"
        synchronized(history) {
            history.add(0, line)
            if (history.size > 30) history.removeAt(history.size - 1)
        }
        last = line
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {}

    companion object {
        @Volatile
        var last: String? = null

        val history: MutableList<String> = ArrayList()

        fun recent(limit: Int = 5): String = synchronized(history) {
            history.take(limit).joinToString("\n").ifBlank { "No notifications captured yet." }
        }

        fun clear() {
            synchronized(history) { history.clear() }
            last = null
        }
    }
}
