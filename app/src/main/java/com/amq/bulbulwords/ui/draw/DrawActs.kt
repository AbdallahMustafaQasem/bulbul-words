package com.amq.bulbulwords.ui.draw

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.Engage
import com.amq.bulbulwords.data.Fx
import com.amq.bulbulwords.data.Lang
import com.amq.bulbulwords.data.Sounds
import com.amq.bulbulwords.games.Ink
import com.amq.bulbulwords.ui.ActCtx
import com.amq.bulbulwords.ui.ActDef
import com.amq.bulbulwords.ui.ActFrame
import com.amq.bulbulwords.ui.MenuItem
import com.amq.bulbulwords.ui.PictureMenu
import com.amq.bulbulwords.ui.motion.Confetti
import com.amq.bulbulwords.ui.motion.bouncyClick
import com.amq.bulbulwords.ui.motion.popIn
import com.amq.bulbulwords.ui.motion.pulse
import java.io.File
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

fun drawActs(): List<ActDef> = listOf(
    ActDef("trace_ar", "تتبّع الحروف العربية", "أ", Color(0xFFE76F51)) { TraceMenu(it, TRACE_AR, "الحروف العربية") },
    ActDef("trace_en", "تتبّع الحروف الإنجليزية", "A", Color(0xFF2A9D8F)) { TraceMenu(it, TRACE_EN, "English letters") },
    ActDef("trace_num", "تتبّع الأرقام", "🔢", Color(0xFF8338EC)) { TraceMenu(it, TRACE_NUM, "الأرقام") },
    ActDef("trace_shape", "تتبّع الأشكال", "⭐", Color(0xFFFF006E)) { TraceMenu(it, TRACE_SHAPES, "الأشكال") },
    ActDef("trace_line", "تتبّع الخطوط", "〰️", Color(0xFF3A86FF)) { TraceMenu(it, TRACE_LINES, "الخطوط") },
    ActDef("board", "لوح الرسم", "🖍️", Color(0xFFFFB703)) { DrawBoard(it, BoardMode.NORMAL) },
    ActDef("coloring", "التلوين", "🎨", Color(0xFF06D6A0)) { ColoringMenu(it) },
    ActDef("dots", "وصّل النقاط", "✏️", Color(0xFFEF476F)) { DotsAct(it) },
    ActDef("neon", "الرسم المضيء", "✨", Color(0xFF7209B7)) { DrawBoard(it, BoardMode.NEON) },
    ActDef("water", "الألوان المائية", "💧", Color(0xFF4CC9F0)) { DrawBoard(it, BoardMode.WATER) },
    ActDef("pixel", "رسم المربعات", "🟩", Color(0xFF52B788)) { PixelMenu(it) },
    ActDef("gallery", "معرض رسوماتي", "🖼️", Color(0xFFB5838D)) { GalleryAct(it) },
)

val PALETTE = listOf(
    Color(0xFFE63946), Color(0xFFFF7F11), Color(0xFFFFC300), Color(0xFF2EAD5B), Color(0xFF1E88E5), Color(0xFF8E44AD),
    Color(0xFFFF7EB6), Color(0xFF8D5524), Color(0xFF212121), Color(0xFFFFFFFF), Color(0xFF80DEEA), Color(0xFFA5D6A7),
)

@Composable
fun ColorRow(selected: Color, colors: List<Color> = PALETTE, rainbow: Boolean = false, onRainbow: () -> Unit = {}, onPick: (Color) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        colors.forEach { c ->
            val sel = c == selected && !rainbow
            Box(Modifier.size(if (sel) 52.dp else 44.dp).clip(CircleShape).background(c).border(if (sel) 4.dp else 2.dp, if (sel) Ink else Color(0x33000000), CircleShape)
                .bouncyClick(sound = false) { Sounds.playFx(Fx.TICK, 0.4f); onPick(c) })
        }
        Box(Modifier.size(if (rainbow) 52.dp else 44.dp).clip(CircleShape).background(Brush.sweepGradient(PALETTE.take(6) + PALETTE[0])).border(if (rainbow) 4.dp else 0.dp, Ink, CircleShape)
            .bouncyClick(sound = false) { Sounds.playFx(Fx.MAGIC, 0.4f); onRainbow() })
    }
}

