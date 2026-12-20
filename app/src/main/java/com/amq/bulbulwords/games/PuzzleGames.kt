package com.amq.bulbulwords.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.Category
import com.amq.bulbulwords.data.Fx
import com.amq.bulbulwords.data.Sounds
import com.amq.bulbulwords.ui.GameDef
import com.amq.bulbulwords.ui.motion.Bulbul
import com.amq.bulbulwords.ui.motion.Mood
import com.amq.bulbulwords.ui.motion.bouncyClick
import com.amq.bulbulwords.ui.motion.floating
import com.amq.bulbulwords.ui.motion.hop
import com.amq.bulbulwords.ui.motion.popIn
import com.amq.bulbulwords.ui.motion.wiggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

fun puzzleGames(): List<GameDef> = listOf(
    GameDef("carpuzzle", "بازل السيارات", "🚗", Color(0xFF4361EE)) { CarPuzzleGame(it) },
    GameDef("colorpuzzle", "بازل الألوان", "🎨", Color(0xFFF15BB5)) { ColorSortGame(it, balls = false) },
    GameDef("shapesorter", "بازل الأشكال الملونة", "🔷", Color(0xFF2EC4B6)) { ShapeSorterGame(it) },
    GameDef("ring", "البازل الدائري", "🌀", Color(0xFF9B5DE5)) { RingPuzzleGame(it) },
    GameDef("balls", "بازل الكرات", "⚽", Color(0xFF8AC926)) { ColorSortGame(it, balls = true) },
    GameDef("icecream", "بازل البوظة", "🍦", Color(0xFFFF7EB6)) { IceCreamGame(it) },
    GameDef("slide", "المكعبات المنزلقة", "🧊", Color(0xFF00BBF9)) { SlidingGame(it) },
    GameDef("maze", "المتاهات", "🌀", Color(0xFF52A675)) { MazeGame(it) },
    GameDef("blocks", "مكعبات البناء", "🧱", Color(0xFFFF924C)) { BlocksGame(it) },
)

// 1 ── Vehicle puzzle: put the strips in order, then the vehicle drives off with its sound
@Composable
private fun CarPuzzleGame(host: GameHost) = Rounds(host, "بازل السيارات 🚗", pauseMs = 1600) { r ->
    val v = remember { wordsOf(Category.TRANSPORT).random() }
    val n = 3
    val order = remember { mutableStateListOf<Int>().apply { addAll((0 until n).shuffled().let { if (it == (0 until n).toList()) it.reversed() else it }) } }
    var sel by remember { mutableIntStateOf(-1) }
    var done by remember { mutableStateOf(false) }
    val drive = remember { Animatable(0f) }
    LaunchedEffect(done) { if (done) { host.speaker.saySound(v); drive.animateTo(1f, tween(1200)) } }
    Prompt(host, "رتّب القطع لتصنع ${v.ar}", v.emoji)
    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Row(Modifier.graphicsLayer { translationX = drive.value * 1200f }, horizontalArrangement = Arrangement.spacedBy(if (done) 0.dp else 8.dp)) {
                order.forEachIndexed { pos, piece ->
                    Box(Modifier.size(90.dp, 200.dp).clip(RoundedCornerShape(if (done) 0.dp else 14.dp)).background(if (sel == pos) Color(0xFFFFD166) else Color.White).clipToBounds()
                        .bouncyClick(enabled = !done) {
                            if (sel < 0) sel = pos else {
                                val t = order[sel]; order[sel] = order[pos]; order[pos] = t; sel = -1; Sounds.playFx(Fx.SWOOSH, 0.5f)
                                if (order.toList() == (0 until n).toList()) { done = true; r.win(v) }
                            }
                        }) {
                        Box(Modifier.size(270.dp, 200.dp).offset(x = (-90 * piece).dp), contentAlignment = Alignment.Center) { Pic(v.emoji, 230.dp) }
                    }
                }
            }
        }
    }
    Text("👆 المس قطعتين لتبدّل مكانهما", fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(10.dp))
}

