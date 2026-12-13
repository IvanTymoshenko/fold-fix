package app.foldfix

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick Settings tile: cover lock on/off. */
class LockTileService : TileService() {
    companion object {
        fun refresh(ctx: Context) {
            runCatching { requestListeningState(ctx, ComponentName(ctx, LockTileService::class.java)) }
        }
    }

    private val listener: (Int) -> Unit = { update() }

    override fun onStartListening() {
        DeviceStates.start(this)
        DeviceStates.addListener(listener)
        update()
    }

    override fun onStopListening() = DeviceStates.removeListener(listener)

    override fun onClick() {
        // Only the top app may switch, so hand it to the invisible SwitchActivity.
        startActivityAndCollapse(CoverLock.pending(this, CoverLock.ACTION_TOGGLE, 1))
    }

    private fun update() {
        val tile = qsTile ?: return
        val p = Prefs(this)
        val on = CoverLock.isOn(this)
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_label)
        tile.subtitle = when {
            on && p.manual -> "On"
            on -> "Auto · ${p.threshold}°"
            p.auto -> "Auto"
            else -> "Off"
        }
        tile.updateTile()
    }
}
