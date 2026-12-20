package com.amq.bulbulwords.ui.music

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.Category
import com.amq.bulbulwords.data.Fx
import com.amq.bulbulwords.data.Inst
import com.amq.bulbulwords.data.Lang
import com.amq.bulbulwords.data.Sounds
import com.amq.bulbulwords.data.WordRepo
import com.amq.bulbulwords.games.Ink
import com.amq.bulbulwords.ui.ActCtx
import com.amq.bulbulwords.ui.ActDef
import com.amq.bulbulwords.ui.ActFrame
import com.amq.bulbulwords.ui.motion.bouncyClick
import com.amq.bulbulwords.ui.motion.rememberClock
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val C_MAJOR = intArrayOf(60, 62, 64, 65, 67, 69, 71, 72)
private fun lighten(c: Color, f: Float) = Color(c.red + (1 - c.red) * f, c.green + (1 - c.green) * f, c.blue + (1 - c.blue) * f, c.alpha)
private fun darken(c: Color, f: Float) = Color(c.red * (1 - f), c.green * (1 - f), c.blue * (1 - f), c.alpha)

fun instrumentActs(): List<ActDef> = listOf(
    ActDef("piano", "بيانو بلبل", "🎹", Color(0xFF2F80ED)) { PianoAct(it, Inst.PIANO, "بيانو بلبل", null) },
    ActDef("catpiano", "بيانو القطة", "🐱", Color(0xFFFF7EB6)) { PianoAct(it, Inst.MEOW, "بيانو القطة", "cat") },
    ActDef("animalpiano", "بيانو الحيوانات", "🐮", Color(0xFF8AC926)) { AnimalPianoAct(it) },
    ActDef("xylo", "إكسيليفون", "🌈", Color(0xFFFF924C)) { XyloAct(it) },
    ActDef("guitar", "جيتار", "🎸", Color(0xFFB5651D)) { StringsAct(it, horizontal = true) },
    ActDef("sax", "ساكسفون", "🎷", Color(0xFFE0A800)) { WindAct(it, Inst.SAX, "ساكسفون", "🎷", 6) },
    ActDef("flute", "فلوت", "🪈", Color(0xFF00A6A6)) { WindAct(it, Inst.FLUTE, "فلوت", "🪈", 8) },
    ActDef("panflute", "ناي", "🎋", Color(0xFF52A675)) { PanFluteAct(it) },
    ActDef("harmonica", "هارمونيكا", "🎶", Color(0xFF4267AC)) { HarmonicaAct(it) },
    ActDef("accordion", "أكورديون", "🪗", Color(0xFFE63946)) { AccordionAct(it) },
    ActDef("harp", "هارب", "🪕", Color(0xFF9B5DE5)) { StringsAct(it, horizontal = false) },
    ActDef("drums", "طبول", "🥁", Color(0xFFFF595E)) { DrumKitAct(it) },
    ActDef("pads", "لوحات الطبول", "🎛️", Color(0xFF6A4C93)) { DrumPadsAct(it) },
    ActDef("bongo", "بونغو", "🪘", Color(0xFFC46A2B)) { BongoAct(it) },
    ActDef("bottles", "زجاجات موسيقية", "🍾", Color(0xFF00BBF9)) { BottlesAct(it) },
    ActDef("bells", "أجراس", "🔔", Color(0xFFF4B400)) { BellsAct(it) },
    ActDef("frogs", "الضفادع المغنية", "🐸", Color(0xFF2EAD5B)) { FrogsAct(it, spinning = false) },
    ActDef("spinfrogs", "الضفادع الدوّارة", "🔄", Color(0xFF06D6A0)) { FrogsAct(it, spinning = true) },
)

/** Floating music notes that rise from where keys were played. */
@Composable
private fun NotesRain(trigger: Int, modifier: Modifier = Modifier) {
    val list = remember { mutableListOf<Pair<Long, Float>>() }
    LaunchedEffect(trigger) { if (trigger > 0) list.add(System.nanoTime() to (0.1f + Math.random().toFloat() * 0.8f)) }
    val t = rememberClock()
    Box(modifier.fillMaxSize()) {
        val now = System.nanoTime(); t.let { }
        list.removeAll { now - it.first > 1_600_000_000L }
        list.forEach { (st, x) ->
            val p = (now - st) / 1.6e9f
            Text(listOf("🎵", "🎶", "♪")[(st % 3).toInt()], fontSize = 30.sp, modifier = Modifier.align(Alignment.BottomStart).graphicsLayer {
                translationX = size.width * 0 + x * 900f * density / 3f; translationY = -p * 500f * density / 2.5f; alpha = 1 - p; rotationZ = sin(p * 8) * 20
            })
        }
    }
}

// ───────────────────────── Pianos ─────────────────────────

