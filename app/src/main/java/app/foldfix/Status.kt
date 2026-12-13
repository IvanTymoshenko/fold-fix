package app.foldfix

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon

/** The one ongoing notification: "Cover lock is on" (with Turn off) and/or auto mode running. */
object Status {
    const val ID = 1
    private const val CHANNEL = "status"

    fun canPost(ctx: Context) =
        ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun build(ctx: Context, locked: Boolean): Notification {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, ctx.getString(R.string.channel_status), NotificationManager.IMPORTANCE_LOW).apply {
                    setShowBadge(false)
                },
            )
        }
        val p = Prefs(ctx)
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val autoOn = p.auto && !p.manual
        val title = when {
            locked && p.manual -> "Cover lock is on"
            locked -> "Cover screen until ${p.threshold}°"
            else -> "Auto mode is on"
        }
        val text = when {
            locked && p.manual -> "The inner screen stays off however far you open the phone."
            autoOn -> "Open past ${p.threshold}° and the inner screen turns on."
            else -> ""
        }
        val b = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stand)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_STATUS)
        if (locked) b.addAction(
            Notification.Action.Builder(
                Icon.createWithResource(ctx, R.drawable.ic_stand), "Turn off",
                CoverLock.pending(ctx, CoverLock.ACTION_OFF, 10),
            ).build(),
        )
        if (autoOn) b.addAction(
            Notification.Action.Builder(
                Icon.createWithResource(ctx, R.drawable.ic_stand), "Stop auto mode",
                PendingIntent.getService(
                    ctx, 11, Intent(ctx, AutoService::class.java).setAction(AutoService.ACTION_STOP),
                    PendingIntent.FLAG_IMMUTABLE,
                ),
            ).build(),
        )
        return b.build()
    }

    /** Re-post, or remove, the notification for the current state. */
    fun refresh(ctx: Context, lockedHint: Boolean? = null) {
        val locked = lockedHint ?: CoverLock.isOn(ctx)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val p = Prefs(ctx)
        when {
            p.auto -> AutoService.start(ctx) // the service owns the notification
            // Outside auto mode only a hand-made lock has a notification (a just-dropped auto
            // lock can still read as on for a moment).
            locked && p.manual && canPost(ctx) -> nm.notify(ID, build(ctx, true))
            else -> nm.cancel(ID)
        }
    }
}
