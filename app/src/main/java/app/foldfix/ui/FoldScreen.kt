package app.foldfix.ui

import android.Manifest
import android.app.Activity
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.foldfix.AutoService
import app.foldfix.CoverLock
import app.foldfix.DeviceStates
import app.foldfix.Hinge
import app.foldfix.LockTileService
import app.foldfix.Prefs
import app.foldfix.R
import app.foldfix.Status
import app.foldfix.Updater
import kotlin.math.roundToInt

@Composable
fun FoldScreen(showUpdate: Boolean, onUpdateShown: () -> Unit) {
    val ctx = LocalContext.current
    val p = remember { Prefs(ctx) }
    var angle by remember { mutableStateOf<Float?>(null) }
    var coverOn by remember { mutableStateOf(CoverLock.isOn(ctx)) }
    var manual by remember { mutableStateOf(p.manual) }
    var auto by remember { mutableStateOf(p.auto) }
    var threshold by remember { mutableIntStateOf(p.threshold) }
    var canOverlay by remember { mutableStateOf(Settings.canDrawOverlays(ctx)) }
    var canNotify by remember { mutableStateOf(Status.canPost(ctx)) }
    val hasHinge = remember { Hinge(ctx) {}.available }
    // Auto mode was switched on without the overlay permission: explain, then send to its toggle.
    var askOverlay by remember { mutableStateOf(false) }
    var autoAfterOverlay by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val hinge = Hinge(ctx) { angle = it }
        val l: (Int) -> Unit = { coverOn = CoverLock.isOn(ctx); manual = p.manual }
        hinge.start()
        DeviceStates.addListener(l)
        onDispose { hinge.stop(); DeviceStates.removeListener(l) }
    }
    LifecycleResumeEffect(Unit) {
        canOverlay = Settings.canDrawOverlays(ctx)
        canNotify = Status.canPost(ctx)
        if (autoAfterOverlay) {
            autoAfterOverlay = false
            if (canOverlay) p.auto = true
        }
        coverOn = CoverLock.isOn(ctx); manual = p.manual; auto = p.auto
        if (p.auto && canOverlay) AutoService.start(ctx)
        LockTileService.refresh(ctx)
        Updater.maybeCheckInBackground(ctx)
        onPauseOrDispose { }
    }
    val notifyPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        canNotify = it; Status.refresh(ctx)
    }

    val toggleLock = {
        val on = !coverOn
        // We're the top app here, so switch directly.
        if (CoverLock.applyOnTop(ctx, if (on) CoverLock.ACTION_ON else CoverLock.ACTION_OFF, auto = false)) {
            manual = on
        } else Toast.makeText(ctx, "The phone didn't accept the switch", Toast.LENGTH_SHORT).show()
    }
    val setAuto = { on: Boolean ->
        if (on && !canOverlay) askOverlay = true
        else {
        p.auto = on; auto = on
        if (on) {
            AutoService.start(ctx)
        } else {
            AutoService.stop(ctx)
            if (!p.manual && CoverLock.isOn(ctx)) CoverLock.applyOnTop(ctx, CoverLock.ACTION_OFF, auto = true)
            Status.refresh(ctx)
        }
        LockTileService.refresh(ctx)
        }
    }
    if (askOverlay) OverlayDialog(
        onAllow = { askOverlay = false; autoAfterOverlay = true; openOverlaySettings(ctx) },
        onDismiss = { askOverlay = false },
    )

    Surface(Modifier.fillMaxSize(), color = F.bg, contentColor = F.text) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val wide = maxWidth >= 600.dp
            val header: @Composable () -> Unit = {
                Row(Modifier.fillMaxWidth().height(56.dp).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Fold Fix", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                }
                if (!hasHinge) NoteTile("No hinge sensor", "This phone doesn't report a fold angle, so Fold Fix can't work here.")
                if (!canNotify) ActionTile(
                    "Allow notifications",
                    "So Fold Fix can show a \"Turn off\" button while the cover lock is on.",
                    "Allow",
                ) { notifyPerm.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
            val hero: @Composable () -> Unit = {
                HeroTile(angle, if (auto && !manual) threshold else null, coverOn, manual, onToggle = toggleLock)
            }
            val rest: @Composable () -> Unit = {
                UpdatePrompt(forceCheck = showUpdate, onShown = onUpdateShown)
                AutoTile(
                    auto = auto, threshold = threshold, angle = angle, manual = manual, canOverlay = canOverlay,
                    onAuto = setAuto,
                    onThreshold = { threshold = it },
                    onThresholdDone = { p.threshold = threshold; if (p.auto) AutoService.start(ctx); Status.refresh(ctx) },
                    onFixOverlay = { openOverlaySettings(ctx) },
                )
                QuickTile()
                AboutTile()
                Text(
                    "Fold Fix only asks the phone to show the cover screen. Turn it off any time from the tile, the notification or here.",
                    fontSize = 12.sp, color = F.muted, modifier = Modifier.padding(horizontal = 4.dp),
                )
                Spacer(Modifier.height(24.dp))
            }
            val gap = Arrangement.spacedBy(12.dp)
            if (wide) {
                Row(Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp), verticalArrangement = gap) {
                        header(); hero()
                    }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 68.dp), verticalArrangement = gap) {
                        rest()
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp), verticalArrangement = gap) {
                    header(); hero(); rest()
                }
            }
        }
    }
}