// ─────────────────────────────────── Tracing ───────────────────────────────────

class TraceItem(val label: String, val say: String, val lang: Lang = Lang.FUSHA, val translate: Boolean = true, val draw: (android.graphics.Canvas, Float, Paint) -> Unit)

private fun textItem(t: String, say: String = t, lang: Lang = Lang.FUSHA, translate: Boolean = true) = TraceItem(t, say, lang, translate) { c, s, p ->
    p.style = Paint.Style.FILL; p.textSize = s * 0.72f; p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.DEFAULT_BOLD
    val fm = p.fontMetrics; c.drawText(t, s / 2, s / 2 - (fm.ascent + fm.descent) / 2, p)
}

private fun strokeItem(label: String, say: String, path: (android.graphics.Path, Float) -> Unit) = TraceItem(label, say) { c, s, p ->
    p.style = Paint.Style.STROKE; p.strokeWidth = s * 0.08f; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
    val ph = android.graphics.Path(); path(ph, s); c.drawPath(ph, p)
}

private val AR_NAMES = listOf("أ" to "ألف", "ب" to "باء", "ت" to "تاء", "ث" to "ثاء", "ج" to "جيم", "ح" to "حاء", "خ" to "خاء", "د" to "دال", "ذ" to "ذال", "ر" to "راء", "ز" to "زاي", "س" to "سين", "ش" to "شين", "ص" to "صاد", "ض" to "ضاد", "ط" to "طاء", "ظ" to "ظاء", "ع" to "عين", "غ" to "غين", "ف" to "فاء", "ق" to "قاف", "ك" to "كاف", "ل" to "لام", "م" to "ميم", "ن" to "نون", "هـ" to "هاء", "و" to "واو", "ي" to "ياء")
val TRACE_AR = AR_NAMES.map { textItem(it.first, it.second, translate = false) } // letter names stay Arabic
val TRACE_EN = ('A'..'Z').map { textItem("$it", "$it", Lang.EN) } + ('a'..'z').map { textItem("$it", "$it", Lang.EN) }
val TRACE_NUM = listOf("٠", "١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩").mapIndexed { i, d -> textItem(d, com.amq.bulbulwords.games.NUM_AR[i]) } + (0..9).map { textItem("$it", com.amq.bulbulwords.games.NUM_AR[it]) }
val TRACE_SHAPES = listOf(
    strokeItem("⚪", "دائرة") { p, s -> p.addCircle(s / 2, s / 2, s * 0.32f, android.graphics.Path.Direction.CW) },
    strokeItem("⬜", "مربع") { p, s -> p.addRect(s * 0.2f, s * 0.2f, s * 0.8f, s * 0.8f, android.graphics.Path.Direction.CW) },
    strokeItem("🔺", "مثلث") { p, s -> p.moveTo(s / 2, s * 0.15f); p.lineTo(s * 0.85f, s * 0.82f); p.lineTo(s * 0.15f, s * 0.82f); p.close() },
    strokeItem("▭", "مستطيل") { p, s -> p.addRect(s * 0.1f, s * 0.3f, s * 0.9f, s * 0.7f, android.graphics.Path.Direction.CW) },
    strokeItem("⭐", "نجمة") { p, s ->
        for (i in 0 until 10) { val a = -Math.PI / 2 + i * Math.PI / 5; val r = if (i % 2 == 0) s * 0.4f else s * 0.17f; val x = (s / 2 + Math.cos(a) * r).toFloat(); val y = (s / 2 + Math.sin(a) * r).toFloat(); if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }; p.close()
    },
    strokeItem("❤️", "قلب") { p, s -> p.moveTo(s / 2, s * 0.82f); p.cubicTo(s * -0.05f, s * 0.45f, s * 0.25f, s * 0.05f, s / 2, s * 0.32f); p.cubicTo(s * 0.75f, s * 0.05f, s * 1.05f, s * 0.45f, s / 2, s * 0.82f) },
    strokeItem("🔷", "معيّن") { p, s -> p.moveTo(s / 2, s * 0.12f); p.lineTo(s * 0.82f, s / 2); p.lineTo(s / 2, s * 0.88f); p.lineTo(s * 0.18f, s / 2); p.close() },
    strokeItem("🥚", "بيضاوي") { p, s -> p.addOval(s * 0.15f, s * 0.28f, s * 0.85f, s * 0.72f, android.graphics.Path.Direction.CW) },
    strokeItem("🌙", "هلال") { p, s -> p.moveTo(s * 0.6f, s * 0.15f); p.cubicTo(s * 0.05f, s * 0.2f, s * 0.05f, s * 0.8f, s * 0.6f, s * 0.85f); p.cubicTo(s * 0.3f, s * 0.7f, s * 0.3f, s * 0.3f, s * 0.6f, s * 0.15f) },
)
val TRACE_LINES = listOf(
    strokeItem("➖", "خط أفقي") { p, s -> p.moveTo(s * 0.1f, s / 2); p.lineTo(s * 0.9f, s / 2) },
    strokeItem("|", "خط عمودي") { p, s -> p.moveTo(s / 2, s * 0.1f); p.lineTo(s / 2, s * 0.9f) },
    strokeItem("╱", "خط مائل") { p, s -> p.moveTo(s * 0.15f, s * 0.85f); p.lineTo(s * 0.85f, s * 0.15f) },
    strokeItem("〰️", "خط متموج") { p, s -> p.moveTo(s * 0.05f, s / 2); for (i in 0 until 4) p.quadTo(s * (0.05f + 0.225f * i + 0.1125f), if (i % 2 == 0) s * 0.25f else s * 0.75f, s * (0.05f + 0.225f * (i + 1)), s / 2) },
    strokeItem("⚡", "خط متعرج") { p, s -> p.moveTo(s * 0.08f, s * 0.65f); for (i in 1..6) p.lineTo(s * (0.08f + i * 0.14f), if (i % 2 == 1) s * 0.35f else s * 0.65f) },
    strokeItem("🌀", "حلزون") { p, s -> for (i in 0..120) { val a = i / 120.0 * 4 * Math.PI; val r = s * 0.04f + s * 0.34f * i / 120f; val x = (s / 2 + Math.cos(a) * r).toFloat(); val y = (s / 2 + Math.sin(a) * r).toFloat(); if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) } },
    strokeItem("🌈", "قوس") { p, s -> p.addArc(s * 0.12f, s * 0.25f, s * 0.88f, s * 1.0f, 180f, 180f) },
    strokeItem("⛰️", "جبال") { p, s -> p.moveTo(s * 0.05f, s * 0.8f); p.lineTo(s * 0.3f, s * 0.3f); p.lineTo(s * 0.5f, s * 0.6f); p.lineTo(s * 0.7f, s * 0.2f); p.lineTo(s * 0.95f, s * 0.8f) },
)