@Composable
fun PianoAct(ctx: ActCtx, inst: Inst, title: String, face: String?) {
    var played by remember { mutableIntStateOf(0) }
    var mouth by remember { mutableIntStateOf(0) }
    val lid = remember { Animatable(0f) }
    LaunchedEffect(Unit) { Sounds.preload(inst); lid.animateTo(1f, tween(900)); Sounds.playFx(Fx.MAGIC, 0.4f) }
    ActFrame(ctx, "🎹 $title", actions = { NoteNameToggle() }) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Box(Modifier.weight(0.35f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (face == "cat") CatFace(mouth) else Text("🎼", fontSize = 80.sp, modifier = Modifier.graphicsLayer { scaleX = 0.8f + 0.2f * lid.value; scaleY = scaleX })
                NotesRain(played)
            }
            // Piano body with opening lid
            Box(Modifier.weight(0.65f).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Brush.verticalGradient(listOf(Color(0xFF3B2F63), Color(0xFF1E1840)))).padding(10.dp)) {
                PianoKeys(inst, Modifier.fillMaxSize().padding(top = 26.dp)) { played++; mouth++ }
                // lid covers the keys and lifts away
                Box(Modifier.fillMaxWidth().fillMaxHeight((1f - lid.value).coerceIn(0.001f, 1f)).clip(RoundedCornerShape(20.dp)).background(Brush.verticalGradient(listOf(Color(0xFF5A4A9A), Color(0xFF2B2160))))) {
                    Text("بلبل 🐦", Modifier.align(Alignment.Center), color = Color(0xFFFFD166), fontSize = 28.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun CatFace(mouth: Int) {
    val open = remember { Animatable(0f) }
    LaunchedEffect(mouth) { if (mouth > 0) { open.snapTo(1f); open.animateTo(0f, tween(450)) } }
    val t = rememberClock()
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize(0.8f)) {
        val c = Offset(size.width / 2, size.height * 0.58f); val r = size.minDimension * 0.4f
        val fur = Color(0xFFFFA94D)
        // ears
        listOf(-1f, 1f).forEach { s ->
            val p = Path().apply { moveTo(c.x + s * r * 0.85f, c.y - r * 0.4f); lineTo(c.x + s * r * 0.75f, c.y - r * 1.25f); lineTo(c.x + s * r * 0.2f, c.y - r * 0.85f); close() }
            drawPath(p, fur)
        }
        drawCircle(fur, r, c)
        val blink = (t % 3f) > 2.85f
        listOf(-0.38f, 0.38f).forEach { dx ->
            if (blink) drawLine(Ink, Offset(c.x + r * dx - r * 0.12f, c.y - r * 0.2f), Offset(c.x + r * dx + r * 0.12f, c.y - r * 0.2f), r * 0.05f, StrokeCap.Round)
            else { drawOval(Color(0xFF6BCB77), Offset(c.x + r * dx - r * 0.13f, c.y - r * 0.36f), Size(r * 0.26f, r * 0.32f)); drawOval(Ink, Offset(c.x + r * dx - r * 0.05f, c.y - r * 0.33f), Size(r * 0.1f, r * 0.26f)) }
        }
        drawCircle(Color(0xFFFF8FA3), r * 0.08f, Offset(c.x, c.y + r * 0.05f))
        val m = open.value
        drawOval(Color(0xFF8B1E3F), Offset(c.x - r * 0.18f, c.y + r * 0.15f), Size(r * 0.36f, r * (0.08f + 0.4f * m)))
        listOf(-1f, 1f).forEach { s ->
            repeat(3) { k -> drawLine(Color.White, Offset(c.x + s * r * 0.3f, c.y + r * (0.05f + k * 0.08f)), Offset(c.x + s * r * 1.05f, c.y + r * (-0.05f + k * 0.12f)), r * 0.02f) }
        }
    }
}

/** White keys (rainbow tops) with black keys; multi-touch and glide. */
@Composable
fun PianoKeys(inst: Inst, modifier: Modifier, highlight: Int = -1, onKey: (Int) -> Unit = {}) {
    val whites = C_MAJOR
    val blacks = listOf(0 to 61, 1 to 63, 3 to 66, 4 to 68, 5 to 70) // after white index
    val notes = whites.toList() + blacks.map { it.second }
    KeysSurface(
        notes.size,
        rects = { s ->
            val w = s.width / whites.size
            whites.indices.map { Rect(it * w, 0f, (it + 1) * w, s.height) } +
                blacks.map { (after, _) -> Rect((after + 1) * w - w * 0.3f, 0f, (after + 1) * w + w * 0.3f, s.height * 0.58f) }
        },
        modifier = modifier,
        onHit = { i -> Sounds.playNote(inst, notes[i]); onKey(i) },
    ) { i, r, g, _, tc ->
        val hl = i == highlight
        if (i < whites.size) {
            val col = KeyColors[i % KeyColors.size]
            val press = g * 6f
            drawRoundRect(Color(0x33000000), Offset(r.left + 3, r.top + 6), Size(r.width - 6, r.height - 4), CornerRadius(14f))
            drawRoundRect(if (g > 0 || hl) lighten(col, 0.55f) else Color.White, Offset(r.left + 3, r.top + press), Size(r.width - 6, r.height - 8 - press), CornerRadius(14f))
            drawRoundRect(col, Offset(r.left + 3, r.bottom - r.height * 0.28f), Size(r.width - 6, r.height * 0.28f - 8), CornerRadius(14f))
            if (hl) drawRoundRect(Color(0xFFFFD166), Offset(r.left + 3, r.top), Size(r.width - 6, r.height - 8), CornerRadius(14f), style = Stroke(8f))
            val name = NoteNames.of(notes[i])
            if (name.isNotEmpty()) drawCentered(tc.get(name, 15, Color.White, true), Offset(r.center.x, r.bottom - r.height * 0.15f))
        } else {
            drawRoundRect(if (g > 0) Color(0xFF6A5ACD) else Color(0xFF1A1A2E), Offset(r.left, r.top), Size(r.width, r.height), CornerRadius(10f))
            drawRoundRect(Color.White.copy(alpha = 0.15f), Offset(r.left + 6, r.top + 4), Size(r.width - 12, r.height * 0.5f), CornerRadius(8f))
        }
    }
}

@Composable
private fun AnimalPianoAct(ctx: ActCtx) {
    val animals = remember { WordRepo.of(Category.ANIMALS).filter { !it.emoji.startsWith("draw:") }.shuffled().take(8) }
    var jump by remember { mutableIntStateOf(-1) }
    var jt by remember { mutableIntStateOf(0) }
    ActFrame(ctx, "🐮 بيانو الحيوانات", actions = { NoteNameToggle() }) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Row(Modifier.fillMaxWidth().weight(0.3f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                animals.forEachIndexed { i, a ->
                    val y = remember { Animatable(0f) }
                    LaunchedEffect(jt) { if (jump == i) { y.animateTo(-60f, tween(150)); y.animateTo(0f, tween(250)) } }
                    Text(a.emoji, fontSize = 34.sp, modifier = Modifier.graphicsLayer { translationY = y.value * density })
                }
            }
            Box(Modifier.weight(0.7f).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0xFF2B5D34)).padding(10.dp)) {
                KeysSurface(8, rects = { s -> (0 until 8).map { Rect(it * s.width / 8, 0f, (it + 1) * s.width / 8, s.height) } }, modifier = Modifier.fillMaxSize(),
                    onHit = { i -> Sounds.playNote(Inst.MARIMBA, C_MAJOR[i]); jump = i; jt++; ctx.speaker.sayText(animals[i].ar, Lang.FUSHA) }) { i, r, g, _, tc ->
                    val col = KeyColors[i]
                    drawRoundRect(if (g > 0) lighten(col, 0.5f) else Color.White, Offset(r.left + 3, r.top + g * 6), Size(r.width - 6, r.height - 6 - g * 6), CornerRadius(16f))
                    drawCentered(tc.get(animals[i].emoji, 30), Offset(r.center.x, r.top + r.height * 0.3f))
                    drawRoundRect(col, Offset(r.left + 3, r.bottom - r.height * 0.22f), Size(r.width - 6, r.height * 0.22f - 6), CornerRadius(16f))
                    val n = NoteNames.of(C_MAJOR[i]); if (n.isNotEmpty()) drawCentered(tc.get(n, 14, Color.White, true), Offset(r.center.x, r.bottom - r.height * 0.11f))
                }
            }
        }
    }
}

