package app.foldfix.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The phone seen from the side: the bottom half lies flat, the top half opens to [angle].
 * The arc shows where the cover screen stays on (accent, up to [threshold]) and where the inner
 * screen takes over (grey). [threshold] null = no auto mode.
 */
@Composable
fun AngleView(angle: Float?, threshold: Int?, coverOn: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(170.dp)) {
        val stroke = 12.dp.toPx()
        val r = min(size.width / 2.2f, size.height - stroke * 2)
        val pivot = Offset(size.width / 2, size.height - stroke)
        fun dir(deg: Float): Offset { // deg = opening angle; 0 = closed (pointing left), 180 = flat (right)
            val t = Math.toRadians((180 - deg).toDouble())
            return Offset(cos(t).toFloat(), -sin(t).toFloat())
        }
        val arcR = r * 0.62f
        val box = Size(arcR * 2, arcR * 2)
        val tl = Offset(pivot.x - arcR, pivot.y - arcR)
        val band = 14.dp.toPx()
        if (threshold != null) {
            drawArc(F.accentDim, 180f, threshold.toFloat(), false, tl, box, style = androidx.compose.ui.graphics.drawscope.Stroke(band))
            drawArc(F.track, 180f + threshold, 180f - threshold, false, tl, box, style = androidx.compose.ui.graphics.drawscope.Stroke(band))
            val d = dir(threshold.toFloat())
            drawLine(
                F.muted, pivot + d * (arcR - band), pivot + d * (r + stroke),
                strokeWidth = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
            )
        } else {
            drawArc(F.track, 180f, 180f, false, tl, box, style = androidx.compose.ui.graphics.drawscope.Stroke(band))
        }
        // Bottom half (flat, pointing left) and top half at the live angle.
        drawLine(F.raised.copy(alpha = 1f), pivot, pivot + dir(0f) * r, strokeWidth = stroke, cap = StrokeCap.Round)
        if (angle != null) {
            drawLine(if (coverOn) F.accent else F.text, pivot, pivot + dir(angle) * r, strokeWidth = stroke, cap = StrokeCap.Round)
        }
        drawCircle(F.text, stroke * 0.55f, pivot)
    }
}