// 2/5 ── Sort into the matching basket by colour (pieces or balls)
@Composable
private fun ColorSortGame(host: GameHost, balls: Boolean) = Rounds(host, if (balls) "بازل الكرات ⚽" else "بازل الألوان 🎨") { r ->
    val cols = remember { COLORS.take(5).shuffled().take(3) }
    val items = remember { (cols + cols.shuffled().take(1)).shuffled() }
    val zones = remember { DropZones() }
    var placed by remember { mutableIntStateOf(0) }
    Prompt(host, if (balls) "ضع كل كرة في سلة لونها" else "ضع كل قطعة في مكان لونها")
    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        cols.forEachIndexed { i, c ->
            Box(Modifier.dropZone(zones, i).size(100.dp, 110.dp), contentAlignment = Alignment.Center) {
                if (balls) Text("🧺", fontSize = 80.sp)
                else Box(Modifier.size(96.dp).clip(RoundedCornerShape(20.dp)).background(c.color.copy(alpha = 0.3f)))
                Box(Modifier.align(Alignment.BottomCenter).size(30.dp).clip(CircleShape).background(c.color))
            }
        }
    }
    Spacer(Modifier.weight(1f))
    Row(Modifier.fillMaxWidth().padding(bottom = 30.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        items.forEach { c ->
            DraggableItem(onDrop = { p ->
                val z = zones.at(p) ?: return@DraggableItem false
                if (cols[z] == c) { Sounds.playFx(Fx.POP); host.say(c.name); placed++; if (placed == items.size) r.win(null); true } else { r.miss(); false }
            }) {
                if (balls) Box(Modifier.size(70.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color.White, c.color, c.color))), contentAlignment = Alignment.Center) { Text("⚽", fontSize = 30.sp, modifier = Modifier.graphicsLayer { alpha = 0.35f }) }
                else Box(Modifier.size(70.dp).clip(RoundedCornerShape(16.dp)).background(c.color))
            }
        }
    }
}

private fun DrawScope.shape(kind: Int, c: Offset, r: Float, color: Color, outline: Boolean = false) {
    val style = if (outline) Stroke(6f) else androidx.compose.ui.graphics.drawscope.Fill
    when (kind) {
        0 -> drawCircle(color, r, c, style = style)
        1 -> drawRect(color, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = style)
        2 -> drawPath(Path().apply { moveTo(c.x, c.y - r); lineTo(c.x + r, c.y + r * 0.85f); lineTo(c.x - r, c.y + r * 0.85f); close() }, color, style = style)
        3 -> drawPath(Path().apply {
            for (i in 0 until 10) { val a = Math.PI / 2 * 3 + i * Math.PI / 5; val rr = if (i % 2 == 0) r else r * 0.45f; val p = Offset(c.x + (kotlin.math.cos(a) * rr).toFloat(), c.y + (kotlin.math.sin(a) * rr).toFloat()); if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
            close()
        }, color, style = style)
        else -> drawPath(Path().apply { moveTo(c.x, c.y + r); cubicTo(c.x - r * 1.6f, c.y - r * 0.2f, c.x - r * 0.6f, c.y - r * 1.4f, c.x, c.y - r * 0.4f); cubicTo(c.x + r * 0.6f, c.y - r * 1.4f, c.x + r * 1.6f, c.y - r * 0.2f, c.x, c.y + r); close() }, color, style = style)
    }
}
private val SHAPES_AR = listOf("الدائرة", "المربع", "المثلث", "النجمة", "القلب")

// 3 ── Shape sorter
@Composable
private fun ShapeSorterGame(host: GameHost) = Rounds(host, "بازل الأشكال الملونة 🔷") { r ->
    val kinds = remember { (0..4).shuffled().take(3) }
    val zones = remember { DropZones() }
    val filled = remember { mutableStateListOf<Int>() }
    Prompt(host, "ضع كل شكل في فتحته")
    Row(Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF8D6E63)).padding(12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        kinds.forEachIndexed { i, k ->
            Canvas(Modifier.dropZone(zones, i).size(90.dp)) {
                shape(k, center, size.minDimension * 0.38f, Color(0xFF3E2723))
                if (k in filled) shape(k, center, size.minDimension * 0.36f, COLORS[k].color)
            }
        }
    }
    Spacer(Modifier.weight(1f))
    Row(Modifier.fillMaxWidth().padding(bottom = 30.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        remember { kinds.shuffled() }.forEach { k ->
            DraggableItem(onDrop = { p ->
                val z = zones.at(p) ?: return@DraggableItem false
                if (kinds[z] == k) { filled.add(k); Sounds.playFx(Fx.POP); host.say(SHAPES_AR[k]); if (filled.size == kinds.size) r.win(null); true } else { r.miss(); false }
            }) { Canvas(Modifier.size(80.dp)) { shape(k, center, size.minDimension * 0.4f, COLORS[k].color) } }
        }
    }
}

// 4 ── Ring puzzle: turn the rings until the picture is whole
@Composable
private fun RingPuzzleGame(host: GameHost) = Rounds(host, "البازل الدائري 🌀", pauseMs = 1500) { r ->
    val w = remember { host.emojiPool().random() }
    val rings = 3
    val rot = remember { mutableStateListOf<Int>().apply { repeat(rings) { add(listOf(1, 2, 3).random()) } } }
    var solved by remember { mutableStateOf(false) }
    Prompt(host, "المس الحلقات لتدور حتى تكتمل الصورة")
    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        (rings - 1 downTo 0).forEach { i ->
            val size = (110 + i * 70).dp
            val ang by animateFloatAsState(rot[i] * 90f, spring(0.6f), label = "ring")
            Box(Modifier.size(size).clip(CircleShape).background(COLORS[i].color.copy(alpha = 0.25f)).graphicsLayer { rotationZ = ang }.bouncyClick(enabled = !solved) {
                rot[i] = (rot[i] + 1) % 4; Sounds.playFx(Fx.TICK)
                if (rot.all { it % 4 == 0 }) { solved = true; host.say(w); r.win(w) }
            }, contentAlignment = Alignment.Center) {
                Box(Modifier.size(size).clip(CircleShape)) {
                    Box(Modifier.size(320.dp).align(Alignment.Center), contentAlignment = Alignment.Center) { Pic(w.emoji, 300.dp) }
                }
                if (i > 0) Box(Modifier.size((110 + (i - 1) * 70).dp).clip(CircleShape).background(Color.Transparent))
            }
        }
    }
}

