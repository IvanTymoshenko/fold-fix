package app.foldfix

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log

/**
 * The hinge angle (0° = closed, 180° = flat). The standard sensor only reports when the hinge
 * moves, so right after start we don't know the angle. For that first value we also listen to the
 * vendor's hinge sensor (OPPO/Qualcomm "hinge_detect", values[0] = angle), once.
 */
class Hinge(ctx: Context, private val onAngle: (Float) -> Unit) : SensorEventListener {
    private val sm = ctx.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = sm.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)
    private val vendor: Sensor? = sm.getSensorList(Sensor.TYPE_ALL)
        .firstOrNull { it.stringType.endsWith(".hinge_detect") }
    private var gotAny = false
    val available get() = sensor != null

    fun start() {
        val s = sensor ?: return
        gotAny = false
        sm.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL)
        vendor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
    }

    fun stop() = sm.unregisterListener(this)

    override fun onSensorChanged(e: SensorEvent) {
        if (e.sensor == vendor) {
            // Only for the first value; the standard sensor takes over from here.
            vendor?.let { sm.unregisterListener(this, it) }
            if (gotAny) return
            val a = e.values.firstOrNull() ?: return
            if (a !in 0f..180f) { Log.w(TAG, "vendor hinge value $a ignored"); return }
        }
        gotAny = true
        onAngle(e.values[0])
    }

    override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}
}