// ───────────────────────── Xylophone, bottles, bells, pan flute ─────────────────────────

@Composable
private fun XyloAct(ctx: ActCtx) {
    var played by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { Sounds.preload(Inst.XYLO) }
    ActFrame(ctx, "🌈 إكسيليفون", actions = { NoteNameToggle() }) {
        NotesRain(played)
        KeysSurface(8, rects = { s ->
            val w = s.width / 8
            (0 until 8).map { i -> val h = s.height * (0.92f - i * 0.055f); Rect(i * w + 6, (s.height - h) / 2, (i + 1) * w - 6, (s.height + h) / 2) }
        }, modifier = Modifier.fillMaxSize().padding(16.dp), onHit = { Sounds.playNote(Inst.XYLO, C_MAJOR[it] + 12); played++ }) { i, r, g, t, tc ->
            if (i == 0) { // frame rails
                drawLine(Color(0xFF8D6E63), Offset(0f, size.height * 0.22f), Offset(size.width, size.height * 0.3f), 14f, StrokeCap.Round)
                drawLine(Color(0xFF8D6E63), Offset(0f, size.height * 0.78f), Offset(size.width, size.height * 0.7f), 14f, StrokeCap.Round)
            }
            val shake = sin(t * 60) * g * 6
            val col = KeyColors[i]
            drawRoundRect(darken(col, 0.25f), Offset(r.left + shake, r.top + 6), r.size, CornerRadius(18f))
            drawRoundRect(Brush.horizontalGradient(listOf(lighten(col, 0.25f + g * 0.5f), col), r.left, r.right), Offset(r.left + shake, r.top), r.size, CornerRadius(18f))
            drawCircle(Color(0xFFE0E0E0), 8f, Offset(r.center.x + shake, r.top + 24)); drawCircle(Color(0xFFE0E0E0), 8f, Offset(r.center.x + shake, r.bottom - 24))
            val n = NoteNames.of(C_MAJOR[i]); if (n.isNotEmpty()) drawCentered(tc.get(n, 16, Color.White, true), Offset(r.center.x, r.center.y))
            if (g > 0.3f) drawCentered(tc.get("🥢", 34), Offset(r.center.x + 20, r.center.y - 50 * g))
        }
    }
}

