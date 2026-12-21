package com.amq.bulbulwords.ui.draw

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.amq.bulbulwords.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.Engage
import com.amq.bulbulwords.data.Fx
import com.amq.bulbulwords.data.Lang
import com.amq.bulbulwords.data.Sounds
import com.amq.bulbulwords.games.COLORS
import com.amq.bulbulwords.games.Ink
import com.amq.bulbulwords.games.NUM_AR
import com.amq.bulbulwords.ui.ActCtx
import com.amq.bulbulwords.ui.ActFrame
import com.amq.bulbulwords.ui.motion.Confetti
import com.amq.bulbulwords.ui.motion.bouncyClick
import com.amq.bulbulwords.ui.motion.popIn
import com.amq.bulbulwords.ui.motion.pulse
import com.amq.bulbulwords.ui.music.TextCache
import com.amq.bulbulwords.ui.music.drawCentered
import kotlin.math.hypot

// ─────────────────────────────────── Coloring ───────────────────────────────────

sealed class Reg {
    class Circle(val cx: Float, val cy: Float, val r: Float) : Reg()
    class Oval(val l: Float, val t: Float, val r: Float, val b: Float) : Reg()
    class Box(val l: Float, val t: Float, val r: Float, val b: Float, val round: Float = 0f) : Reg()
    class Poly(vararg val p: Pair<Float, Float>) : Reg()

    fun hit(x: Float, y: Float, aspect: Float): Boolean = when (this) {
        is Circle -> hypot(x - cx, (y - cy) * aspect) <= r
        is Oval -> { val a = (r - l) / 2; val b2 = (b - t) / 2; val dx = (x - (l + a)) / a; val dy = (y - (t + b2)) / b2; dx * dx + dy * dy <= 1 }
        is Box -> x in l..r && y in t..b
        is Poly -> { var c = false; var j = p.size - 1; for (i in p.indices) { val (xi, yi) = p[i]; val (xj, yj) = p[j]; if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) c = !c; j = i }; c }
    }

    fun path(w: Float, h: Float): Path = Path().apply {
        when (val g = this@Reg) {
            is Circle -> addOval(androidx.compose.ui.geometry.Rect(Offset(g.cx * w, g.cy * h), g.r * w))
            is Oval -> addOval(androidx.compose.ui.geometry.Rect(g.l * w, g.t * h, g.r * w, g.b * h))
            is Box -> addRoundRect(androidx.compose.ui.geometry.RoundRect(g.l * w, g.t * h, g.r * w, g.b * h, CornerRadius(g.round * w)))
            is Poly -> { moveTo(g.p[0].first * w, g.p[0].second * h); g.p.drop(1).forEach { lineTo(it.first * w, it.second * h) }; close() }
        }
    }
}

class ColorPic(val name: String, val emoji: String, val aspect: Float, val regions: List<Reg>)

private fun petals(cx: Float, cy: Float, d: Float, r: Float, n: Int = 6) = (0 until n).map { val a = it * 2 * Math.PI / n; Reg.Circle(cx + (Math.cos(a) * d).toFloat(), cy + (Math.sin(a) * d * 0.75f).toFloat(), r) }

