package com.amq.bulbulwords.ui.motion

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

enum class Mood { IDLE, HAPPY, THINK, SLEEP, WAVE, SAD }

/** Bulbul's colours change as the child grows him (stage 0 chick .. 3 rainbow). */
private fun bodyColors(stage: Int): Pair<Color, Color> = when (stage) {
    0 -> Color(0xFFFFE066) to Color(0xFFFFC233)
    1 -> Color(0xFFFFB347) to Color(0xFFFF8C42)
    2 -> Color(0xFF4FC3F7) to Color(0xFF1E88E5)
    else -> Color(0xFF7CDA7C) to Color(0xFF2EAD5B)
}

/**
 * Bulbul, the app's bird, drawn in code and alive: he blinks, breathes, flaps when happy, tilts when thinking,
 * snoozes and waves. [stage] 0..3 makes him grow (chick, young, bird, rainbow crest).
 */
@Composable
fun Bulbul(size: Dp = 120.dp, mood: Mood = Mood.IDLE, stage: Int = 2, modifier: Modifier = Modifier, hat: String? = null) {
    val t = rememberClock(!Motion.reduced)
    Canvas(modifier.size(size)) { drawBulbul(t, mood, stage, hat) }
}

fun DrawScope.drawBulbul(t: Float, mood: Mood, stage: Int, hat: String? = null) {
    val w = size.width; val h = size.height
    val (light, dark) = bodyColors(stage)
    val breathe = 1f + 0.025f * sin(t * 3f)
    val hopY = if (mood == Mood.HAPPY) -abs(sin(t * 7f)) * h * 0.08f else 0f
    val tilt = when (mood) { Mood.THINK -> -14f; Mood.SLEEP -> 8f; Mood.SAD -> 6f; else -> sin(t * 1.3f) * 3f }
    val scale = 0.72f + 0.1f * stage.coerceIn(0, 3)
    translate(top = hopY + h * (1 - scale) * 0.6f) {
        rotate(tilt, Offset(w / 2, h * 0.6f)) {
            val cx = w / 2; val cy = h * 0.58f
            val r = w * 0.32f * scale * breathe
            // legs
            val leg = Color(0xFFFF8F3F)
            drawLine(leg, Offset(cx - r * 0.3f, cy + r * 0.85f), Offset(cx - r * 0.35f, cy + r * 1.15f), r * 0.09f, StrokeCap.Round)
            drawLine(leg, Offset(cx + r * 0.3f, cy + r * 0.85f), Offset(cx + r * 0.35f, cy + r * 1.15f), r * 0.09f, StrokeCap.Round)
            // tail
            val tail = Path().apply {
                moveTo(cx + r * 0.7f, cy + r * 0.2f)
                lineTo(cx + r * 1.35f, cy - r * 0.1f + sin(t * 4f) * r * 0.08f)
                lineTo(cx + r * 1.25f, cy + r * 0.45f)
                close()
            }
            drawPath(tail, dark)
            // body
            drawOval(Brush.radialGradient(listOf(light, dark), Offset(cx - r * 0.3f, cy - r * 0.4f), r * 2f), Offset(cx - r, cy - r), Size(r * 2, r * 2))
            // belly
            drawOval(Color.White.copy(alpha = 0.85f), Offset(cx - r * 0.55f, cy - r * 0.05f), Size(r * 1.1f, r * 0.9f))
            // wing
            val flap = when (mood) {
                Mood.HAPPY -> sin(t * 18f) * 35f
                Mood.WAVE -> -40f + sin(t * 10f) * 30f
                else -> sin(t * 2f) * 4f
            }
            rotate(flap, Offset(cx + r * 0.35f, cy)) {
                drawOval(dark, Offset(cx + r * 0.1f, cy - r * 0.1f), Size(r * 0.8f, r * 0.55f))
            }
            // crest (bigger and rainbow at stage 3)
            if (stage >= 1) {
                val crest = if (stage >= 3) listOf(Color(0xFFFF595E), Color(0xFFFFCA3A), Color(0xFF1982C4)) else listOf(dark, dark, dark)
                crest.forEachIndexed { i, c ->
                    val a = -20f + i * 20f + sin(t * 3f + i) * 4f
                    rotate(a, Offset(cx, cy - r * 0.9f)) {
                        drawOval(c, Offset(cx - r * 0.08f, cy - r * (1.25f + 0.1f * stage)), Size(r * 0.16f, r * (0.38f + 0.06f * stage)))
                    }
                }
            }
            // eyes
            val eyeY = cy - r * 0.35f
            val blink = (t % 3.6f) > 3.45f
            for (dx in listOf(-0.32f, 0.12f)) {
                val ex = cx + r * dx
                if (mood == Mood.SLEEP || blink) {
                    drawArc(Color(0xFF2B2B44), 0f, 180f, false, Offset(ex - r * 0.12f, eyeY - r * 0.06f), Size(r * 0.24f, r * 0.14f), style = Stroke(r * 0.05f, cap = StrokeCap.Round))
                } else if (mood == Mood.HAPPY) {
                    drawArc(Color(0xFF2B2B44), 180f, 180f, false, Offset(ex - r * 0.12f, eyeY - r * 0.04f), Size(r * 0.24f, r * 0.2f), style = Stroke(r * 0.06f, cap = StrokeCap.Round))
                } else {
                    drawCircle(Color.White, r * 0.15f, Offset(ex, eyeY))
                    drawCircle(Color(0xFF2B2B44), r * 0.09f, Offset(ex - r * 0.02f, eyeY + r * 0.01f))
                    drawCircle(Color.White, r * 0.03f, Offset(ex - r * 0.05f, eyeY - r * 0.03f))
                }
            }
            // cheeks
            drawCircle(Color(0xFFFF8FA3).copy(alpha = 0.6f), r * 0.1f, Offset(cx - r * 0.55f, cy - r * 0.12f))
            drawCircle(Color(0xFFFF8FA3).copy(alpha = 0.6f), r * 0.1f, Offset(cx + r * 0.3f, cy - r * 0.12f))
            // beak
            val open = if (mood == Mood.HAPPY || mood == Mood.WAVE) 0.12f + 0.06f * sin(t * 12f) else 0.02f
            val beak = Path().apply {
                moveTo(cx - r * 0.2f, cy - r * 0.2f)
                lineTo(cx - r * 0.62f, cy - r * (0.12f - open))
                lineTo(cx - r * 0.2f, cy - r * (0.02f - open * 1.5f))
                close()
            }
            drawPath(beak, Color(0xFFFF9F1C))
            if (hat == "wool") {
                drawArc(Color(0xFFE63946), 180f, 180f, true, Offset(cx - r * 0.75f, cy - r * 1.25f), Size(r * 1.5f, r * 1.0f))
                drawCircle(Color.White, r * 0.15f, Offset(cx, cy - r * 1.3f))
                drawRect(Color.White, Offset(cx - r * 0.78f, cy - r * 0.8f), Size(r * 1.56f, r * 0.16f))
            } else if (hat == "party") {
                val p = Path().apply { moveTo(cx - r * 0.35f, cy - r * 0.85f); lineTo(cx, cy - r * 1.6f); lineTo(cx + r * 0.35f, cy - r * 0.85f); close() }
                drawPath(p, Color(0xFF9B5DE5))
                drawCircle(Color(0xFFFFCA3A), r * 0.12f, Offset(cx, cy - r * 1.6f))
            }
            if (mood == Mood.SLEEP) {
                val zt = (t * 0.6f) % 1f
                drawCircle(Color.White.copy(alpha = 1 - zt), r * 0.08f * (1 + zt), Offset(cx - r * (0.6f + zt * 0.4f), cy - r * (1.1f + zt * 0.6f)))
            }
        }
    }
}