@Composable
private fun BottlesAct(ctx: ActCtx) {
    ActFrame(ctx, "🍾 زجاجات موسيقية", actions = { NoteNameToggle() }) {
        val notes = intArrayOf(60, 62, 64, 67, 69, 72)
        KeysSurface(6, rects = { s -> val w = s.width / 6; (0 until 6).map { Rect(it * w + 10, s.height * 0.15f, (it + 1) * w - 10, s.height * 0.9f) } },
            modifier = Modifier.fillMaxSize().padding(12.dp), onHit = { Sounds.playNote(Inst.BOTTLE, notes[it] + 12) }) { i, r, g, t, tc ->
            val col = KeyColors[i * 2 % KeyColors.size]
            val neckW = r.width * 0.32f
            val bodyTop = r.top + r.height * 0.3f
            // glass
            drawRoundRect(Color.White.copy(alpha = 0.35f), Offset(r.left, bodyTop), Size(r.width, r.bottom - bodyTop), CornerRadius(30f))
            drawRect(Color.White.copy(alpha = 0.35f), Offset(r.center.x - neckW / 2, r.top), Size(neckW, bodyTop - r.top + 10))
            // water (higher for lower notes), waving when hit
            val level = 0.85f - i * 0.12f
            val top = bodyTop + (r.bottom - bodyTop) * (1 - level)
            val wave = Path().apply {
                moveTo(r.left + 6, top)
                var x = r.left + 6
                while (x <= r.right - 6) { lineTo(x, top + sin((x / 18f) + t * 8) * (3 + g * 14)); x += 6 }
                lineTo(r.right - 6, r.bottom - 6); lineTo(r.left + 6, r.bottom - 6); close()
            }
            drawPath(wave, col.copy(alpha = 0.85f))
            drawRoundRect(Color.White, Offset(r.left, bodyTop), Size(r.width, r.bottom - bodyTop), CornerRadius(30f), style = Stroke(5f))
            drawRect(darken(col, 0.3f), Offset(r.center.x - neckW / 2 - 4, r.top - 14), Size(neckW + 8f, 16f))
            val n = NoteNames.of(notes[i]); if (n.isNotEmpty()) drawCentered(tc.get(n, 16, Color.White, true), Offset(r.center.x, r.bottom - 40))
            if (g > 0.2f) drawCircle(Color.White.copy(alpha = g), 6f + (1 - g) * 14, Offset(r.center.x, top - 30 * (1 - g)))
        }
    }
}

@Composable
private fun BellsAct(ctx: ActCtx) {
    ActFrame(ctx, "🔔 أجراس", actions = { NoteNameToggle() }) {
        KeysSurface(8, rects = { s ->
            val w = s.width / 4; val h = s.height / 2
            (0 until 8).map { i -> val c = i % 4; val row = i / 4; Rect(c * w + 8, row * h + h * 0.25f, (c + 1) * w - 8, (row + 1) * h - 10) }
        }, modifier = Modifier.fillMaxSize().padding(12.dp), onHit = { Sounds.playNote(Inst.BELL, C_MAJOR[it] + 12) }) { i, r, g, t, tc ->
            val col = KeyColors[i]
            val pivot = Offset(r.center.x, r.top - r.height * 0.2f)
            drawLine(Color(0xFF8D6E63), Offset(r.center.x, 0f.coerceAtLeast(r.top - r.height * 0.35f)), pivot, 5f)
            val swing = sin(t * 14) * 22 * g
            rotate(swing, pivot) {
                val bell = Path().apply {
                    moveTo(r.center.x - r.width * 0.15f, r.top)
                    cubicTo(r.center.x - r.width * 0.25f, r.top + r.height * 0.4f, r.left, r.bottom - r.height * 0.2f, r.left, r.bottom - r.height * 0.1f)
                    lineTo(r.right, r.bottom - r.height * 0.1f)
                    cubicTo(r.right, r.bottom - r.height * 0.2f, r.center.x + r.width * 0.25f, r.top + r.height * 0.4f, r.center.x + r.width * 0.15f, r.top)
                    close()
                }
                drawPath(bell, Brush.horizontalGradient(listOf(lighten(col, 0.4f + g * 0.4f), col, darken(col, 0.2f)), r.left, r.right))
                drawCircle(darken(col, 0.4f), r.width * 0.1f, Offset(r.center.x, r.bottom - r.height * 0.05f))
                drawCircle(Color(0xFFFFE08A), r.width * 0.08f, Offset(r.center.x, r.top))
            }
            val n = NoteNames.of(C_MAJOR[i]); if (n.isNotEmpty()) drawCentered(tc.get(n, 15, Color.White, true), Offset(r.center.x, r.center.y + 10))
        }
    }
}

@Composable
private fun PanFluteAct(ctx: ActCtx) {
    val notes = intArrayOf(60, 62, 64, 67, 69, 72, 74)
    ActFrame(ctx, "🎋 ناي", actions = { NoteNameToggle() }) {
        KeysSurface(7, rects = { s -> val w = s.width / 7; (0 until 7).map { i -> Rect(i * w + 4, s.height * 0.1f, (i + 1) * w - 4, s.height * (0.95f - i * 0.08f)) } },
            modifier = Modifier.fillMaxSize().padding(16.dp), onHit = { Sounds.playNote(Inst.PANFLUTE, notes[it] + 12) }) { i, r, g, t, tc ->
            val bamboo = Color(0xFFC9A227)
            drawRoundRect(Brush.horizontalGradient(listOf(lighten(bamboo, 0.3f + g * 0.5f), bamboo, darken(bamboo, 0.25f)), r.left, r.right), r.topLeft, r.size, CornerRadius(20f))
            drawOval(darken(bamboo, 0.6f), Offset(r.left + 8, r.top + 6), Size(r.width - 16, 20f))
            repeat(3) { k -> drawLine(darken(bamboo, 0.3f), Offset(r.left, r.top + r.height * (0.3f + k * 0.25f)), Offset(r.right, r.top + r.height * (0.3f + k * 0.25f)), 4f) }
            if (i == 0) drawRect(Color(0xFFE63946), Offset(0f, size.height * 0.5f), Size(size.width, 26f))
            if (g > 0) repeat(3) { k -> drawCircle(Color.White.copy(alpha = g * 0.7f), 6f + k * 3, Offset(r.center.x + sin(t * 9 + k) * 8, r.top - 20 - (1 - g) * 80 - k * 18)) }
            val n = NoteNames.of(notes[i]); if (n.isNotEmpty()) drawCentered(tc.get(n, 14, Color.White, true), Offset(r.center.x, r.bottom - 34))
        }
    }
}