val COLOR_PICS = listOf(
    ColorPic("البيت", "🏠", 0.75f, listOf(
        Reg.Box(0f, 0f, 1f, 0.72f), Reg.Box(0f, 0.72f, 1f, 1f), Reg.Circle(0.84f, 0.13f, 0.09f), Reg.Oval(0.05f, 0.08f, 0.35f, 0.2f), Reg.Oval(0.4f, 0.04f, 0.62f, 0.14f),
        Reg.Box(0.22f, 0.42f, 0.72f, 0.82f), Reg.Poly(0.15f to 0.44f, 0.47f to 0.18f, 0.79f to 0.44f), Reg.Box(0.41f, 0.6f, 0.53f, 0.82f, 0.02f),
        Reg.Box(0.27f, 0.5f, 0.37f, 0.6f), Reg.Box(0.58f, 0.5f, 0.68f, 0.6f), Reg.Box(0.62f, 0.22f, 0.69f, 0.34f),
    )),
    ColorPic("السمكة", "🐟", 0.75f, listOf(
        Reg.Box(0f, 0f, 1f, 0.85f), Reg.Box(0f, 0.85f, 1f, 1f), Reg.Poly(0.66f to 0.5f, 0.9f to 0.3f, 0.9f to 0.7f), Reg.Oval(0.15f, 0.3f, 0.72f, 0.7f),
        Reg.Poly(0.38f to 0.32f, 0.5f to 0.16f, 0.56f to 0.33f), Reg.Poly(0.4f to 0.5f, 0.52f to 0.58f, 0.42f to 0.64f), Reg.Circle(0.28f, 0.46f, 0.035f),
        Reg.Circle(0.12f, 0.2f, 0.03f), Reg.Circle(0.18f, 0.1f, 0.022f), Reg.Oval(0.75f, 0.78f, 0.85f, 0.9f), Reg.Poly(0.08f to 0.85f, 0.11f to 0.62f, 0.14f to 0.85f),
    )),
    ColorPic("الزهرة", "🌷", 0.75f, listOf(
        Reg.Box(0f, 0f, 1f, 0.8f), Reg.Box(0f, 0.8f, 1f, 1f), Reg.Box(0.48f, 0.45f, 0.52f, 0.85f), Reg.Oval(0.25f, 0.55f, 0.48f, 0.65f), Reg.Oval(0.52f, 0.62f, 0.75f, 0.72f),
    ) + petals(0.5f, 0.33f, 0.14f, 0.08f) + listOf(Reg.Circle(0.5f, 0.33f, 0.08f), Reg.Circle(0.12f, 0.12f, 0.07f))),
    ColorPic("السيارة", "🚗", 0.75f, listOf(
        Reg.Box(0f, 0f, 1f, 0.7f), Reg.Box(0f, 0.7f, 1f, 1f), Reg.Box(0.1f, 0.42f, 0.9f, 0.66f, 0.04f), Reg.Poly(0.25f to 0.43f, 0.35f to 0.24f, 0.65f to 0.24f, 0.75f to 0.43f),
        Reg.Poly(0.3f to 0.41f, 0.37f to 0.28f, 0.48f to 0.28f, 0.48f to 0.41f), Reg.Poly(0.52f to 0.41f, 0.52f to 0.28f, 0.63f to 0.28f, 0.7f to 0.41f),
        Reg.Circle(0.28f, 0.66f, 0.08f), Reg.Circle(0.72f, 0.66f, 0.08f), Reg.Circle(0.28f, 0.66f, 0.035f), Reg.Circle(0.72f, 0.66f, 0.035f), Reg.Box(0.85f, 0.47f, 0.9f, 0.53f),
    )),
    ColorPic("الفراشة", "🦋", 0.75f, listOf(
        Reg.Box(0f, 0f, 1f, 1f), Reg.Oval(0.12f, 0.15f, 0.49f, 0.5f), Reg.Oval(0.51f, 0.15f, 0.88f, 0.5f), Reg.Oval(0.2f, 0.48f, 0.49f, 0.8f), Reg.Oval(0.51f, 0.48f, 0.8f, 0.8f),
        Reg.Circle(0.3f, 0.32f, 0.06f), Reg.Circle(0.7f, 0.32f, 0.06f), Reg.Circle(0.35f, 0.64f, 0.045f), Reg.Circle(0.65f, 0.64f, 0.045f), Reg.Oval(0.46f, 0.2f, 0.54f, 0.82f),
    )),
    ColorPic("البوظة", "🍦", 0.75f, listOf(
        Reg.Box(0f, 0f, 1f, 1f), Reg.Poly(0.32f to 0.5f, 0.68f to 0.5f, 0.5f to 0.95f), Reg.Circle(0.38f, 0.45f, 0.13f), Reg.Circle(0.62f, 0.45f, 0.13f), Reg.Circle(0.5f, 0.3f, 0.14f), Reg.Circle(0.5f, 0.12f, 0.045f),
    )),
    ColorPic("القطار", "🚂", 0.75f, listOf(
        Reg.Box(0f, 0f, 1f, 0.75f), Reg.Box(0f, 0.75f, 1f, 1f), Reg.Box(0.08f, 0.4f, 0.48f, 0.68f, 0.02f), Reg.Box(0.3f, 0.22f, 0.48f, 0.42f), Reg.Box(0.12f, 0.25f, 0.2f, 0.4f),
        Reg.Box(0.33f, 0.26f, 0.45f, 0.36f), Reg.Box(0.54f, 0.38f, 0.92f, 0.68f, 0.02f), Reg.Box(0.6f, 0.44f, 0.71f, 0.56f), Reg.Box(0.75f, 0.44f, 0.86f, 0.56f),
        Reg.Circle(0.18f, 0.7f, 0.06f), Reg.Circle(0.38f, 0.7f, 0.06f), Reg.Circle(0.63f, 0.7f, 0.06f), Reg.Circle(0.83f, 0.7f, 0.06f), Reg.Circle(0.16f, 0.14f, 0.05f), Reg.Circle(0.24f, 0.06f, 0.04f),
    )),
    ColorPic("البالونات", "🎈", 0.75f, listOf(
        Reg.Box(0f, 0f, 1f, 1f), Reg.Oval(0.12f, 0.15f, 0.38f, 0.5f), Reg.Oval(0.38f, 0.08f, 0.64f, 0.43f), Reg.Oval(0.62f, 0.18f, 0.88f, 0.53f),
        Reg.Poly(0.22f to 0.5f, 0.28f to 0.5f, 0.25f to 0.54f), Reg.Poly(0.48f to 0.43f, 0.54f to 0.43f, 0.51f to 0.47f), Reg.Poly(0.72f to 0.53f, 0.78f to 0.53f, 0.75f to 0.57f),
        Reg.Box(0.3f, 0.8f, 0.7f, 0.95f, 0.03f),
    )),
)