// 6 ── Ice cream: stack scoops in the asked order
@Composable
private fun IceCreamGame(host: GameHost) = Rounds(host, "بازل البوظة 🍦") { r ->
    val flavors = listOf(Triple("فراولة", Color(0xFFFF8FAB), "🍓"), Triple("شوكولاتة", Color(0xFF8D5524), "🍫"), Triple("فانيلا", Color(0xFFFFF3C4), "🍦"), Triple("نعناع", Color(0xFF9FE2BF), "🌿"), Triple("مانجو", Color(0xFFFFB703), "🥭"))
    val n = 2 + (host.level).coerceAtMost(1)
    val order = remember { flavors.shuffled().take(n) }
    val stack = remember { mutableStateListOf<Int>() }
    Prompt(host, order.joinToString(" ثم ") { it.first }, say = "ضع " + order.joinToString(" ثم ") { it.first })
    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            stack.reversed().forEach { f -> Box(Modifier.size(110.dp, 80.dp).popIn().clip(CircleShape).background(flavors[f].second)) }
            Canvas(Modifier.size(100.dp, 140.dp)) {
                drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height); close() }, Color(0xFFE0A458))
                for (k in 1..4) drawLine(Color(0xFFB07D48), Offset(size.width * k / 5f, 0f), Offset(size.width / 2 + (size.width * k / 5f - size.width / 2) * 0.3f, size.height * 0.7f), 4f)
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        flavors.forEachIndexed { i, (name, c, e) ->
            Column(Modifier.bouncyClick {
                host.say(name)
                if (order.getOrNull(stack.size) == flavors[i]) { stack.add(i); Sounds.playFx(Fx.POP); if (stack.size == order.size) r.win(null) } else r.miss()
            }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(58.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) { Text(e, fontSize = 26.sp) }
                Text(name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
            }
        }
    }
}