// ───────────────────────── Winds ─────────────────────────

/** Saxophone / flute: a body with tone holes; each hole a note. */
@Composable
private fun WindAct(ctx: ActCtx, inst: Inst, title: String, emoji: String, holes: Int) {
    var sway by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { Sounds.preload(inst) }
    val notes = if (holes == 6) intArrayOf(62, 64, 65, 67, 69, 72) else C_MAJOR
    ActFrame(ctx, "$emoji $title", actions = { NoteNameToggle() }) {
        Row(Modifier.fillMaxSize().padding(12.dp)) {
            Box(Modifier.weight(0.35f).fillMaxSize(), contentAlignment = Alignment.Center) {
                val t = rememberClock()
                Text(emoji, fontSize = 110.sp, modifier = Modifier.graphicsLayer { rotationZ = sin(t * 3) * (6 + (sway % 2) * 4f) })
                NotesRain(sway)
            }
            KeysSurface(holes, rects = { s ->
                val h = s.height / holes; val d = minOf(s.width * 0.6f, h * 0.8f)
                (0 until holes).map { i -> Rect(s.width / 2 - d / 2, i * h + (h - d) / 2, s.width / 2 + d / 2, i * h + (h + d) / 2) }
            }, modifier = Modifier.weight(0.65f).fillMaxSize(), onHit = { Sounds.playNote(inst, notes[holes - 1 - it] + (if (inst == Inst.FLUTE) 12 else 0)); sway++ }) { i, r, g, _, tc ->
                if (i == 0) {
                    val body = if (inst == Inst.SAX) Color(0xFFE0A800) else Color(0xFFB0BEC5)
                    drawRoundRect(Brush.horizontalGradient(listOf(lighten(body, 0.4f), body, darken(body, 0.3f)), size.width * 0.28f, size.width * 0.72f), Offset(size.width * 0.28f, 0f), Size(size.width * 0.44f, size.height), CornerRadius(60f))
                }
                val col = KeyColors[(holes - 1 - i) % KeyColors.size]
                drawCircle(Color(0x55000000), r.width / 2 + 4, r.center + Offset(0f, 4f))
                drawCircle(if (g > 0) col else lighten(col, 0.6f), r.width / 2, r.center)
                drawCircle(Color.White.copy(alpha = 0.6f), r.width / 2, r.center, style = Stroke(5f))
                val n = NoteNames.of(notes[holes - 1 - i]); if (n.isNotEmpty()) drawCentered(tc.get(n, 15, Ink, true), r.center)
                if (g > 0.4f) drawCircle(col.copy(alpha = g - 0.4f), r.width / 2 + (1 - g) * 80, r.center, style = Stroke(6f))
            }
        }
    }
}

@Composable
private fun HarmonicaAct(ctx: ActCtx) {
    ActFrame(ctx, "🎶 هارمونيكا", actions = { NoteNameToggle() }) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Text("اسحب إصبعك على الفتحات 👉", Modifier.fillMaxWidth().padding(8.dp), color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            KeysSurface(8, rects = { s -> val w = (s.width - 40) / 8; (0 until 8).map { Rect(20 + it * w + 4, s.height * 0.3f, 20 + (it + 1) * w - 4, s.height * 0.7f) } },
                modifier = Modifier.fillMaxWidth().height(260.dp).padding(8.dp), onHit = { Sounds.playNote(Inst.HARMONICA, C_MAJOR[it]) }) { i, r, g, t, tc ->
                if (i == 0) {
                    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFE0E0E0), Color(0xFF9E9E9E), Color(0xFFE0E0E0))), Offset(0f, size.height * 0.12f), Size(size.width, size.height * 0.76f), CornerRadius(30f))
                    drawRect(Color(0xFF4267AC), Offset(10f, size.height * 0.27f), Size(size.width - 20, size.height * 0.46f))
                }
                val wave = sin(t * 30) * g * 4
                drawRoundRect(if (g > 0) Color(0xFFFFD166) else Color(0xFF1A1A2E), Offset(r.left, r.top + wave), r.size, CornerRadius(10f))
                val n = NoteNames.of(C_MAJOR[i]); if (n.isNotEmpty()) drawCentered(tc.get(n, 13, Color.White, true), Offset(r.center.x, r.bottom + 30))
            }
        }
    }
}

@Composable
private fun AccordionAct(ctx: ActCtx) {
    var squeeze by remember { mutableIntStateOf(0) }
    val bellows = remember { Animatable(1f) }
    LaunchedEffect(squeeze) { if (squeeze > 0) { bellows.animateTo(0.75f, tween(120)); bellows.animateTo(1f, tween(380)) } }
    ActFrame(ctx, "🪗 أكورديون", actions = { NoteNameToggle() }) {
        Row(Modifier.fillMaxSize().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            // bellows
            androidx.compose.foundation.Canvas(Modifier.weight(0.45f).fillMaxSize().padding(vertical = 30.dp)) {
                val folds = 9
                val w = size.width * bellows.value
                val x0 = size.width - w
                for (k in 0 until folds) {
                    val y = size.height * k / folds
                    val p = Path().apply { moveTo(x0, y); lineTo(size.width, y); lineTo(size.width - 10, y + size.height / folds / 2); lineTo(x0 + 10, y + size.height / folds / 2); close() }
                    drawPath(p, if (k % 2 == 0) Color(0xFFE63946) else Color(0xFFB71C1C))
                    drawRect(Color(0xFF7F0000), Offset(x0, y + size.height / folds / 2), Size(w, size.height / folds / 2))
                }
                drawRoundRect(Color(0xFF3B2F63), Offset(x0 - 24, 0f), Size(24f, size.height), CornerRadius(8f))
            }
            KeysSurface(8, rects = { s -> val h = s.height / 8; (0 until 8).map { Rect(10f, it * h + 4, s.width - 10, (it + 1) * h - 4) } },
                modifier = Modifier.weight(0.55f).fillMaxSize(), onHit = { Sounds.playNote(Inst.ACCORDION, C_MAJOR[7 - it]); squeeze++ }) { i, r, g, _, tc ->
                if (i == 0) drawRoundRect(Color(0xFF3B2F63), Offset(0f, 0f), size, CornerRadius(26f))
                drawRoundRect(if (g > 0) Color(0xFFFFD166) else Color.White, Offset(r.left + 8, r.top + 4 + g * 4), Size(r.width - 16, r.height - 8), CornerRadius(16f))
                drawCircle(KeyColors[7 - i], r.height * 0.22f, Offset(r.left + 40, r.center.y))
                val n = NoteNames.of(C_MAJOR[7 - i]); if (n.isNotEmpty()) drawCentered(tc.get(n, 16, Ink, true), r.center)
            }
        }
    }
}