/** Cells of an n×n grid that the item covers. */
private fun inkCells(item: TraceItem, n: Int): List<Int> {
    val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    item.draw(c, n.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK })
    val out = ArrayList<Int>()
    for (y in 0 until n) for (x in 0 until n) if ((bmp.getPixel(x, y) ushr 24) > 110) out.add(y * n + x)
    bmp.recycle()
    return out
}

@Composable
private fun TraceMenu(ctx: ActCtx, items: List<TraceItem>, title: String) {
    var open by remember { mutableIntStateOf(-1) }
    if (open >= 0) { TraceScreen(ctx, items, open, onIndex = { open = it }, onBack = { open = -1 }); return }
    ActFrame(ctx, title) {
        LazyVerticalGrid(GridCells.Adaptive(84.dp), Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items.indices.toList()) { i ->
                Box(Modifier.aspectRatio(1f).popIn(i * 15).clip(RoundedCornerShape(22.dp)).background(Color.White).bouncyClick { open = i }, contentAlignment = Alignment.Center) {
                    Text(items[i].label, fontSize = 40.sp, fontWeight = FontWeight.Black, color = ctx.accent)
                }
            }
        }
    }
}

@Composable
private fun TraceScreen(ctx: ActCtx, items: List<TraceItem>, index: Int, onIndex: (Int) -> Unit, onBack: () -> Unit) {
    val item = items[index]
    val n = 40
    val cells = remember(index) { inkCells(item, n) }
    val covered = remember(index) { mutableStateMapOf<Int, Boolean>() }
    val strokes = remember(index) { mutableStateListOf<MutableList<Offset>>() }
    var tick by remember { mutableIntStateOf(0) }
    var done by remember(index) { mutableStateOf(false) }
    var party by remember { mutableIntStateOf(0) }
    var color by remember { mutableStateOf(PALETTE[0]) }
    LaunchedEffect(index) { ctx.speaker.sayText(item.say, item.lang, translate = item.translate) }
    val progress = if (cells.isEmpty()) 0f else covered.size / cells.size.toFloat()
    ActFrame(ActCtx(ctx.speaker, ctx.accent, onBack), "تتبّع: ${item.label}") {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(14.dp).clip(RoundedCornerShape(50)).background(Color.White)) {
                val p by animateFloatAsState(progress / 0.88f, label = "p")
                Box(Modifier.fillMaxWidth(p.coerceIn(0f, 1f)).height(14.dp).background(ctx.accent))
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                val side = min(maxWidth.value, maxHeight.value).dp
                Canvas(Modifier.size(side).clip(RoundedCornerShape(30.dp)).background(Color.White).pointerInput(index) {
                    val s = size.width.toFloat()
                    fun mark(p: Offset) {
                        val cs = s / n; val rad = s * 0.055f
                        val x0 = ((p.x - rad) / cs).toInt().coerceAtLeast(0); val x1 = ((p.x + rad) / cs).toInt().coerceAtMost(n - 1)
                        val y0 = ((p.y - rad) / cs).toInt().coerceAtLeast(0); val y1 = ((p.y + rad) / cs).toInt().coerceAtMost(n - 1)
                        for (y in y0..y1) for (x in x0..x1) if (hypot((x + 0.5f) * cs - p.x, (y + 0.5f) * cs - p.y) < rad) { val k = y * n + x; if (k in cellSet(cells)) covered[k] = true }
                    }
                    detectDragGestures(onDragStart = { strokes.add(mutableListOf(it)); mark(it) }, onDragEnd = {
                        if (!done && covered.size >= cells.size * 0.88f) { done = true; party++; Sounds.playFx(Fx.TADA); ctx.speaker.sayText(item.say, item.lang, translate = item.translate); com.amq.bulbulwords.data.Progress.addStars(1) }
                    }) { c, _ ->
                        c.consume(); strokes.lastOrNull()?.add(c.position); mark(c.position); tick++
                        if (tick % 10 == 0) Sounds.playFx(Fx.SHAKER, 0.12f)
                    }
                }) {
                    tick.let { }
                    val s = size.width
                    drawIntoCanvas { cv ->
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = android.graphics.Color.argb(55, 0, 0, 0) }
                        item.draw(cv.nativeCanvas, s, paint)
                    }
                    strokes.forEach { pts ->
                        if (pts.size > 1) {
                            val p = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                            drawPath(p, color, style = Stroke(s * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        } else if (pts.size == 1) drawCircle(color, s * 0.035f, pts[0])
                    }
                }
                if (done) Text("⭐", fontSize = 90.sp, modifier = Modifier.align(Alignment.TopEnd).popIn().pulse())
            }
            ColorRow(color) { color = it }
            Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                RoundBtn("➡️", enabled = index > 0) { onIndex(index - 1) }
                RoundBtn("🔊") { ctx.speaker.sayText(item.say, item.lang, translate = item.translate) }
                RoundBtn("🔄") { strokes.clear(); covered.clear(); done = false }
                RoundBtn("⬅️", enabled = index < items.size - 1) { onIndex(index + 1) }
            }
        }
        Confetti(party)
    }
}