@Composable
fun ColoringMenu(ctx: ActCtx) {
    var open by remember { mutableIntStateOf(-1) }
    if (open >= 0) { ColoringScreen(ActCtx(ctx.speaker, ctx.accent, { open = -1 }), COLOR_PICS[open]); return }
    ActFrame(ctx, "التلوين 🎨") {
        LazyVerticalGrid(GridCells.Adaptive(140.dp), Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(COLOR_PICS.indices.toList()) { i ->
                val pic = COLOR_PICS[i]
                Column(Modifier.popIn(i * 40).clip(RoundedCornerShape(22.dp)).background(Color.White).bouncyClick { open = i }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.fillMaxWidth().aspectRatio(1 / pic.aspect)) { pic.regions.forEach { r -> drawPath(r.path(size.width, size.height), Ink, style = Stroke(2f)) } }
                    Text("${pic.emoji} ${pic.name}", fontWeight = FontWeight.Black, color = Ink)
                }
            }
        }
    }
}

@Composable
private fun ColoringScreen(ctx: ActCtx, pic: ColorPic) {
    val fills = remember { mutableStateListOf<Color?>().apply { repeat(pic.regions.size) { add(null) } } }
    var sel by remember { mutableStateOf(COLORS[0]) }
    var party by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    fun scene(s: DrawScope) = with(s) {
        drawRect(Color.White)
        pic.regions.forEachIndexed { i, r -> val p = r.path(size.width, size.height); fills[i]?.let { drawPath(p, it) }; drawPath(p, Ink, style = Stroke(size.width * 0.007f)) }
    }
    ActFrame(ctx, "لوّن ${pic.name} ${pic.emoji}", actions = {
        RoundBtn("🪄") { fills.indices.forEach { if (fills[it] == null) fills[it] = COLORS.random().color }; Sounds.playFx(Fx.MAGIC); party++ }
        Spacer(Modifier.width(6.dp))
        RoundBtn("💾") { if (saveScene(context, 900, (900 * pic.aspect).toInt()) { scene(this) }) { Sounds.playFx(Fx.SHUTTER); ctx.speaker.sayText("حفظنا رسمتك في المعرض!", Lang.FUSHA) } }
    }) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                val w = minOf(maxWidth.value, maxHeight.value / pic.aspect)
                Canvas(Modifier.size(w.dp, (w * pic.aspect).dp).clip(RoundedCornerShape(16.dp)).pointerInput(Unit) {
                    detectTapGestures { p ->
                        val x = p.x / size.width; val y = p.y / size.height
                        val i = pic.regions.indices.lastOrNull { pic.regions[it].hit(x, y, pic.aspect) } ?: return@detectTapGestures
                        fills[i] = sel.color; Sounds.playFx(Fx.POP, 0.6f)
                        if (fills.all { it != null } && party == 0) { party++; Sounds.playFx(Fx.TADA); ctx.speaker.sayText("رائع! لوّنت ${pic.name}", Lang.FUSHA); com.amq.bulbulwords.data.Progress.addStars(1) }
                    }
                }) { scene(this) }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (COLORS + listOf(com.amq.bulbulwords.games.NamedColor("أسود", Color(0xFF212121), "⚫"), com.amq.bulbulwords.games.NamedColor("أبيض", Color.White, "⚪"), com.amq.bulbulwords.games.NamedColor("سماوي", Color(0xFF80DEEA), "🩵"), com.amq.bulbulwords.games.NamedColor("رمادي", Color(0xFF9E9E9E), "🩶"))).forEach { c ->
                    val s = c == sel
                    Box(Modifier.size(if (s) 56.dp else 46.dp).clip(CircleShape).background(c.color).border(if (s) 4.dp else 2.dp, if (s) Ink else Color(0x33000000), CircleShape)
                        .bouncyClick(sound = false) { sel = c; ctx.speaker.sayText(c.name, Lang.FUSHA) })
                }
            }
        }
        Confetti(party)
    }
}

