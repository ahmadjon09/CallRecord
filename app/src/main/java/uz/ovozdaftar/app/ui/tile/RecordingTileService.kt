package uz.ovozdaftar.app.ui.tile

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import uz.ovozdaftar.app.MainActivity
import uz.ovozdaftar.app.R

/** The tile opens the app; it does not silently start a microphone service from the background. */
class RecordingTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            label = getString(R.string.tile_label)
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(android.app.PendingIntent.getActivity(
                this,
                0,
                intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            ))
        } else {
            // Android versions before API 34 only provide the Intent overload.
            collapseOnPre34(intent)
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun collapseOnPre34(intent: Intent) {
        @Suppress("DEPRECATION")
        startActivityAndCollapse(intent)
    }
}