// 7 ── Sliding tiles (2x2 then 3x3)
@Composable
private fun SlidingGame(host: GameHost) = Rounds(host, "المكعبات المنزلقة 🧊", rounds = 4, pauseMs = 1500) { r ->
    val n = if (r.round < 2) 2 else 3
    val w = remember { host.emojiPool().random() }
    val tiles = remember {
        val l = (0 until n * n).toMutableList()
        var empty = l.size - 1
        repeat(40) {
            val e = l.indexOf(empty)
            val nb = listOf(e - 1, e + 1, e - n, e + n).filter { it in l.indices && (it / n == e / n || it % n == e % n) }
            val pick = nb.random(); l[e] = l[pick]; l[pick] = empty
        }
        if (l == (0 until n * n).toList()) { val a = l[0]; l[0] = l[1]; l[1] = a }
        mutableStateListOf<Int>().apply { addAll(l) }
    }
    val empty = n * n - 1
    var solved by remember { mutableStateOf(false) }
    Prompt(host, "حرّك المكعبات لتكمل صورة ${w.ar}", w.emoji)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight); val cell = side / n
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Box(Modifier.size(side).clip(RoundedCornerShape(16.dp)).background(Color(0xFF3B2F63))) {
                tiles.forEachIndexed { pos, t ->
                    if (t == empty && !solved) return@forEachIndexed
                    val x by androidx.compose.animation.core.animateDpAsState(cell * (pos % n), label = "x")
                    val y by androidx.compose.animation.core.animateDpAsState(cell * (pos / n), label = "y")
                    Box(Modifier.offset(x, y).size(cell).padding(if (solved) 0.dp else 2.dp).clip(RoundedCornerShape(if (solved) 0.dp else 10.dp)).background(Color(0xFFFFF4D6)).clipToBounds()
                        .bouncyClick(enabled = !solved, sound = false) {
                            val e = tiles.indexOf(empty)
                            val adj = (pos / n == e / n && kotlin.math.abs(pos - e) == 1) || (pos % n == e % n && kotlin.math.abs(pos - e) == n)
                            if (adj) { tiles[e] = t; tiles[pos] = empty; Sounds.playFx(Fx.SWOOSH, 0.4f); if (tiles.toList() == (0 until n * n).toList()) { solved = true; host.say(w); r.win(w) } }
                        }) {
                        Box(Modifier.size(side).offset(-cell * (t % n), -cell * (t / n)), contentAlignment = Alignment.Center) { Pic(w.emoji, side * 0.9f) }
                    }
                }
            }
        }
    }
}