// ─────────────────────────────────── Connect the dots ───────────────────────────────────

class DotPic(val name: String, val emoji: String, val color: Color, val pts: List<Pair<Float, Float>>)

private fun starPts(): List<Pair<Float, Float>> = (0 until 10).map { val a = -Math.PI / 2 + it * Math.PI / 5; val r = if (it % 2 == 0) 0.42f else 0.18f; (0.5f + (Math.cos(a) * r).toFloat()) to (0.5f + (Math.sin(a) * r).toFloat()) }

val DOT_PICS = listOf(
    DotPic("مثلث", "🔺", Color(0xFFE63946), listOf(0.5f to 0.15f, 0.85f to 0.8f, 0.15f to 0.8f)),
    DotPic("بيت", "🏠", Color(0xFFFF7F11), listOf(0.2f to 0.85f, 0.2f to 0.45f, 0.5f to 0.15f, 0.8f to 0.45f, 0.8f to 0.85f)),
    DotPic("معيّن", "🔷", Color(0xFF1E88E5), listOf(0.5f to 0.1f, 0.85f to 0.5f, 0.5f to 0.9f, 0.15f to 0.5f)),
    DotPic("قارب", "⛵", Color(0xFF00A6A6), listOf(0.1f to 0.62f, 0.9f to 0.62f, 0.75f to 0.82f, 0.25f to 0.82f, 0.1f to 0.62f, 0.48f to 0.62f, 0.48f to 0.12f, 0.2f to 0.55f)),
    DotPic("نجمة", "⭐", Color(0xFFFFC300), starPts()),
    DotPic("قلب", "❤️", Color(0xFFFF4D6D), listOf(0.5f to 0.85f, 0.2f to 0.58f, 0.12f to 0.35f, 0.25f to 0.18f, 0.4f to 0.2f, 0.5f to 0.32f, 0.6f to 0.2f, 0.75f to 0.18f, 0.88f to 0.35f, 0.8f to 0.58f)),
    DotPic("سمكة", "🐟", Color(0xFF4CC9F0), listOf(0.1f to 0.5f, 0.3f to 0.3f, 0.55f to 0.28f, 0.72f to 0.45f, 0.9f to 0.3f, 0.9f to 0.7f, 0.72f to 0.55f, 0.55f to 0.72f, 0.3f to 0.7f)),
    DotPic("صاروخ", "🚀", Color(0xFF8E44AD), listOf(0.5f to 0.08f, 0.64f to 0.3f, 0.64f to 0.68f, 0.78f to 0.86f, 0.5f to 0.76f, 0.22f to 0.86f, 0.36f to 0.68f, 0.36f to 0.3f)),
)

