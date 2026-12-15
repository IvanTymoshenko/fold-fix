package app.foldfix

import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.Log

/**
 * Auto mode: follows the hinge angle. Below the threshold the cover lock is held (so opening the
 * phone a little keeps the cover screen); past it the lock is dropped and the inner screen takes over.
 * A hand-made lock ([Prefs.manual]) wins: auto mode leaves it alone.
 */
class AutoService : Service() {
    companion object {
        const val ACTION_STOP = "app.foldfix.STOP_AUTO"
        /** Degrees below the threshold before the lock comes back, so it doesn't flicker at the edge. */
        const val HYSTERESIS = 8
        private const val RETRY_MS = 1500L
        /**
         * A lock waits until the hinge has been still this long. Opening (or folding) fast then
         * never locks on the way: one screen switch instead of two, like without the app.
         */
        const val SETTLE_MS = 200L
        /** Moves smaller than this count as still (sensor noise, a hand holding the phone). */
        const val STILL_DEGREES = 3f
        /**
         * At or below this the phone is shut: the cover screen is on anyway, so no lock. Holding it
         * there keeps the phone in SUB_SCREEN_ONLY instead of CLOSED, and the ColorOS camera then
         * shows a mirrored preview.
         */
        const val CLOSED_ANGLE = 5f

        fun start(ctx: Context) {
            runCatching { ctx.startForegroundService(Intent(ctx, AutoService::class.java)) }
                .onFailure { Log.w(TAG, "can't start auto mode", it) }
        }

        fun stop(ctx: Context) = ctx.stopService(Intent(ctx, AutoService::class.java))

        /** Pure decision, for tests: true = lock, false = unlock, null = leave it. */
        fun decide(angle: Float, locked: Boolean, threshold: Int): Boolean? = when {
            angle <= CLOSED_ANGLE -> if (locked) false else null
            !locked && angle < threshold - HYSTERESIS -> true
            locked && angle > threshold -> false
            else -> null
        }

        /**
         * Ms to wait before trying [want] (0 = go now). Only the same switch again waits: that's the
         * retry guard. The opposite one goes at once, or opening fast would lock at 6° and then keep
         * the inner screen off for [RETRY_MS] after the phone is already open.
         */
        fun waitMs(now: Long, lastTry: Long, lastWant: Boolean?, want: Boolean): Long =
            if (want != lastWant) 0 else (lastTry + RETRY_MS - now).coerceAtLeast(0)

        /** Ms until a lock may go, the hinge having last moved at [movedAt]. */
        fun settleWaitMs(now: Long, movedAt: Long): Long = (movedAt + SETTLE_MS - now).coerceAtLeast(0)
    }

    private lateinit var hinge: Hinge
    private var angle: Float? = null
    /** Where and when the hinge last moved by more than [STILL_DEGREES]. */
    private var movedFrom = Float.NaN
    private var movedAt = 0L
    private var lastTry = 0L
    private var lastWant: Boolean? = null
    private val handler = Handler(Looper.getMainLooper())
    /** The hinge sensor only reports changes: once the phone is held still nothing would wake us. */
    private val recheck = Runnable { evaluate() }
    private val stateListener: (Int) -> Unit = { Log.i(TAG, "auto: device state $it, angle $angle"); updateNotification(); evaluate() }
    private val screen = object : BroadcastReceiver() {
        // Locking needs us on top, which can't happen with the screen off: retry when it's back.
        override fun onReceive(c: Context, i: Intent) { lastTry = 0; evaluate() }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        DeviceStates.start(this)
        DeviceStates.addListener(stateListener)
        hinge = Hinge(this) { a ->
            angle = a
            if (movedFrom.isNaN() || kotlin.math.abs(a - movedFrom) > STILL_DEGREES) {
                movedFrom = a
                movedAt = SystemClock.elapsedRealtime()
            }
            evaluate()
        }
        hinge.start()
        registerReceiver(screen, IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
        })
        Updater.maybeCheckInBackground(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val p = Prefs(this)
        if (intent?.action == ACTION_STOP || !p.auto) {
            p.auto = false
            stopSelf()
            if (!p.manual && CoverLock.isOn(this)) CoverLock.switchFromBackground(this, false)
            Status.refresh(this)
            LockTileService.refresh(this)
            return START_NOT_STICKY
        }
        startForeground(Status.ID, Status.build(this, CoverLock.isOn(this)), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        // Debug builds: `am start-foreground-service … --ef fake_angle 90` stands in for the hinge.
        if (BuildConfig.DEBUG && intent?.hasExtra("fake_angle") == true) {
            angle = intent.getFloatExtra("fake_angle", 0f)
            lastTry = 0
            movedAt = 0
        }
        // Not resetting lastTry here: Status.refresh() restarts us right after each switch, before
        // the new state is in, and a reset would send the same switch twice.
        evaluate()
        return START_STICKY
    }

    private fun updateNotification() {
        if (!Prefs(this).auto) return
        getSystemService(NotificationManager::class.java).notify(Status.ID, Status.build(this, CoverLock.isOn(this)))
    }

    private fun evaluate() {
        val p = Prefs(this)
        val a = angle ?: return
        if (!p.auto || p.manual) return
        val want = decide(a, CoverLock.isOn(this), p.threshold) ?: return
        val now = SystemClock.elapsedRealtime()
        handler.removeCallbacks(recheck)
        val wait = maxOf(waitMs(now, lastTry, lastWant, want), if (want) settleWaitMs(now, movedAt) else 0)
        if (wait > 0) { handler.postDelayed(recheck, wait); return }
        lastTry = now
        lastWant = want
        Log.i(TAG, "auto: angle $a → ${if (want) "lock" else "unlock"}")
        CoverLock.switchFromBackground(this, want)
    }

    override fun onDestroy() {
        // Our notification was re-posted with notify() on state changes, so it may outlive the
        // service: remove it, then show the plain one again if a hand-made lock is still on.
        stopForeground(STOP_FOREGROUND_REMOVE)
        getSystemService(NotificationManager::class.java).cancel(Status.ID)
        if (!Prefs(this).auto) Status.refresh(this)
        handler.removeCallbacks(recheck)
        hinge.stop()
        DeviceStates.removeListener(stateListener)
        runCatching { unregisterReceiver(screen) }
        super.onDestroy()
    }
}
