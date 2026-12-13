package app.foldfix

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Debug only: `am broadcast -n <pkg>/app.foldfix.DebugReceiver --ef fake_angle 140` stands in for the hinge. */
class DebugReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        ctx.startForegroundService(Intent(ctx, AutoService::class.java).putExtra("fake_angle", i.getFloatExtra("fake_angle", 0f)))
    }
}