@Composable
fun DotsAct(ctx: ActCtx) {
    var idx by remember { mutableIntStateOf(0) }
    val pic = DOT_PICS[idx]
    var next by remember(idx) { mutableIntStateOf(0) }
    var party by remember { mutableIntStateOf(0) }
    val done = next >= pic.pts.size + 1
    val tm = rememberTextMeasurer()
    val tc = remember { TextCache(tm) }
    LaunchedEffect(idx) { ctx.speaker.sayText("وصّل النقاط بالترتيب", Lang.FUSHA) }
    ActFrame(ctx, "وصّل النقاط ✏️") {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (done) "${pic.emoji} ${pic.name}!" else "ابدأ من ١ ثم اتبع الأرقام", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ink, modifier = Modifier.padding(6.dp))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                val side = minOf(maxWidth.value, maxHeight.value).dp
                Canvas(Modifier.size(side).clip(RoundedCornerShape(26.dp)).background(Color.White).pointerInput(idx) {
                    fun touch(p: Offset) {
                        if (next > pic.pts.size) return
                        // next dot index to reach: dot number `next` (1-based); after the last, close back to dot 1
                        val target = if (next >= pic.pts.size) 0 else next
                        val pt = pic.pts[target]
                        if (hypot(p.x - pt.first * size.width, p.y - pt.second * size.height) < size.width * 0.07f) {
                            next++
                            if (next <= pic.pts.size) { Sounds.playFx(Fx.STAR, 0.5f); ctx.speaker.sayText(NUM_AR.getOrElse(next) { "$next" }, Lang.FUSHA) }
                            else { Sounds.playFx(Fx.TADA); party++; ctx.speaker.sayText(pic.name, Lang.FUSHA); com.amq.bulbulwords.data.Progress.addStars(1) }
                        }
                    }
                    detectDragGestures(onDragStart = { touch(it) }) { c, _ -> c.consume(); touch(c.position) }
                }.pointerInput(idx) { detectTapGestures { p ->
                    if (next > pic.pts.size) return@detectTapGestures
                    val target = if (next >= pic.pts.size) 0 else next
                    val pt = pic.pts[target]
                    if (hypot(p.x - pt.first * size.width, p.y - pt.second * size.height) < size.width * 0.07f) {
                        next++
                        if (next <= pic.pts.size) { Sounds.playFx(Fx.STAR, 0.5f); ctx.speaker.sayText(NUM_AR.getOrElse(next) { "$next" }, Lang.FUSHA) }
                        else { Sounds.playFx(Fx.TADA); party++; ctx.speaker.sayText(pic.name, Lang.FUSHA); com.amq.bulbulwords.data.Progress.addStars(1) }
                    }
                } }) {
                    val w = size.width
                    fun at(i: Int) = Offset(pic.pts[i].first * w, pic.pts[i].second * w)
                    if (done) drawPath(Path().apply { moveTo(at(0).x, at(0).y); for (i in 1 until pic.pts.size) lineTo(at(i).x, at(i).y); close() }, pic.color.copy(alpha = 0.6f))
                    val connected = (next - 1).coerceAtMost(pic.pts.size - 1)
                    for (i in 1..connected) drawLine(pic.color, at(i - 1), at(i), w * 0.018f, StrokeCap.Round)
                    if (done) drawLine(pic.color, at(pic.pts.size - 1), at(0), w * 0.018f, StrokeCap.Round)
                    pic.pts.indices.forEach { i ->
                        val isNext = !done && (if (next == pic.pts.size) i == 0 else i == next)
                        drawCircle(if (i < next) pic.color else if (isNext) Color(0xFFFFD166) else Color(0xFF9E9E9E), w * (if (isNext) 0.035f else 0.025f), at(i))
                        drawCentered(tc.get("${i + 1}", 16, Ink, true), at(i) + Offset(0f, -w * 0.06f))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                RoundBtn("➡️", enabled = idx > 0) { idx-- }
                RoundBtn("🔄") { next = 0 }
                RoundBtn("⬅️", enabled = idx < DOT_PICS.size - 1) { idx++ }
            }
        }
        Confetti(party)
    }
}

