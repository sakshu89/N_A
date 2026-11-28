package ai.antigem.A_N.service

import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick Settings tile: one swipe to start/stop the hands-free companion. */
class ANTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = if (enabled) "Ultron on" else "Ultron off"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, ai.antigem.A_N.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("toggle_handsfree", true)
        }
        startActivityAndCollapse(intent)
    }

    companion object {
        @Volatile
        var enabled: Boolean = false
    }
}