// ───────────────────────── Strings ─────────────────────────

/** Guitar (horizontal strings, strum) or harp (vertical glowing strings, glissando). */
@Composable
private fun StringsAct(ctx: ActCtx, horizontal: Boolean) {
    val notes = if (horizontal) intArrayOf(64, 59, 55, 50, 45, 40).map { it + 12 }.toIntArray() else C_MAJOR
    val inst = if (horizontal) Inst.GUITAR else Inst.HARP
    var chord by remember { mutableIntStateOf(0) }
    val chords = listOf("C" to intArrayOf(0, 0, 0, 0, 0, 0), "G" to intArrayOf(3, 0, 0, 0, 2, 3), "Am" to intArrayOf(0, 1, 2, 2, 0, 0), "F" to intArrayOf(1, 1, 2, 3, 3, 1))
    ActFrame(ctx, if (horizontal) "🎸 جيتار" else "🪕 هارب", actions = { if (!horizontal) NoteNameToggle() }) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            if (horizontal) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                chords.forEachIndexed { k, (n, _) ->
                    Text(n, Modifier.clip(RoundedCornerShape(50)).background(if (chord == k) KeyColors[k * 2] else Color.White).bouncyClick { chord = k }.padding(horizontal = 18.dp, vertical = 8.dp),
                        fontWeight = FontWeight.Black, fontSize = 20.sp, color = if (chord == k) Color.White else Ink)
                }
            }
            Text(if (horizontal) "اسحب على الأوتار لتعزف 🎵" else "المس الأوتار أو اسحب عليها ✨", Modifier.fillMaxWidth().padding(6.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = Ink, fontWeight = FontWeight.Bold)
            KeysSurface(notes.size, rects = { s ->
                if (horizontal) { val h = s.height / notes.size; notes.indices.map { Rect(0f, it * h, s.width, (it + 1) * h) } }
                else { val w = s.width / notes.size; notes.indices.map { Rect(it * w, 0f, (it + 1) * w, s.height) } }
            }, modifier = Modifier.weight(1f).fillMaxWidth(), onHit = { i ->
                val n = if (horizontal) notes[i] + chords[chord].second[i] else notes[i]
                Sounds.playNote(inst, n, 0.9f)
            }) { i, r, g, t, tc ->
                if (i == 0) {
                    if (horizontal) {
                        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFD08C4A), Color(0xFF8B4513))), Offset(0f, 0f), size, CornerRadius(40f))
                        drawCircle(Color(0xFF3E2410), size.minDimension * 0.28f, Offset(size.width * 0.5f, size.height / 2))
                    } else {
                        val frame = Path().apply { moveTo(0f, size.height); lineTo(0f, 0f); quadraticTo(size.width * 0.6f, size.height * 0.25f, size.width, 0f); lineTo(size.width, size.height) }
                        drawPath(frame, Color(0xFFB08968), style = Stroke(26f))
                    }
                }
                val vib = sin(t * 70) * g * 10
                if (horizontal) {
                    val y = r.center.y
                    val p = Path().apply { moveTo(0f, y); quadraticTo(size.width / 2, y + vib, size.width, y) }
                    drawPath(p, if (g > 0) Color(0xFFFFF59D) else Color(0xFFE0E0E0), style = Stroke(3f + i * 1.4f))
                } else {
                    val x = r.center.x
                    val col = KeyColors[i]
                    if (g > 0) drawLine(col.copy(alpha = g * 0.5f), Offset(x, 30f), Offset(x, size.height), 30f * g, StrokeCap.Round)
                    val p = Path().apply { moveTo(x, 30f); quadraticTo(x + vib, size.height / 2, x, size.height - 10) }
                    drawPath(p, if (g > 0) lighten(col, 0.4f) else col, style = Stroke(6f))
                    if (g > 0.5f) drawCentered(tc.get("✨", 26), Offset(x, size.height * (0.3f + (1 - g))))
                    val n = NoteNames.of(notes[i]); if (n.isNotEmpty()) drawCentered(tc.get(n, 14, Ink, true), Offset(x, size.height - 30))
                }
            }
        }
    }
}

// ───────────────────────── Percussion ─────────────────────────

private class Pad(val emoji: String, val fx: Fx?, val color: Color, val note: Pair<Inst, Int>? = null)