// ─────────────────────────────────── Pixel art ───────────────────────────────────

private val PIX_COLORS = listOf(Color.White, Color(0xFFE63946), Color(0xFFFF7F11), Color(0xFFFFC300), Color(0xFF2EAD5B), Color(0xFF1E88E5), Color(0xFF8E44AD), Color(0xFFFF7EB6), Color(0xFF8D5524), Color(0xFF212121))

class PixTemplate(val name: String, val emoji: String, val rows: List<String>)

val PIX_TEMPLATES = listOf(
    PixTemplate("قلب", "❤️", listOf("........", ".11..11.", "11111111", "11111111", ".111111.", "..1111..", "...11...", "........")),
    PixTemplate("وجه مبتسم", "😊", listOf("..3333..", ".333333.", "33933933", "33333333", "39333393", "33999933", ".333333.", "..3333..")),
    PixTemplate("شجرة", "🌳", listOf("...44...", "..4444..", ".444444.", "44444444", ".444444.", "...88...", "...88...", "..8888..")),
    PixTemplate("تفاحة", "🍎", listOf("....8...", "...84...", ".111111.", "11111111", "11111111", "11111111", ".111111.", "..1..1..")),
    PixTemplate("بيت", "🏠", listOf("...11...", "..1111..", ".111111.", "11111111", ".222222.", ".252252.", ".222882.", ".222882.")),
    PixTemplate("سمكة", "🐟", listOf("........", "...55...", "5.5555..", "55555955", "55555555", "5.5555..", "...55...", "........")),
    PixTemplate("فطر", "🍄", listOf("..1111..", ".111111.", "11.11.11", "11111111", "...88...", "...88...", "..8888..", "........")),
    PixTemplate("بطة", "🐥", listOf("..333...", ".33933..", ".333322.", "..333...", ".33333..", "3333333.", ".33333..", "..2.2...")),
)

