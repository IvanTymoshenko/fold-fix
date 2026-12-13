package app.foldfix

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log

/**
 * "Cover lock": keep only the cover screen on, however far the phone is opened.
 * The system only takes the request from the top app, so every switch goes through
 * [SwitchActivity] (invisible, on top for a moment) unless we're already on top.
 */
object CoverLock {
    const val ACTION_ON = "app.foldfix.ON"
    const val ACTION_OFF = "app.foldfix.OFF"
    const val ACTION_TOGGLE = "app.foldfix.TOGGLE"
    /** Extra: the switch comes from auto mode (doesn't touch [Prefs.manual]). */
    const val EXTRA_AUTO = "auto"

    fun isOn(ctx: Context): Boolean {
        DeviceStates.start(ctx)
        return DeviceStates.current >= 0 && DeviceStates.current == DeviceStates.coverState(ctx)
    }

    /** Called while our app is on top. Returns true if the system took it. */
    fun applyOnTop(ctx: Context, action: String, auto: Boolean): Boolean {
        val p = Prefs(ctx)
        val on = when (action) {
            ACTION_ON -> true
            ACTION_OFF -> false
            else -> !isOn(ctx)
        }
        val ok = if (on) DeviceStates.request(ctx, DeviceStates.coverState(ctx)) else DeviceStates.cancel(ctx)
        Log.i(TAG, "cover lock ${if (on) "on" else "off"} (auto=$auto) ok=$ok")
        if (ok && !auto) p.manual = on
        Status.refresh(ctx, lockedHint = if (ok) on else null)
        LockTileService.refresh(ctx)
        return ok
    }

    fun intent(ctx: Context, action: String, auto: Boolean = false): Intent =
        Intent(ctx, SwitchActivity::class.java).setAction(action).putExtra(EXTRA_AUTO, auto)
            // NO_USER_ACTION: without it the app underneath (a video player) thinks the user left
            // it and drops into a floating picture-in-picture window.
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION,
            )

    fun pending(ctx: Context, action: String, code: Int): PendingIntent =
        PendingIntent.getActivity(ctx, code, intent(ctx, action), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    /** From the background (auto mode): needs "Display over other apps" to start an activity. */
    fun switchFromBackground(ctx: Context, on: Boolean): Boolean {
        if (!Settings.canDrawOverlays(ctx)) return false
        return runCatching { ctx.startActivity(intent(ctx, if (on) ACTION_ON else ACTION_OFF, auto = true)); true }
            .getOrElse { Log.w(TAG, "background switch failed", it); false }
    }
}