/** A grid of round pads with ripples. */
@Composable
private fun PadGrid(pads: List<Pad>, cols: Int, modifier: Modifier, round: Boolean = true) {
    val rows = (pads.size + cols - 1) / cols
    KeysSurface(pads.size, rects = { s ->
        val w = s.width / cols; val h = s.height / rows
        pads.indices.map { i -> val c = i % cols; val r = i / cols; Rect(c * w + 8, r * h + 8, (c + 1) * w - 8, (r + 1) * h - 8) }
    }, modifier = modifier, glide = false, onHit = { i -> pads[i].fx?.let { Sounds.playFx(it, 0.9f) }; pads[i].note?.let { Sounds.playNote(it.first, it.second, 0.9f) } }) { i, r, g, _, tc ->
        val p = pads[i]
        val sc = 1f - g * 0.08f
        val rr = Rect(r.center.x - r.width / 2 * sc, r.center.y - r.height / 2 * sc, r.center.x + r.width / 2 * sc, r.center.y + r.height / 2 * sc)
        if (round) {
            val rad = minOf(rr.width, rr.height) / 2
            drawCircle(darken(p.color, 0.3f), rad, rr.center + Offset(0f, 8f))
            drawCircle(Brush.radialGradient(listOf(lighten(p.color, 0.5f + g * 0.4f), p.color), rr.center, rad), rad, rr.center)
            if (g > 0) drawCircle(Color.White.copy(alpha = g * 0.8f), rad * (1.0f + (1 - g) * 0.5f), rr.center, style = Stroke(8f))
        } else {
            drawRoundRect(darken(p.color, 0.3f), Offset(rr.left, rr.top + 8), rr.size, CornerRadius(26f))
            drawRoundRect(if (g > 0) lighten(p.color, 0.5f * g) else p.color, rr.topLeft, rr.size, CornerRadius(26f))
        }
        drawCentered(tc.get(p.emoji, 34), rr.center)
    }
}

@Composable
private fun DrumKitAct(ctx: ActCtx) {
    val pads = listOf(
        Pad("💥", Fx.CYMBAL, Color(0xFFFFCA3A)), Pad("🔺", Fx.TRIANGLE, Color(0xFFB0BEC5)), Pad("🐄", Fx.COWBELL, Color(0xFFFF924C)),
        Pad("🥁", Fx.TOM_HI, Color(0xFF1982C4)), Pad("🥁", Fx.SNARE, Color(0xFFE63946)), Pad("🥁", Fx.TOM_LO, Color(0xFF6A4C93)),
        Pad("👏", Fx.CLAP, Color(0xFFFF7EB6)), Pad("🦶", Fx.KICK, Color(0xFF3B2F63)), Pad("🎵", Fx.HIHAT, Color(0xFF8AC926)),
    )
    ActFrame(ctx, "🥁 طبول") { PadGrid(pads, 3, Modifier.fillMaxSize().padding(10.dp)) }
}

@Composable
private fun DrumPadsAct(ctx: ActCtx) {
    var page by remember { mutableIntStateOf(0) }
    val pages = listOf(
        listOf(Fx.KICK, Fx.SNARE, Fx.HIHAT, Fx.CLAP, Fx.TOM_HI, Fx.TOM_LO, Fx.CYMBAL, Fx.SHAKER, Fx.TAMBOURINE),
        listOf(Fx.BONGO_HI, Fx.BONGO_LO, Fx.WOODBLOCK, Fx.COWBELL, Fx.TRIANGLE, Fx.CLAP, Fx.SHAKER, Fx.DRUMROLL, Fx.KICK),
        listOf(Fx.LASER, Fx.ZAP, Fx.BOING, Fx.POP, Fx.JUMP, Fx.SPRING, Fx.ROBOT, Fx.COIN, Fx.MAGIC),
    )
    val icons = listOf("🔴", "🟠", "🟡", "🟢", "🔵", "🟣", "⚪", "🟤", "⭐")
    ActFrame(ctx, "🎛️ لوحات الطبول") {
        Column(Modifier.fillMaxSize().background(Color(0xFF1E1840))) {
            Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                (0..2).forEach { p ->
                    Text("${p + 1}", Modifier.clip(RoundedCornerShape(50)).background(if (page == p) KeyColors[p * 3] else Color(0x33FFFFFF)).bouncyClick { page = p }.padding(horizontal = 26.dp, vertical = 8.dp),
                        color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp)
                }
            }
            Box(Modifier.weight(1f)) {
                androidx.compose.runtime.key(page) {
                    PadGrid(pages[page].mapIndexed { i, f -> Pad(icons[i], f, KeyColors[(i + page * 3) % KeyColors.size]) }, 3, Modifier.fillMaxSize().padding(10.dp), round = false)
                }
            }
        }
    }
}