// 8 ── Mazes: drag Bulbul to the nest (3 sizes)
@Composable
private fun MazeGame(host: GameHost) = Rounds(host, "المتاهات 🌀", rounds = 6, pauseMs = 1400) { r ->
    val n = listOf(4, 4, 5, 6, 7, 8)[r.round.coerceAtMost(5)]
    // walls[cell] bit 0 = right open, bit 1 = down open
    val open = remember {
        val o = IntArray(n * n); val seen = BooleanArray(n * n); val st = ArrayDeque<Int>(); st.add(0); seen[0] = true
        while (st.isNotEmpty()) {
            val c = st.last(); val x = c % n; val y = c / n
            val nb = listOf(Pair(c + 1, x < n - 1), Pair(c - 1, x > 0), Pair(c + n, y < n - 1), Pair(c - n, y > 0)).filter { it.second && !seen[it.first] }.map { it.first }
            if (nb.isEmpty()) { st.removeLast(); continue }
            val nx = nb.random(Random(c * 31 + r.round + 7))
            when (nx) { c + 1 -> o[c] = o[c] or 1; c - 1 -> o[nx] = o[nx] or 1; c + n -> o[c] = o[c] or 2; else -> o[nx] = o[nx] or 2 }
            seen[nx] = true; st.add(nx)
        }
        o
    }
    fun canMove(a: Int, b: Int): Boolean = when (b - a) { 1 -> open[a] and 1 != 0 && a % n < n - 1; -1 -> open[b] and 1 != 0 && b % n < n - 1; n -> open[a] and 2 != 0; -n -> open[b] and 2 != 0; else -> false }
    var pos by remember { mutableIntStateOf(0) }
    val trail = remember { mutableStateListOf(0) }
    Prompt(host, "أوصل بلبل إلى العش 🪺")
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight); val cell = side / n
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Box(Modifier.size(side).clip(RoundedCornerShape(12.dp)).background(Color(0xFFE8F5E9)).pointerInput(n) {
                detectDragGestures { c, _ ->
                    c.consume()
                    val cx = (c.position.x / (size.width / n)).toInt().coerceIn(0, n - 1); val cy = (c.position.y / (size.height / n)).toInt().coerceIn(0, n - 1)
                    val target = cy * n + cx
                    if (target != pos && canMove(pos, target)) {
                        pos = target; if (trail.lastOrNull() != target) trail.add(target); Sounds.playFx(Fx.TICK, 0.25f)
                        if (pos == n * n - 1) { Sounds.playFx(Fx.TADA); r.win(null) }
                    }
                }
            }) {
                Canvas(Modifier.fillMaxSize()) {
                    val cs = size.width / n
                    trail.forEach { t -> drawCircle(Color(0xFFFFD166).copy(alpha = 0.6f), cs * 0.18f, Offset((t % n + 0.5f) * cs, (t / n + 0.5f) * cs)) }
                    val wall = Color(0xFF2E7D32); val sw = cs * 0.12f
                    for (c in 0 until n * n) {
                        val x = c % n * cs; val y = c / n * cs
                        if (open[c] and 1 == 0) drawLine(wall, Offset(x + cs, y), Offset(x + cs, y + cs), sw, StrokeCap.Round)
                        if (open[c] and 2 == 0) drawLine(wall, Offset(x, y + cs), Offset(x + cs, y + cs), sw, StrokeCap.Round)
                    }
                    drawRect(wall, style = Stroke(sw * 1.5f))
                }
                Text("🪺", fontSize = (cell.value * 0.55f).sp, modifier = Modifier.offset(cell * (n - 1) + cell * 0.15f, cell * (n - 1) + cell * 0.1f))
                val bx by androidx.compose.animation.core.animateDpAsState(cell * (pos % n), label = "bx")
                val by by androidx.compose.animation.core.animateDpAsState(cell * (pos / n), label = "by")
                Box(Modifier.offset(bx, by).size(cell)) { Bulbul(cell, Mood.HAPPY, 2) }
            }
        }
    }
    Text("👆 اسحب بلبل بإصبعك", fontWeight = FontWeight.Bold, color = Ink)
}

// 9 ── Building blocks: stack, count, and it tumbles with a giggle
@Composable
private fun BlocksGame(host: GameHost) = Rounds(host, "مكعبات البناء 🧱", pauseMs = 1800) { r ->
    val goal = remember { (3..(5 + host.level)).random() }
    val blocks = remember { mutableStateListOf<Int>() }
    var fall by remember { mutableStateOf(false) }
    val tilt = remember { Animatable(0f) }
    LaunchedEffect(fall) { if (fall) { delay(700); Sounds.playFx(Fx.DRUMROLL, 0.5f); tilt.animateTo(70f, tween(700)); Sounds.playFx(Fx.CHEER); host.say("هههه! سقط البرج") } }
    Prompt(host, "ابنِ برجًا من ${NUM_AR[goal]} مكعبات")
    Box(Modifier.weight(1f).fillMaxWidth().padding(bottom = 10.dp), contentAlignment = Alignment.BottomCenter) {
        Column(Modifier.graphicsLayer { rotationZ = tilt.value; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) }, horizontalAlignment = Alignment.CenterHorizontally) {
            blocks.reversed().forEachIndexed { i, b ->
                Box(Modifier.offset(x = ((b % 3) - 1).dp * 6).size(110.dp, 54.dp).popIn().clip(RoundedCornerShape(10.dp)).background(COLORS[b].color), contentAlignment = Alignment.Center) {
                    Text("${blocks.size - i}", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
            }
        }
    }
    Text(
        "➕ مكعب", Modifier.padding(16.dp).clip(RoundedCornerShape(50)).background(host.accent).bouncyClick(enabled = !fall) {
            blocks.add(blocks.size % COLORS.size); Sounds.playFx(Fx.WOODBLOCK); host.say(NUM_AR[blocks.size])
            if (blocks.size == goal) { fall = true; r.win(null) }
        }.padding(horizontal = 40.dp, vertical = 14.dp),
        color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black,
    )
}