private val cellCache = HashMap<List<Int>, Set<Int>>()
private fun cellSet(cells: List<Int>): Set<Int> = cellCache.getOrPut(cells) { cells.toHashSet() }

@Composable
fun RoundBtn(text: String, enabled: Boolean = true, color: Color = Color.White, onClick: () -> Unit) {
    Box(Modifier.size(60.dp).clip(CircleShape).background(if (enabled) color else color.copy(alpha = 0.4f)).bouncyClick(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 28.sp)
    }
}

// ─────────────────────────────────── Drawing board ───────────────────────────────────

enum class BoardMode { NORMAL, NEON, WATER }
class Stroke2(val color: Color, val width: Float, val rainbow: Boolean, val eraser: Boolean, val points: MutableList<Offset> = mutableListOf())
class Sticker(val emoji: String, val at: Offset, val size: Float)

private val STICKERS = listOf("⭐" to Fx.STAR, "❤️" to Fx.KISS, "🌸" to Fx.MAGIC, "🐱" to Fx.CUCKOO, "🐶" to Fx.BOING, "🦋" to Fx.SWOOSH, "🌈" to Fx.TADA, "☀️" to Fx.CHEER, "🚂" to Fx.TOOT, "🎈" to Fx.POP, "🐟" to Fx.BUBBLES, "🍦" to Fx.SLIDE_UP, "🦄" to Fx.MAGIC, "🌙" to Fx.TRIANGLE, "🚀" to Fx.ROCKET, "🍎" to Fx.POP)

