package app.foldfix

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        DeviceStates.start(this)
        DeviceStates.addListener { LockTileService.refresh(this) }
    }
}

/** After a reboot the system has forgotten the lock; after an update, restart auto mode. */
class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val p = Prefs(ctx)
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) p.manual = false
        if (p.auto) AutoService.start(ctx)
        Status.refresh(ctx)
        LockTileService.refresh(ctx)
        Updater.maybeCheckInBackground(ctx)
    }
}
