package app.foldfix

import android.app.Activity
import android.os.Bundle

/**
 * Invisible: the system only lets the top app hold or drop a device state, so this comes to the
 * top for a moment, switches, and closes. Started by the tile, the notification and auto mode.
 */
class SwitchActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
    }

    override fun onResume() {
        super.onResume()
        CoverLock.applyOnTop(this, intent.action ?: CoverLock.ACTION_TOGGLE, intent.getBooleanExtra(CoverLock.EXTRA_AUTO, false))
        finish()
        overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
    }
}