private fun rainbowAt(i: Int): Color = Color.hsv((i * 6f) % 360f, 0.85f, 1f)

@Composable
private fun DrawBoard(ctx: ActCtx, mode: BoardMode) {
    val strokes = remember { mutableStateListOf<Stroke2>() }
    val stickers = remember { mutableStateListOf<Sticker>() }
    val history = remember { mutableStateListOf<Int>() } // 0 = stroke, 1 = sticker
    var color by remember { mutableStateOf(if (mode == BoardMode.NEON) Color(0xFF00F5D4) else PALETTE[0]) }
    var width by remember { mutableStateOf(1) }
    var rainbow by remember { mutableStateOf(false) }
    var eraser by remember { mutableStateOf(false) }
    var sticker by remember { mutableStateOf<Pair<String, Fx>?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    var flash by remember { mutableIntStateOf(0) }
    var showStickers by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val bg = when (mode) { BoardMode.NEON -> Color(0xFF0B0B1E); BoardMode.WATER -> Color(0xFFFFFBF2); else -> Color.White }
    val widths = listOf(0.012f, 0.025f, 0.05f)
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    val title = when (mode) { BoardMode.NEON -> "الرسم المضيء ✨"; BoardMode.WATER -> "الألوان المائية 💧"; else -> "لوح الرسم 🖍️" }
    ActFrame(ctx, title, actions = {
        RoundBtn("↩️", enabled = history.isNotEmpty()) { if (history.removeLastOrNull() == 1) stickers.removeLastOrNull() else strokes.removeLastOrNull(); Sounds.playFx(Fx.SLIDE_DOWN, 0.4f) }
        Spacer(Modifier.width(6.dp))
        RoundBtn("💾") {
            val f = saveDrawing(context, canvasSize, bg, strokes, stickers, mode, widths)
            if (f != null) { Sounds.playFx(Fx.SHUTTER); flash++; ctx.speaker.sayText("حفظنا رسمتك في المعرض!", Lang.FUSHA) }
        }
    }) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(10.dp).clip(RoundedCornerShape(24.dp)).background(bg)) {
                Canvas(Modifier.fillMaxSize().pointerInput(mode) {
                    detectTapGestures { p ->
                        val st = sticker
                        if (st != null) { stickers.add(Sticker(st.first, p, size.width * 0.12f)); history.add(1); Sounds.playFx(st.second); tick++ }
                    }
                }.pointerInput(mode) {
                    detectDragGestures(onDragStart = { p ->
                        if (sticker != null) return@detectDragGestures
                        strokes.add(Stroke2(color, size.width * widths[width] * (if (mode == BoardMode.WATER) 2.2f else 1f), rainbow, eraser, mutableListOf(p))); history.add(0)
                    }) { c, _ ->
                        if (sticker != null) return@detectDragGestures
                        c.consume(); strokes.lastOrNull()?.points?.add(c.position); tick++
                        if (tick % 14 == 0) Sounds.playFx(if (mode == BoardMode.NEON) Fx.ZAP else Fx.SHAKER, 0.08f)
                    }
                }) {
                    tick.let { }
                    canvasSize = size
                    if (mode == BoardMode.WATER) drawPaperTexture()
                    strokes.forEach { drawStroke2(it, mode, bg) }
                    stickers.forEach { s -> drawEmoji(s.emoji, s.at, s.size) }
                }
                if (flash > 0) FlashOverlay(flash)
            }
            if (showStickers) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    STICKERS.forEach { st ->
                        Text(st.first, fontSize = 34.sp, modifier = Modifier.clip(CircleShape).background(if (sticker == st) Color(0xFFFFD166) else Color.Transparent).bouncyClick { sticker = st }.padding(6.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(0, 1, 2).forEach { w ->
                    Box(Modifier.size(48.dp).clip(CircleShape).background(if (width == w && !eraser && sticker == null) Color(0xFFFFD166) else Color.White).bouncyClick { width = w; eraser = false; sticker = null }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size((8 + w * 9).dp).clip(CircleShape).background(color))
                    }
                }
                RoundBtn("🧽", color = if (eraser) Color(0xFFFFD166) else Color.White) { eraser = !eraser; sticker = null }
                RoundBtn("🌟", color = if (showStickers) Color(0xFFFFD166) else Color.White) { showStickers = !showStickers; if (!showStickers) sticker = null }
                RoundBtn("🗑️") { strokes.clear(); stickers.clear(); history.clear(); Sounds.playFx(Fx.SWOOSH) }
            }
            ColorRow(color, colors = if (mode == BoardMode.NEON) NEON else PALETTE, rainbow = rainbow, onRainbow = { rainbow = true; eraser = false; sticker = null }) { color = it; rainbow = false; eraser = false; sticker = null }
        }
    }
}