@Composable
private fun BongoAct(ctx: ActCtx) {
    ActFrame(ctx, "🪘 بونغو") {
        Column(Modifier.fillMaxSize()) {
            Text("👋 اليد اليمنى واليد اليسرى 🤚", Modifier.fillMaxWidth().padding(10.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            KeysSurface(2, rects = { s -> listOf(Rect(10f, s.height * 0.1f, s.width / 2 - 6, s.height * 0.9f), Rect(s.width / 2 + 6, s.height * 0.2f, s.width - 10, s.height * 0.9f)) },
                modifier = Modifier.weight(1f).fillMaxWidth().padding(10.dp), glide = false, onHit = { Sounds.playFx(if (it == 0) Fx.BONGO_HI else Fx.BONGO_LO) }) { i, r, g, _, tc ->
                val wood = Color(0xFFC46A2B)
                val top = r.top + r.height * 0.18f
                drawRect(Brush.horizontalGradient(listOf(lighten(wood, 0.2f), wood, darken(wood, 0.3f)), r.left, r.right), Offset(r.left + r.width * 0.1f, top), Size(r.width * 0.8f, r.bottom - top))
                drawOval(Color(0xFFF5E6C8), Offset(r.left, top - r.height * 0.1f), Size(r.width, r.height * 0.2f))
                if (g > 0) drawOval(Color.White.copy(alpha = g * 0.7f), Offset(r.left - 20 * g, top - r.height * 0.1f - 10 * g), Size(r.width + 40 * g, r.height * 0.2f + 20 * g), style = Stroke(6f))
                drawCentered(tc.get(if (i == 0) "🤚" else "✋", 52), Offset(r.center.x, top - 60 + (1 - g) * -20 + g * 40))
            }
        }
    }
}

// ───────────────────────── Frogs ─────────────────────────

@Composable
private fun FrogsAct(ctx: ActCtx, spinning: Boolean) {
    val notes = intArrayOf(55, 60, 64, 67, 72, 76)
    var speed by remember { mutableIntStateOf(1) }
    val t = rememberClock()
    ActFrame(ctx, if (spinning) "🔄 الضفادع الدوّارة" else "🐸 الضفادع المغنية", bg = Brush.verticalGradient(listOf(Color(0xFF7FD6A8), Color(0xFF2E86AB)))) {
        Column(Modifier.fillMaxSize()) {
            if (spinning) Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("🐢" to 0, "🐇" to 1, "🚀" to 2).forEach { (e, s) ->
                    Text(e, Modifier.clip(RoundedCornerShape(50)).background(if (speed == s) Color.White else Color(0x55FFFFFF)).bouncyClick { speed = s }.padding(horizontal = 22.dp, vertical = 6.dp), fontSize = 28.sp)
                }
            }
            val angle = if (spinning) t * (20f + speed * 40f) else 0f
            KeysSurface(6, rects = { s ->
                if (!spinning) { val w = s.width / 3; val h = s.height / 2; (0 until 6).map { i -> Rect((i % 3) * w + 6, (i / 3) * h + h * 0.2f, (i % 3 + 1) * w - 6, (i / 3 + 1) * h - 6) } }
                else (0 until 6).map { Rect.Zero }
            }, modifier = Modifier.weight(1f).fillMaxWidth().padding(10.dp), glide = false,
                hitTest = if (spinning) { pos, s, _ ->
                    val c = Offset(s.width / 2, s.height / 2); val rad = s.minDimension * 0.34f
                    (0 until 6).firstOrNull { i -> val a = Math.toRadians((angle + i * 60).toDouble()); (Offset(c.x + (cos(a) * rad).toFloat(), c.y + (sin(a) * rad).toFloat()) - pos).getDistance() < rad * 0.45f }
                } else null,
                onHit = { Sounds.playNote(Inst.FROG, notes[it] + 12) }) { i, r0, g, tt, tc ->
                val r = if (spinning) {
                    val c = Offset(size.width / 2, size.height / 2); val rad = size.minDimension * 0.34f
                    if (i == 0) {
                        drawCircle(Color(0xFF2E7D32), size.minDimension * 0.48f, c)
                        drawCircle(Color(0xFF66BB6A), size.minDimension * 0.44f, c)
                        drawCentered(tc.get("🌸", 40), c)
                    }
                    val a = Math.toRadians((angle + i * 60).toDouble())
                    val cc = Offset(c.x + (cos(a) * rad).toFloat(), c.y + (sin(a) * rad).toFloat())
                    Rect(cc.x - rad * 0.4f, cc.y - rad * 0.4f, cc.x + rad * 0.4f, cc.y + rad * 0.4f)
                } else r0
                if (!spinning) drawOval(Color(0xFF388E3C), Offset(r.left, r.bottom - r.height * 0.3f), Size(r.width, r.height * 0.3f)) // lily pad
                val jump = g * r.height * 0.15f
                val body = Color(0xFF4CAF50)
                val c = Offset(r.center.x, r.center.y - jump)
                val rad = minOf(r.width, r.height) * 0.32f
                drawOval(body, Offset(c.x - rad, c.y - rad * 0.7f), Size(rad * 2, rad * 1.5f))
                // throat sac inflates when singing
                drawCircle(Color(0xFFFFF59D), rad * (0.25f + 0.35f * g), Offset(c.x, c.y + rad * 0.45f))
                listOf(-0.45f, 0.45f).forEach { dx ->
                    drawCircle(body, rad * 0.32f, Offset(c.x + rad * dx, c.y - rad * 0.7f))
                    drawCircle(Color.White, rad * 0.22f, Offset(c.x + rad * dx, c.y - rad * 0.72f))
                    drawCircle(Ink, rad * 0.11f, Offset(c.x + rad * dx, c.y - rad * 0.7f + sin(tt * 2 + i) * 2))
                }
                drawArc(Color(0xFF1B5E20), 10f, 160f, false, Offset(c.x - rad * 0.5f, c.y - rad * 0.4f), Size(rad, rad * (0.4f + g * 0.4f)), style = Stroke(5f, cap = StrokeCap.Round))
                drawCircle(KeyColors[i * 2 % KeyColors.size], rad * 0.18f, Offset(c.x, c.y - rad * 1.2f)) // little hat
                if (g > 0.3f) drawCentered(tc.get("🎵", 24), Offset(c.x + rad, c.y - rad * 1.3f - (1 - g) * 40))
            }
        }
    }
}