/** Gets as close as an app can to Fold Fix's own "Display over other apps" switch. The per-app
 *  overlay pages are system-only (ColorOS and AOSP), and the standard intent opens the full app list
 *  on Android 11+. App info, scrolled to and highlighting the overlay row, is one tap away from it. */
internal fun openOverlaySettings(ctx: Context) {
    val uri = Uri.parse("package:${ctx.packageName}")
    val tries = listOf(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri).putExtra(":settings:fragment_args_key", "system_alert_window"),
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, uri),
    )
    for (i in tries) {
        try {
            ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: Exception) {
        }
    }
}

@Composable
private fun OverlayDialog(onAllow: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = F.surface, titleContentColor = F.text, textContentColor = F.muted,
        title = { Text("One permission needed") },
        text = {
            Text(
                "Android only lets the app on screen switch to the cover screen. To do it on its own " +
                    "when you fold the phone, Fold Fix needs \"Display over other apps\".\n\n" +
                    "It never shows anything over your apps.\n\n" +
                    "On the next screen tap \"Display over other apps\" (highlighted at the bottom), turn the switch on, then come back.",
            )
        },
        confirmButton = { TextButton(onClick = onAllow) { Text("Open settings", color = F.accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Not now", color = F.muted) } },
    )
}

// ---------- Tiles ----------

@Composable
internal fun Tile(modifier: Modifier = Modifier, radius: Int = 28, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(radius.dp)
    Surface(
        modifier = modifier.fillMaxWidth().then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
        shape = shape, color = F.surface, contentColor = F.text,
    ) { content() }
}

@Composable
internal fun Label(text: String) = Text(text, fontSize = 13.sp, color = F.muted)

@Composable
internal fun BigButton(text: String, filled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(20.dp),
        colors = if (filled) ButtonDefaults.buttonColors(containerColor = F.accent, contentColor = F.onAccent)
        else ButtonDefaults.buttonColors(containerColor = F.raised, contentColor = F.accent),
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun HeroTile(angle: Float?, threshold: Int?, coverOn: Boolean, manual: Boolean, onToggle: () -> Unit) {
    Tile(radius = 36) {
        Column(
            Modifier.padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                angle?.let { "${it.roundToInt()}°" } ?: "–",
                fontSize = 54.sp, fontWeight = FontWeight.Bold, lineHeight = 56.sp,
                color = if (coverOn) F.accent else F.text,
            )
            Text(
                when {
                    coverOn && manual -> "Cover lock is on"
                    coverOn -> "Cover screen (auto)"
                    else -> "Normal"
                },
                fontSize = 15.sp, color = F.muted,
            )
            AngleView(angle, threshold, coverOn)
            Text(
                when {
                    coverOn && manual -> "Only the cover screen works, however far you open the phone."
                    coverOn && threshold != null -> "Cover screen until you open past $threshold°."
                    coverOn -> "Only the cover screen works."
                    threshold != null && angle != null && angle <= app.foldfix.AutoService.CLOSED_ANGLE ->
                        "Closed. The cover lock comes on when you open the phone."
                    threshold != null -> "Inner screen. Fold below ${threshold - app.foldfix.AutoService.HYSTERESIS}° for the cover screen."
                    else -> "The phone picks the screen as usual."
                },
                fontSize = 13.sp, color = F.muted,
            )
            BigButton(if (coverOn) "Turn off cover lock" else "Turn on cover lock", filled = !coverOn, onClick = onToggle)
        }
    }
}

@Composable
private fun AutoTile(
    auto: Boolean, threshold: Int, angle: Float?, manual: Boolean, canOverlay: Boolean,
    onAuto: (Boolean) -> Unit, onThreshold: (Int) -> Unit, onThresholdDone: () -> Unit, onFixOverlay: () -> Unit,
) {
    Tile {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("Auto mode", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Cover screen until you open past the angle, then the inner screen.",
                        fontSize = 13.sp, color = F.muted,
                    )
                }
                Switch(checked = auto, onCheckedChange = onAuto)
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Label("Inner screen from")
                    Text("$threshold°", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = if (auto) F.accent else F.text)
                }
                if (angle != null) Column(horizontalAlignment = Alignment.End) {
                    Label("Now")
                    Text("${angle.roundToInt()}°", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
            Slider(
                value = threshold.toFloat(),
                onValueChange = { onThreshold((it / 5).roundToInt() * 5) },
                onValueChangeFinished = onThresholdDone,
                valueRange = Prefs.MIN_THRESHOLD.toFloat()..Prefs.MAX_THRESHOLD.toFloat(),
                colors = SliderDefaults.colors(thumbColor = F.accent, activeTrackColor = F.accent, inactiveTrackColor = F.track),
            )
            if (auto && !canOverlay) {
                Text(
                    "Auto mode needs \"Display over other apps\". Android only lets the app on screen switch screens, " +
                        "so Fold Fix uses it to switch in the background. It never shows anything over your apps.",
                    fontSize = 13.sp, color = F.error,
                )
                BigButton("Allow", filled = true, onClick = onFixOverlay)
            }
            if (auto && manual) {
                Text("Cover lock is on by hand, so auto mode waits until you turn it off.", fontSize = 13.sp, color = F.muted)
            }
        }
    }
}

@Composable
private fun QuickTile() {
    val ctx = LocalContext.current
    Tile {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Quick Settings tile", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("Turn the cover lock on and off from the notification shade.", fontSize = 13.sp, color = F.muted)
            BigButton("Add tile", filled = false) {
                val sbm = ctx.getSystemService(StatusBarManager::class.java)
                sbm.requestAddTileService(
                    ComponentName(ctx, LockTileService::class.java),
                    ctx.getString(R.string.tile_label),
                    Icon.createWithResource(ctx, R.drawable.ic_stand),
                    ctx.mainExecutor,
                ) { result ->
                    val msg = when (result) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "The tile is already there"
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Tile added"
                        else -> null
                    }
                    msg?.let { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() }
                }
            }
        }
    }
}

@Composable
private fun NoteTile(title: String, text: String) {
    Tile {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = F.error)
            Text(text, fontSize = 13.sp, color = F.muted)
        }
    }
}

@Composable
private fun ActionTile(title: String, text: String, button: String, onClick: () -> Unit) {
    Tile {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = F.error)
            Text(text, fontSize = 13.sp, color = F.muted)
            BigButton(button, filled = true, onClick = onClick)
        }
    }
}
