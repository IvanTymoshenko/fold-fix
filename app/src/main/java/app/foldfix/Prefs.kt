package app.foldfix

import android.content.Context
import androidx.core.content.edit

class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("prefs", Context.MODE_PRIVATE)

    /** Cover lock turned on by hand (tile, app, notification): the hinge angle is ignored. */
    var manual: Boolean
        get() = sp.getBoolean("manual", false)
        set(v) = sp.edit { putBoolean("manual", v) }

    /** Auto mode: cover screen until the hinge passes [threshold]. */
    var auto: Boolean
        get() = sp.getBoolean("auto", false)
        set(v) = sp.edit { putBoolean("auto", v) }

    var threshold: Int
        get() = sp.getInt("threshold", DEFAULT_THRESHOLD)
        set(v) = sp.edit { putInt("threshold", v) }

    var lastUpdateCheck: Long
        get() = sp.getLong("last_update_check", 0)
        set(v) = sp.edit { putLong("last_update_check", v) }
    var availableUpdateJson: String?
        get() = sp.getString("available_update", null)
        set(v) = sp.edit { putString("available_update", v) }
    var notifiedVersion: String?
        get() = sp.getString("notified_version", null)
        set(v) = sp.edit { putString("notified_version", v) }
    var notifiedAt: Long
        get() = sp.getLong("notified_at", 0)
        set(v) = sp.edit { putLong("notified_at", v) }
    var updateLaterVersion: String?
        get() = sp.getString("update_later_version", null)
        set(v) = sp.edit { putString("update_later_version", v) }
    var updateLaterAt: Long
        get() = sp.getLong("update_later_at", 0)
        set(v) = sp.edit { putLong("update_later_at", v) }

    companion object {
        const val DEFAULT_THRESHOLD = 130
        const val MIN_THRESHOLD = 30
        const val MAX_THRESHOLD = 170
    }
}
