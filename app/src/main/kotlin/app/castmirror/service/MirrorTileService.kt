package app.castmirror.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import app.castmirror.ui.CastActivity

/** The quick panel tile: opens the list of TVs, or stops casting. */
class MirrorTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        showState(MirrorService.isRunning)
    }

    override fun onClick() {
        super.onClick()
        if (MirrorService.isRunning) {
            startService(MirrorService.stopIntent(this))
            showState(casting = false)
        } else if (isLocked) {
            unlockAndRun { openDeviceList() }
        } else {
            openDeviceList()
        }
    }

    private fun openDeviceList() {
        val intent = Intent(this, CastActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun showState(casting: Boolean) {
        val tile = qsTile ?: return
        tile.state = if (casting) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = if (casting) MirrorService.currentDevice else null
        tile.updateTile()
    }
}
