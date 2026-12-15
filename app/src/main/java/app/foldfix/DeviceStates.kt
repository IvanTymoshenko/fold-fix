package app.foldfix

import android.content.Context
import android.util.Log
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.lang.reflect.Proxy
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executor

const val TAG = "FoldFix"

/**
 * Android's hidden DeviceStateManager, through reflection. A foldable has device states (CLOSED,
 * HALF_OPENED, OPENED…) picked from the hinge sensor; an app may ask for one of them ("override"),
 * but only while it is the top app. ColorOS keeps that override even after our process dies, until
 * someone cancels it from the top app again (see [SwitchActivity]).
 */
object DeviceStates {
    init {
        runCatching { HiddenApiBypass.addHiddenApiExemptions("Landroid/hardware/devicestate/") }
    }

    /** Last state the system reported (-1 = not known yet). */
    @Volatile var current: Int = -1
        private set
    /** True once this process asked for a state: before that, a stale [Prefs.manual] can be fixed. */
    @Volatile var requested = false
        private set
    private val listeners = CopyOnWriteArraySet<(Int) -> Unit>()
    private var started = false

    private fun dsm(ctx: Context): Any? = ctx.applicationContext.getSystemService("device_state")

    private fun idOf(state: Any?): Int = when (state) {
        is Int -> state
        null -> -1
        else -> runCatching { state.javaClass.getMethod("getIdentifier").invoke(state) as Int }.getOrDefault(-1)
    }

    private fun nameOf(state: Any?): String =
        runCatching { state!!.javaClass.getMethod("getName").invoke(state) as String }.getOrDefault("")

    /** All states this phone supports: id → name. */
    fun supported(ctx: Context): Map<Int, String> = runCatching {
        val m = dsm(ctx)!!
        when (val r = m.javaClass.getMethod("getSupportedDeviceStates").invoke(m)) {
            is List<*> -> r.associate { idOf(it) to nameOf(it) }
            is IntArray -> r.associateWith { "" }
            else -> emptyMap()
        }
    }.getOrElse { Log.w(TAG, "supported", it); emptyMap() }

    /** The state that shows only the cover (outer) screen: OPPO's SUB_SCREEN_ONLY, else CLOSED. */
    fun coverState(ctx: Context): Int {
        val s = supported(ctx)
        return s.entries.firstOrNull { it.value.startsWith("SUB_SCREEN_ONLY") }?.key
            ?: s.entries.firstOrNull { it.value == "CLOSED" || it.value == "FOLDED" }?.key
            ?: 0
    }

    /** Hold [state]. Only works while our app is on top. */
    fun request(ctx: Context, state: Int): Boolean = runCatching {
        requested = true
        val m = dsm(ctx)!!
        val reqCls = Class.forName("android.hardware.devicestate.DeviceStateRequest")
        val builder = reqCls.getMethod("newBuilder", Int::class.javaPrimitiveType).invoke(null, state)!!
        val req = builder.javaClass.getMethod("build").invoke(builder)
        val cbCls = Class.forName("android.hardware.devicestate.DeviceStateRequest\$Callback")
        m.javaClass.getMethod("requestState", reqCls, Executor::class.java, cbCls).invoke(m, req, null, null)
        true
    }.getOrElse { Log.w(TAG, "request $state failed", it); false }

    /** Drop the held state; the hinge decides again. Only works while our app is on top. */
    fun cancel(ctx: Context): Boolean = runCatching {
        val m = dsm(ctx)!!
        m.javaClass.getMethod("cancelStateRequest").invoke(m)
        true
    }.getOrElse { Log.w(TAG, "cancel failed", it); false }

    /** Start following the device state (once per process). */
    fun start(ctx: Context) {
        if (started) return
        started = true
        runCatching {
            val m = dsm(ctx)!!
            val cbCls = Class.forName("android.hardware.devicestate.DeviceStateManager\$DeviceStateCallback")
            val cb = Proxy.newProxyInstance(cbCls.classLoader, arrayOf(cbCls)) { proxy, method, args ->
                when (method.name) {
                    "onDeviceStateChanged", "onStateChanged" -> {
                        current = idOf(args?.firstOrNull())
                        listeners.forEach { it(current) }
                        null
                    }
                    "hashCode" -> System.identityHashCode(proxy)
                    "equals" -> proxy === args?.firstOrNull()
                    "toString" -> "FoldFixStateCallback"
                    else -> null
                }
            }
            m.javaClass.getMethod("registerCallback", Executor::class.java, cbCls)
                .invoke(m, ctx.applicationContext.mainExecutor, cb)
        }.onFailure { Log.w(TAG, "can't follow device state", it) }
    }

    fun addListener(l: (Int) -> Unit) { listeners += l }
    fun removeListener(l: (Int) -> Unit) { listeners -= l }
}