private val NEON = listOf(Color(0xFF00F5D4), Color(0xFFFF00E5), Color(0xFFFEE440), Color(0xFF00BBF9), Color(0xFFFF5400), Color(0xFF9B5DE5), Color(0xFF39FF14), Color(0xFFFFFFFF))

@Composable
private fun FlashOverlay(trigger: Int) {
    val a = remember(trigger) { androidx.compose.animation.core.Animatable(0.9f) }
    LaunchedEffect(trigger) { a.animateTo(0f, tween(450)) }
    Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = a.value)))
}

private fun DrawScope.drawPaperTexture() {
    for (i in 0 until 60) drawCircle(Color(0x08A0522D), size.minDimension * 0.08f, Offset(size.width * ((i * 37 % 100) / 100f), size.height * ((i * 53 % 100) / 100f)))
}

private fun DrawScope.drawStroke2(s: Stroke2, mode: BoardMode, bg: Color) {
    val pts = s.points
    if (pts.isEmpty()) return
    if (s.rainbow && !s.eraser) {
        for (i in 1 until pts.size) drawLine(rainbowAt(i), pts[i - 1], pts[i], s.width, StrokeCap.Round)
        if (mode == BoardMode.NEON) for (i in 1 until pts.size) drawLine(rainbowAt(i).copy(alpha = 0.25f), pts[i - 1], pts[i], s.width * 3, StrokeCap.Round)
        return
    }
    val path = Path().apply { moveTo(pts[0].x, pts[0].y); if (pts.size == 1) lineTo(pts[0].x + 0.1f, pts[0].y); for (i in 1 until pts.size) { val m = (pts[i - 1] + pts[i]) / 2f; quadraticTo(pts[i - 1].x, pts[i - 1].y, m.x, m.y) }; lineTo(pts.last().x, pts.last().y) }
    val c = if (s.eraser) bg else s.color
    when {
        s.eraser -> drawPath(path, c, style = Stroke(s.width * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        mode == BoardMode.NEON -> {
            drawPath(path, c.copy(alpha = 0.15f), style = Stroke(s.width * 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, c.copy(alpha = 0.35f), style = Stroke(s.width * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, Color.White.copy(alpha = 0.9f), style = Stroke(s.width * 0.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        mode == BoardMode.WATER -> {
            drawPath(path, c.copy(alpha = 0.18f), style = Stroke(s.width * 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, c.copy(alpha = 0.22f), style = Stroke(s.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, c.copy(alpha = 0.25f), style = Stroke(s.width * 0.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        else -> drawPath(path, c, style = Stroke(s.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawEmoji(e: String, at: Offset, size: Float) = drawIntoCanvas { cv ->
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; textAlign = Paint.Align.CENTER }
    val fm = p.fontMetrics
    cv.nativeCanvas.drawText(e, at.x, at.y - (fm.ascent + fm.descent) / 2, p)
}

fun drawingsDir(context: android.content.Context) = File(context.filesDir, "drawings").apply { mkdirs() }

private fun saveDrawing(context: android.content.Context, size: Size, bg: Color, strokes: List<Stroke2>, stickers: List<Sticker>, mode: BoardMode, widths: List<Float>): File? = runCatching {
    if (size.width <= 0 || size.height <= 0) return null
    val bmp = Bitmap.createBitmap(size.width.toInt(), size.height.toInt(), Bitmap.Config.ARGB_8888)
    val img = bmp.asImageBitmap()
    val cv = androidx.compose.ui.graphics.Canvas(img)
    androidx.compose.ui.graphics.drawscope.CanvasDrawScope().draw(androidx.compose.ui.unit.Density(1f), androidx.compose.ui.unit.LayoutDirection.Ltr, cv, size) {
        drawRect(bg)
        if (mode == BoardMode.WATER) drawPaperTexture()
        strokes.forEach { drawStroke2(it, mode, bg) }
        stickers.forEach { drawEmoji(it.emoji, it.at, it.size) }
    }
    val f = File(drawingsDir(context), "d_${System.currentTimeMillis()}.png")
    f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bmp.recycle()
    f
}.getOrNull()

/** Saves any bitmap-producing scene (coloring, pixel art) to the gallery. */
fun saveScene(context: android.content.Context, w: Int, h: Int, draw: DrawScope.() -> Unit): Boolean = runCatching {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = androidx.compose.ui.graphics.Canvas(bmp.asImageBitmap())
    androidx.compose.ui.graphics.drawscope.CanvasDrawScope().draw(androidx.compose.ui.unit.Density(1f), androidx.compose.ui.unit.LayoutDirection.Ltr, cv, Size(w.toFloat(), h.toFloat()), draw)
    File(drawingsDir(context), "d_${System.currentTimeMillis()}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bmp.recycle(); true
}.getOrDefault(false)

// ─────────────────────────────────── Gallery ───────────────────────────────────

@Composable
private fun GalleryAct(ctx: ActCtx) {
    val context = LocalContext.current
    var files by remember { mutableStateOf(drawingsDir(context).listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()) }
    var big by remember { mutableStateOf<File?>(null) }
    ActFrame(ctx, "معرض رسوماتي 🖼️") {
        if (files.isEmpty()) Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("🖼️", fontSize = 90.sp, modifier = Modifier.pulse())
            Text("ارسم واضغط 💾 لتحفظ رسمتك هنا", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center)
        } else LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(files, key = { it.name }) { f ->
                val bmp = remember(f) { runCatching { BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 4 }) }.getOrNull() }
                Box(Modifier.aspectRatio(0.8f).clip(RoundedCornerShape(16.dp)).background(Color(0xFF8D6E63)).padding(8.dp).bouncyClick { big = f }) {
                    if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                }
            }
        }
        big?.let { f ->
            val bmp = remember(f) { runCatching { BitmapFactory.decodeFile(f.path) }.getOrNull() }
            Box(Modifier.fillMaxSize().background(Color(0xDD000000)).bouncyClick(sound = false) { big = null }, contentAlignment = Alignment.Center) {
                if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.fillMaxWidth().padding(20.dp).clip(RoundedCornerShape(16.dp)))
                Row(Modifier.align(Alignment.BottomCenter).padding(30.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    RoundBtn("🗑️") { f.delete(); files = files - f; big = null; Sounds.playFx(Fx.SWOOSH) }
                    RoundBtn("✖️") { big = null }
                }
            }
        }
    }
}
