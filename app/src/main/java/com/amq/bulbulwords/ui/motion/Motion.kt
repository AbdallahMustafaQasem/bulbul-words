package com.amq.bulbulwords.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.Settings
import com.amq.bulbulwords.data.Sfx
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Shared animation helpers. All of them calm down when the parent switched on calm mode. */
object Motion {
    val reduced: Boolean get() = Settings.calm
    val Party = listOf(
        Color(0xFFFF595E), Color(0xFFFFCA3A), Color(0xFF8AC926), Color(0xFF1982C4),
        Color(0xFF6A4C93), Color(0xFFFF7EB6), Color(0xFF00C2D1),
    )
}

/** Springy press: shrinks under the finger, bounces back, plays a tap. */
fun Modifier.bouncyClick(enabled: Boolean = true, sound: Boolean = true, onClick: () -> Unit): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val s by animateFloatAsState(if (pressed) 0.86f else 1f, spring(0.35f, Spring.StiffnessMedium), label = "bc")
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            detectTapGestures(
                onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                },
                onTap = { if (sound) Sfx.tap(); onClick() },
            )
        }
}

/** Left-right wiggle to draw attention. */
fun Modifier.wiggle(active: Boolean = true, degrees: Float = 8f, periodMs: Int = 900): Modifier = composed {
    if (!active || Motion.reduced) return@composed this
    val t = rememberInfiniteTransition(label = "wg")
    val a by t.animateFloat(-degrees, degrees, infiniteRepeatable(tween(periodMs / 2, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wga")
    this.graphicsLayer { rotationZ = a }
}

/** Endless gentle up/down float. */
fun Modifier.floating(amplitude: Float = 8f, periodMs: Int = 2200, phase: Int = 0): Modifier = composed {
    if (Motion.reduced) return@composed this
    val t = rememberInfiniteTransition(label = "fl")
    val y by t.animateFloat(0f, 1f, infiniteRepeatable(tween(periodMs, easing = LinearEasing)), label = "fly")
    this.graphicsLayer { translationY = sin((y + phase / 360f) * 2 * Math.PI).toFloat() * amplitude * density }
}

/** Soft breathing scale. */
fun Modifier.pulse(min: Float = 0.94f, max: Float = 1.06f, periodMs: Int = 1100): Modifier = composed {
    if (Motion.reduced) return@composed this
    val t = rememberInfiniteTransition(label = "pu")
    val s by t.animateFloat(min, max, infiniteRepeatable(tween(periodMs / 2, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pus")
    this.graphicsLayer { scaleX = s; scaleY = s }
}

/** Continuous rotation (wheels, suns, records). */
fun Modifier.spin(durationMs: Int = 1500, clockwise: Boolean = true): Modifier = composed {
    val t = rememberInfiniteTransition(label = "sp")
    val a by t.animateFloat(0f, if (clockwise) 360f else -360f, infiniteRepeatable(tween(durationMs, easing = LinearEasing)), label = "spa")
    this.graphicsLayer { rotationZ = a }
}

/** Jumps once every time [key] changes. */
fun Modifier.hop(key: Any?, height: Float = 24f): Modifier = composed {
    val y = remember { Animatable(0f) }
    LaunchedEffect(key) {
        if (key == null) return@LaunchedEffect
        y.animateTo(-height, tween(140, easing = FastOutSlowInEasing))
        y.animateTo(0f, spring(0.4f, Spring.StiffnessMediumLow))
    }
    this.graphicsLayer { translationY = y.value * density }
}

/** Pops in from nothing with a bounce, once, after [delayMs]. */
fun Modifier.popIn(delayMs: Int = 0): Modifier = composed {
    val s = remember { Animatable(if (Motion.reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (Motion.reduced) return@LaunchedEffect
        kotlinx.coroutines.delay(delayMs.toLong())
        s.animateTo(1f, spring(0.45f, Spring.StiffnessLow))
    }
    this.graphicsLayer { scaleX = s.value; scaleY = s.value; alpha = s.value.coerceIn(0f, 1f) }
}

private class Particle(
    var x: Float, var y: Float, var vx: Float, var vy: Float,
    val color: Color, var rot: Float, val vr: Float, val size: Float, var life: Float, val shape: Int,
)

/** Colourful paper confetti falling over the whole box each time [trigger] changes (not on 0). */
@Composable
fun Confetti(trigger: Int, modifier: Modifier = Modifier.fillMaxSize(), count: Int = 90) {
    val parts = remember { mutableStateListOf<Particle>() }
    var frame by remember { mutableStateOf(0L) }
    var size by remember { mutableStateOf(Size.Zero) }
    LaunchedEffect(trigger) {
        if (trigger == 0 || Motion.reduced) return@LaunchedEffect
        val r = Random(trigger)
        repeat(count) {
            parts.add(
                Particle(
                    x = r.nextFloat(), y = -0.1f - r.nextFloat() * 0.3f,
                    vx = (r.nextFloat() - 0.5f) * 0.004f, vy = 0.004f + r.nextFloat() * 0.006f,
                    color = Motion.Party[r.nextInt(Motion.Party.size)], rot = r.nextFloat() * 360f,
                    vr = (r.nextFloat() - 0.5f) * 12f, size = 7f + r.nextFloat() * 9f, life = 1f, shape = r.nextInt(3),
                )
            )
        }
        while (parts.isNotEmpty()) {
            withFrameNanos { frame = it }
            val it = parts.iterator()
            while (it.hasNext()) {
                val p = it.next()
                p.x += p.vx + sin(p.rot / 30f) * 0.001f; p.y += p.vy; p.rot += p.vr
                if (p.y > 1.1f) it.remove()
            }
        }
    }
    Canvas(modifier) {
        size = this.size
        frame.let { }
        for (p in parts) {
            val c = Offset(p.x * this.size.width, p.y * this.size.height)
            rotate(p.rot, c) {
                val s = p.size * density / 2.6f
                when (p.shape) {
                    0 -> drawRect(p.color, Offset(c.x - s, c.y - s / 2), Size(s * 2, s))
                    1 -> drawCircle(p.color, s * 0.7f, c)
                    else -> drawRect(p.color, Offset(c.x - s / 3, c.y - s), Size(s / 1.5f, s * 2))
                }
            }
        }
    }
}

/** Stars / emoji bursting out of the centre of the box when [trigger] changes. */
@Composable
fun StarBurst(trigger: Int, modifier: Modifier = Modifier.fillMaxSize(), emoji: String = "⭐", count: Int = 10) {
    if (trigger == 0 || Motion.reduced) return
    val p = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) { p.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    if (p.value >= 1f) return
    Box(modifier, contentAlignment = androidx.compose.ui.Alignment.Center) {
        repeat(count) { i ->
            val a = i * 2 * Math.PI / count
            val d = 140f * p.value
            Text(
                emoji, fontSize = 26.sp,
                modifier = Modifier
                    .offset { IntOffset((cos(a) * d * density).roundToInt(), (sin(a) * d * density).roundToInt()) }
                    .graphicsLayer { alpha = 1f - p.value; scaleX = 0.6f + p.value; scaleY = 0.6f + p.value; rotationZ = p.value * 180 },
            )
        }
    }
}

/** A hand that taps repeatedly at its own position: put it over the thing to press. */
@Composable
fun PointingHand(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "ph")
    val y by t.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "phy")
    Text("👆", fontSize = 52.sp, modifier = modifier.graphicsLayer {
        translationY = y * 18 * density; scaleX = 1f - y * 0.12f; scaleY = 1f - y * 0.12f
    })
}

/** Small helper: a looping 0..1 clock for custom Canvas animation. */
@Composable
fun rememberLoop(periodMs: Int): Float {
    val t = rememberInfiniteTransition(label = "loop")
    val v by t.animateFloat(0f, 1f, infiniteRepeatable(tween(periodMs, easing = LinearEasing)), label = "lv")
    return v
}

/** Seconds since this composable started, updated every frame. */
@Composable
fun rememberClock(running: Boolean = true): Float {
    var secs by remember { mutableStateOf(0f) }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        val start = withFrameNanos { it } - (secs * 1e9).toLong()
        while (true) withFrameNanos { secs = (it - start) / 1e9f }
    }
    return secs
}

val Dp0 = 0.dp
