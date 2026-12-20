package app.foldfix

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        DeviceStates.start(this)
        var last = -1
        DeviceStates.addListener { state ->
            val p = Prefs(this)
            val cover = DeviceStates.coverState(this)
            // The system dropped a hand-made lock (folding the phone does that) or it went while we
            // weren't running: forget it, or auto mode would keep waiting for it to be turned off.
            if (p.manual && state != cover && (last == cover || (last == -1 && !DeviceStates.requested))) {
                Log.i(TAG, "hand-made lock gone (state $last → $state)")
                p.manual = false
                Status.refresh(this)
            }
            last = state
            LockTileService.refresh(this)
        }
        UpdateJob.schedule(this)
    }
}

/** After a reboot or an update, restart auto mode. */
class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val p = Prefs(ctx)
        // No resetting Prefs.manual here: ColorOS also sends BOOT_COMPLETED on the first start after
        // a force-stop, while the lock may still be on. App's state listener forgets a lock that's gone.
        if (p.auto) AutoService.start(ctx)
        Status.refresh(ctx)
        LockTileService.refresh(ctx)
        Updater.maybeCheckInBackground(ctx)
    }
}