@Composable
fun PixelMenu(ctx: ActCtx) {
    var mode by remember { mutableIntStateOf(-1) } // -1 menu, 100/101 free 8/12, else template index
    if (mode >= 0) { PixelScreen(ActCtx(ctx.speaker, ctx.accent, { mode = -1 }), if (mode >= 100) null else PIX_TEMPLATES[mode], if (mode == 101) 12 else 8); return }
    ActFrame(ctx, "رسم المربعات 🟩") {
        LazyVerticalGrid(GridCells.Adaptive(120.dp), Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(listOf(100, 101) + PIX_TEMPLATES.indices) { m ->
                Column(Modifier.clip(RoundedCornerShape(22.dp)).background(Color.White).bouncyClick { mode = m }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (m == 100) "▦" else if (m == 101) "▩" else PIX_TEMPLATES[m].emoji, fontSize = 50.sp, color = ctx.accent)
                    Text(if (m == 100) "حر ٨×٨" else if (m == 101) "حر ١٢×١٢" else "لوّن بالأرقام: " + PIX_TEMPLATES[m].name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 13.sp, maxLines = 3, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun PixelScreen(ctx: ActCtx, tpl: PixTemplate?, n: Int) {
    val target = remember { tpl?.rows?.map { r -> r.padEnd(n, '.').map { ch -> if (ch.isDigit()) ch - '0' else 0 } }?.flatten() }
    val cells = remember { mutableStateListOf<Int>().apply { repeat(n * n) { add(0) } } }
    var sel by remember { mutableIntStateOf(1) }
    var party by remember { mutableIntStateOf(0) }
    val tm = rememberTextMeasurer()
    val tc = remember { TextCache(tm) }
    val context = LocalContext.current
    fun scene(s: DrawScope) = with(s) {
        val cs = size.width / n
        drawRect(Color.White)
        for (i in 0 until n * n) { val x = i % n; val y = i / n; if (cells[i] != 0) drawRect(PIX_COLORS[cells[i]], Offset(x * cs, y * cs), Size(cs, cs)) }
    }
    ActFrame(ctx, if (tpl != null) "لوّن بالأرقام ${tpl.emoji}" else "رسم المربعات 🟩", actions = {
        RoundBtn("🗑️") { cells.indices.forEach { cells[it] = 0 } }
        Spacer(Modifier.width(6.dp))
        RoundBtn("💾") { if (saveScene(context, 800, 800) { scene(this) }) { Sounds.playFx(Fx.SHUTTER); ctx.speaker.sayText("حفظنا رسمتك في المعرض!", Lang.FUSHA) } }
    }) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                    val side = minOf(maxWidth.value, maxHeight.value).dp
                    Canvas(Modifier.size(side).clip(RoundedCornerShape(12.dp)).pointerInput(Unit) {
                        fun paint(p: Offset) {
                            val x = (p.x / size.width * n).toInt(); val y = (p.y / size.height * n).toInt()
                            if (x !in 0 until n || y !in 0 until n) return
                            val i = y * n + x
                            if (cells[i] == sel) return
                            if (target != null && target[i] != sel && sel != 0) { Sounds.playFx(Fx.WRONG_SOFT, 0.3f); return }
                            cells[i] = sel; Sounds.playFx(Fx.POP, 0.3f)
                            if (target != null && cells.indices.all { cells[it] == target[it] }) { party++; Sounds.playFx(Fx.TADA); ctx.speaker.sayText("رائع! ${tpl!!.name}", Lang.FUSHA); com.amq.bulbulwords.data.Progress.addStars(1) }
                        }
                        detectDragGestures(onDragStart = { paint(it) }) { c, _ -> c.consume(); paint(c.position) }
                    }.pointerInput(Unit) { detectTapGestures { p ->
                        val x = (p.x / size.width * n).toInt(); val y = (p.y / size.height * n).toInt()
                        if (x !in 0 until n || y !in 0 until n) return@detectTapGestures
                        val i = y * n + x
                        if (target != null && target[i] != sel && sel != 0) { Sounds.playFx(Fx.WRONG_SOFT, 0.3f); return@detectTapGestures }
                        cells[i] = if (cells[i] == sel && target == null) 0 else sel; Sounds.playFx(Fx.POP, 0.3f)
                        if (target != null && cells.indices.all { cells[it] == target[it] }) { party++; Sounds.playFx(Fx.TADA); ctx.speaker.sayText("رائع! ${tpl!!.name}", Lang.FUSHA); com.amq.bulbulwords.data.Progress.addStars(1) }
                    } }) {
                        scene(this)
                        val cs = size.width / n
                        for (k in 0..n) { drawLine(Color(0x22000000), Offset(k * cs, 0f), Offset(k * cs, size.height), 2f); drawLine(Color(0x22000000), Offset(0f, k * cs), Offset(size.width, k * cs), 2f) }
                        if (target != null) for (i in 0 until n * n) if (target[i] != 0 && cells[i] != target[i]) drawCentered(tc.get("${target[i]}", 14, Color(0xFF757575), true), Offset((i % n + 0.5f) * cs, (i / n + 0.5f) * cs))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PIX_COLORS.indices.drop(1).forEach { i ->
                    val s = i == sel
                    Box(Modifier.size(if (s) 56.dp else 46.dp).clip(CircleShape).background(PIX_COLORS[i]).border(if (s) 4.dp else 2.dp, if (s) Color(0xFFFFD166) else Color(0x33000000), CircleShape)
                        .bouncyClick(sound = false) { sel = i; Sounds.playFx(Fx.TICK, 0.4f) }, contentAlignment = Alignment.Center) {
                        if (tpl != null) Text("$i", color = if (i == 3 || i == 0) Ink else Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                    }
                }
                Box(Modifier.size(if (sel == 0) 56.dp else 46.dp).clip(CircleShape).background(Color.White).border(if (sel == 0) 4.dp else 2.dp, Color(0x33000000), CircleShape).bouncyClick { sel = 0 }, contentAlignment = Alignment.Center) { Text("🧽", fontSize = 22.sp) }
            }
        }
        Confetti(party)
    }
}
