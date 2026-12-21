package com.amq.bulbulwords.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.amq.bulbulwords.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.Category
import com.amq.bulbulwords.data.Fx
import com.amq.bulbulwords.data.Sounds
import com.amq.bulbulwords.ui.motion.Bulbul
import com.amq.bulbulwords.ui.motion.Mood
import com.amq.bulbulwords.ui.motion.StarBurst
import com.amq.bulbulwords.ui.motion.bouncyClick
import com.amq.bulbulwords.ui.motion.floating
import com.amq.bulbulwords.ui.motion.hop
import com.amq.bulbulwords.ui.motion.popIn
import com.amq.bulbulwords.ui.motion.rememberClock
import com.amq.bulbulwords.ui.motion.wiggle
import com.amq.bulbulwords.ui.music.TextCache
import com.amq.bulbulwords.ui.music.drawCentered
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// 10 ── Scratch cards
@Composable
fun ScratchGame(host: GameHost) = Rounds(host, "بطاقات الخدش 🪙", pauseMs = 1600) { r ->
    val word = remember { host.emojiPool().random() }
    val path = remember { mutableStateListOf<Offset>() }
    val cells = remember { HashSet<Int>() }
    var revealed by remember { mutableStateOf(false) }
    Text(if (revealed) word.label() else "امسح بإصبعك لترى الصورة!", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ink)
    Spacer(Modifier.height(12.dp))
    Box(Modifier.weight(1f).fillMaxWidth().padding(20.dp).clip(RoundedCornerShape(30.dp)).background(Brush.linearGradient(listOf(Color(0xFFFFF4D6), Color(0xFFFFD6E8)))), contentAlignment = Alignment.Center) {
        Pic(word.emoji, 200.dp, if (revealed) Modifier.wiggle() else Modifier)
        if (!revealed) Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.pointerInput(Unit) {
            detectDragGestures { c, _ ->
                c.consume(); path.add(c.position)
                if (path.size % 6 == 0) Sounds.playFx(Fx.SHAKER, 0.2f)
                val gx = (c.position.x / size.width * 8).toInt(); val gy = (c.position.y / size.height * 8).toInt()
                cells.add(gy * 8 + gx)
                if (cells.size > 30 && !revealed) { revealed = true; Sounds.playFx(Fx.MAGIC); host.say(word); r.win(word) }
            }
        }) {
            drawRect(Brush.linearGradient(listOf(Color(0xFFB0B7C3), Color(0xFF8E9AAF), Color(0xFFCFD8DC))))
            repeat(20) { i -> drawCircle(Color.White.copy(alpha = 0.15f), 10f, Offset(size.width * ((i * 37 % 100) / 100f), size.height * ((i * 61 % 100) / 100f))) }
            path.forEach { drawCircle(Color.Black, 34.dp.toPx(), it, blendMode = BlendMode.Clear) }
        }
    }
}

// 11 ── Laughing bugs: touch the asked bug and it flies away giggling
@Composable
fun BugsGame(host: GameHost) = Rounds(host, "الحشرات الضاحكة 🐞") { r ->
    val bugs = listOf("🐞" to "الخنفساء", "🐝" to "النحلة", "🐜" to "النملة", "🦋" to "الفراشة", "🐛" to "الدودة", "🦗" to "الجندب", "🐌" to "الحلزون")
    val set = remember { bugs.shuffled().take(host.choices + 1) }
    val target = remember { set.random() }
    val t = rememberClock()
    val flown = remember { mutableStateListOf<Int>() }
    Prompt(host, "المس ${target.second}", target.first)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFFC5E1A5), Color(0xFF7CB342))))) {
        val w = maxWidth; val h = maxHeight
        set.forEachIndexed { i, (e, _) ->
            val fly = i in flown
            val a = t * (0.4f + i * 0.1f) + i * 1.7f
            val x = w * (0.42f + 0.34f * sin(a)) ; val y = h * (0.45f + 0.32f * sin(a * 1.3f + i))
            Text(e, fontSize = 58.sp, modifier = Modifier.offset(x = if (fly) x + 400.dp else x, y = if (fly) y - 600.dp else y).graphicsLayer { rotationZ = sin(t * 6 + i) * 15 }
                .bouncyClick(enabled = !fly, sound = false) {
                    flown.add(i); Sounds.playFx(Fx.HICCUP); host.say("هههه")
                    if (set[i] == target) r.win(null) else r.miss()
                })
        }
    }
}

// 12/13 ── Brick breaker (colours or shapes)
private class Brick(val r: Rect, val color: NamedColor, val shape: Int, var alive: Boolean = true)
private val SHAPE_NAMES = listOf("دائرة", "مربع", "مثلث", "نجمة")

@Composable
fun BricksGame(host: GameHost, shapes: Boolean) {
    var broken by remember { mutableIntStateOf(0) }
    var paddle by remember { mutableFloatStateOf(0.5f) }
    var ball by remember { mutableStateOf(Offset(0.5f, 0.7f)) }
    var vel by remember { mutableStateOf(Offset(0.25f, -0.42f)) }
    var started by remember { mutableStateOf(false) }
    val bricks = remember { mutableStateListOf<Brick>() }
    val total = 12
    var frame by remember { mutableIntStateOf(0) }
    val tc = remember { mutableStateOf<TextCache?>(null) }
    val m = rememberTextMeasurer()
    if (tc.value == null) tc.value = TextCache(m)
    LaunchedEffect(Unit) {
        val cols = COLORS.take(6)
        for (row in 0 until 3) for (c in 0 until 4) bricks.add(Brick(Rect(0.03f + c * 0.24f, 0.06f + row * 0.09f, 0.03f + c * 0.24f + 0.22f, 0.06f + row * 0.09f + 0.07f), cols[(row * 4 + c) % cols.size], (row * 4 + c) % 4))
        var last = 0L
        while (broken < total) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f); last = now
                if (!started) { ball = Offset(paddle, 0.86f); return@withFrameNanos }
                var b = ball + vel * dt; var v = vel
                if (b.x < 0.02f || b.x > 0.98f) { v = v.copy(x = -v.x); b = b.copy(x = b.x.coerceIn(0.02f, 0.98f)) }
                if (b.y < 0.02f) { v = v.copy(y = abs(v.y)) }
                if (b.y > 0.88f && b.y < 0.93f && abs(b.x - paddle) < 0.14f && v.y > 0) { v = Offset((b.x - paddle) * 3f, -abs(v.y)); Sounds.playFx(Fx.WOODBLOCK, 0.4f) }
                if (b.y > 1.02f) { b = Offset(paddle, 0.86f); started = false; v = Offset(0.25f, -0.42f) }
                for (br in bricks) if (br.alive && br.r.contains(b)) {
                    br.alive = false; broken++; v = v.copy(y = -v.y); Sounds.playFx(Fx.POP)
                    host.say(if (shapes) SHAPE_NAMES[br.shape] else br.color.name)
                    host.correct(); break
                }
                ball = b; vel = v; frame++
            }
        }
        delay(600); host.finish(GameHost.ROUNDS, GameHost.ROUNDS)
    }
    GameFrame(host, if (shapes) "كسر الطوب بالأشكال 🔺" else "كسر الطوب 🧱", broken * GameHost.ROUNDS / total, broken) {
        Text(if (!started) "👆 المس لتبدأ، وحرّك المضرب بإصبعك" else "اكسر كل الطوب!", fontWeight = FontWeight.Bold, color = Ink)
        Canvas(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF1E1840))
            .pointerInput(Unit) { detectTapGestures { started = true } }
            .pointerInput(Unit) { detectDragGestures(onDragStart = { started = true }) { c, _ -> c.consume(); paddle = (c.position.x / size.width).coerceIn(0.1f, 0.9f) } }) {
            frame.let { }
            val W = size.width; val H = size.height
            bricks.filter { it.alive }.forEach { br ->
                val rr = Rect(br.r.left * W, br.r.top * H, br.r.right * W, br.r.bottom * H)
                if (shapes) {
                    val c = rr.center; val rad = rr.height * 0.48f
                    when (br.shape) {
                        0 -> drawCircle(br.color.color, rad, c)
                        1 -> drawRect(br.color.color, Offset(c.x - rad, c.y - rad), Size(rad * 2, rad * 2))
                        2 -> drawPath(Path().apply { moveTo(c.x, c.y - rad); lineTo(c.x + rad, c.y + rad); lineTo(c.x - rad, c.y + rad); close() }, br.color.color)
                        else -> drawCentered(tc.value!!.get("⭐", 26), c)
                    }
                } else drawRoundRect(br.color.color, rr.topLeft, rr.size, CornerRadius(12f))
            }
            drawRoundRect(Color(0xFFFFD166), Offset(paddle * W - W * 0.13f, H * 0.9f), Size(W * 0.26f, H * 0.025f), CornerRadius(20f))
            drawCircle(Color.White, W * 0.025f, Offset(ball.x * W, ball.y * H))
        }
    }
}

// 14 ── Ball toss
@Composable
fun TossGame(host: GameHost) = Rounds(host, "تصويب الكرات 🎯") { r ->
    val words = remember { host.emojiPool().shuffled().take(3) }
    val target = remember { words.random() }
    val ball = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scope = rememberCoroutineScope()
    Prompt(host, "ارمِ الكرة على ${arDef(target.ar)}", target.emoji)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
        val spots = words.indices.map { Offset(w * (0.2f + 0.3f * it), h * 0.22f) }
        words.forEachIndexed { i, wd ->
            Box(Modifier.offset { IntOffset((spots[i].x - 55.dp.toPx()).roundToInt(), (spots[i].y - 55.dp.toPx()).roundToInt()) }.size(110.dp).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color.White, Color(0xFFFFADAD), Color(0xFFE63946), Color.White, Color(0xFFE63946))))
                .bouncyClick(sound = false) {
                    scope.launch {
                        Sounds.playFx(Fx.SWOOSH)
                        ball.animateTo(spots[i] - Offset(w / 2, h * 0.85f), tween(420, easing = FastOutSlowInEasing))
                        if (wd == target) { Sounds.playFx(Fx.STAR); host.say(target); r.win(target) } else { Sounds.playFx(Fx.BOING); r.miss(); ball.animateTo(Offset.Zero, tween(400)) }
                    }
                }, contentAlignment = Alignment.Center) { Pic(wd.emoji, 60.dp) }
        }
        Text("⚽", fontSize = 56.sp, modifier = Modifier.offset { IntOffset((w / 2 - 28.dp.toPx() + ball.value.x).roundToInt(), (h * 0.85f - 28.dp.toPx() + ball.value.y).roundToInt()) }
            .graphicsLayer { rotationZ = ball.value.y })
    }
}

// 15 ── Hopping bunny counts carrots
@Composable
fun BunnyGame(host: GameHost) = Rounds(host, "الأرنب القافز 🐰") { r ->
    val n = remember { (2..(4 + host.level)).random() }
    var hops by remember { mutableIntStateOf(0) }
    val x = remember { Animatable(0f) }
    val y = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Prompt(host, if (hops < n) "المس الأرنب ليقفز فوق الجزر!" else "كم جزرة قفز فوقها؟")
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFFB3E5FC), Color(0xFFC5E1A5))))) {
        val w = maxWidth; val step = (w - 80.dp) / (n + 1)
        (1..n).forEach { i -> Text(if (i <= hops) "✨" else "🥕", fontSize = 40.sp, modifier = Modifier.align(Alignment.BottomStart).offset(x = 20.dp + step * i, y = (-40).dp)) }
        Text("🐰", fontSize = 64.sp, modifier = Modifier.align(Alignment.BottomStart).offset(x = 10.dp + step * x.value, y = (-40).dp + y.value.dp).bouncyClick(enabled = hops < n, sound = false) {
            scope.launch {
                hops++; Sounds.playFx(Fx.JUMP); host.say(NUM_AR[hops])
                launch { x.animateTo(hops.toFloat() + 0.5f, tween(400)) }
                y.animateTo(-90f, tween(200)); y.animateTo(0f, tween(200))
            }
        })
    }
    if (hops == n) {
        val opts = remember { (listOf(n) + (1..8).filter { it != n }.shuffled().take(2)).shuffled() }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(vertical = 14.dp)) {
            opts.forEach { k -> Text("$k", Modifier.size(84.dp).clip(CircleShape).background(Color.White).bouncyClick { if (k == n) r.win(null) else r.miss() }.padding(top = 8.dp), fontSize = 44.sp, fontWeight = FontWeight.Black, color = Ink, textAlign = TextAlign.Center) }
        }
    }
}

// 16 ── Jump rope: tap when the rope is low
@Composable
fun RopeGame(host: GameHost) {
    var jumps by remember { mutableIntStateOf(0) }
    val target = 10
    val jumpY = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L; var acc = 0f; var judged = -1
        while (jumps < target) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f); last = now
                acc += dt * (0.55f + jumps * 0.03f)
                phase = acc % 1f
                val cycle = acc.toInt()
                if (phase in 0.45f..0.55f && cycle != judged && cycle >= 1) {
                    judged = cycle
                    if (jumpY.value < -40f) { jumps++; host.say(NUM_AR.getOrElse(jumps) { "$jumps" }); if (jumps % 3 == 0) host.correct() }
                    else Sounds.playFx(Fx.WOODBLOCK, 0.4f)
                }
            }
        }
        delay(500); host.finish(GameHost.ROUNDS, GameHost.ROUNDS)
    }
    GameFrame(host, "نط الحبل 🪢", jumps * GameHost.ROUNDS / target, jumps) {
        Text("المس عندما يقترب الحبل من الأرض!", fontWeight = FontWeight.Bold, color = Ink, fontSize = 18.sp)
        Text("$jumps / $target", fontSize = 40.sp, fontWeight = FontWeight.Black, color = Ink)
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFFFFF3C4), Color(0xFFFFD6A5)))).pointerInput(Unit) {
            detectTapGestures {
                if (jumpY.value != 0f) return@detectTapGestures
                host.touched = true
                scope.launch { Sounds.playFx(Fx.JUMP); jumpY.animateTo(-120f, tween(260)); jumpY.animateTo(0f, tween(260)) }
            }
        }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2
                val ang = phase * 2 * Math.PI
                val ropeY = size.height * 0.5f - (kotlin.math.cos(ang) * size.height * 0.36f).toFloat()
                val front = kotlin.math.cos(ang) < 0
                val p = Path().apply { moveTo(size.width * 0.12f, size.height * 0.5f); quadraticTo(cx, ropeY * 2 - size.height * 0.5f, size.width * 0.88f, size.height * 0.5f) }
                drawPath(p, Color(0xFFE63946).copy(alpha = if (front) 1f else 0.45f), style = Stroke(10f, cap = StrokeCap.Round))
                drawLine(Color(0xFF8D6E63), Offset(0f, size.height * 0.9f), Offset(size.width, size.height * 0.9f), 8f)
            }
            Text("🧒", fontSize = 50.sp, modifier = Modifier.align(Alignment.CenterStart).offset(x = 6.dp))
            Text("👧", fontSize = 50.sp, modifier = Modifier.align(Alignment.CenterEnd).offset(x = (-6).dp))
            Box(Modifier.offset(y = 70.dp + jumpY.value.dp)) { Bulbul(110.dp, if (jumpY.value != 0f) Mood.HAPPY else Mood.IDLE, 2) }
        }
    }
}

// 17 ── The long cat stretches to the asked thing
@Composable
fun LongCatGame(host: GameHost) = Rounds(host, "القطة الطويلة 🐈") { r ->
    val words = remember { host.emojiPool().shuffled().take(3) }
    val target = remember { words.random() }
    val stretch = remember { Animatable(0f) }
    var reach by remember { mutableIntStateOf(-1) }
    val scope = rememberCoroutineScope()
    Prompt(host, "اجعل القطة تصل إلى ${arDef(target.ar)}", target.emoji)
    LtrField { BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp)) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
        val spots = words.indices.map { Offset(w * 0.78f, h * (0.18f + 0.3f * it)) }
        val base = Offset(w * 0.14f, h * 0.85f)
        Canvas(Modifier.fillMaxSize()) {
            if (reach >= 0) {
                val end = base + (spots[reach] - base) * stretch.value
                drawLine(Color(0xFFFFA94D), base, end, 70f, StrokeCap.Round)
                repeat(6) { k -> val p = base + (end - base) * (k / 6f); drawLine(Color(0xFFE8590C), p + Offset(-20f, -20f), p + Offset(20f, 20f), 8f) }
            }
        }
        val head = if (reach >= 0) base + (spots[reach] - base) * stretch.value else base
        Text("🐱", fontSize = 64.sp, modifier = Modifier.offset { IntOffset((head.x - 32.dp.toPx()).roundToInt(), (head.y - 40.dp.toPx()).roundToInt()) })
        words.forEachIndexed { i, wd ->
            Box(Modifier.offset { IntOffset((spots[i].x - 50.dp.toPx()).roundToInt(), (spots[i].y - 50.dp.toPx()).roundToInt()) }.size(100.dp).clip(RoundedCornerShape(24.dp)).background(Color.White)
                .bouncyClick(sound = false) {
                    scope.launch {
                        reach = i; stretch.snapTo(0f); Sounds.playFx(Fx.SLIDE_UP, 0.6f)
                        stretch.animateTo(1f, tween(600))
                        if (wd == target) { Sounds.playFx(Fx.KISS); host.say(target); r.win(target) } else { r.miss(); delay(200); stretch.animateTo(0f, tween(400)); reach = -1 }
                    }
                }, contentAlignment = Alignment.Center) { Pic(wd.emoji, 64.dp) }
        }
    } }
}

// 18 ── Driving: steer into the lane with the asked picture
@Composable
fun DriveGame(host: GameHost) {
    val pool = remember { wordsOf(Category.TRANSPORT, Category.FRUITS).shuffled() }
    var target by remember { mutableStateOf(pool[0]) }
    var lane by remember { mutableIntStateOf(1) }
    var got by remember { mutableIntStateOf(0) }
    val items = remember { mutableStateListOf<Triple<Int, Float, com.amq.bulbulwords.data.Word>>() }
    val t = rememberClock()
    LaunchedEffect(Unit) {
        delay(500); host.say("اجمع ${target.ar}")
        var last = 0L; var spawn = 0f
        while (got < GameHost.ROUNDS) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f); last = now
                spawn -= dt
                if (spawn <= 0f) { spawn = 1.3f; items.add(Triple((0..2).random(), -0.1f, if (Random.nextInt(2) == 0) target else pool.random())) }
                val next = items.map { it.copy(second = it.second + dt * 0.28f) }
                items.clear(); items.addAll(next.filter { it.second < 1.1f })
                items.firstOrNull { it.second in 0.78f..0.9f && it.first == lane }?.let { hit ->
                    items.remove(hit)
                    if (hit.third == target) { got++; Sounds.playFx(Fx.COIN); host.correct(target); target = pool.random(); host.say("اجمع ${target.ar}") }
                    else { Sounds.playFx(Fx.BOING, 0.5f) }
                }
            }
        }
        delay(500); host.finish(GameHost.ROUNDS, GameHost.ROUNDS)
    }
    GameFrame(host, "السواقة 🚗", got, got) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text("اجمع: ", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Ink); Pic(target.emoji, 44.dp); Text(" ${target.label()}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink) }
        LtrField { BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF546E7A)).pointerInput(Unit) {
            detectTapGestures { p -> lane = (p.x / size.width * 3).toInt().coerceIn(0, 2); Sounds.playFx(Fx.SWOOSH, 0.3f) }
        }) {
            val w = maxWidth; val h = maxHeight
            Canvas(Modifier.fillMaxSize()) {
                for (k in 1..2) { var y = ((t * 300) % 80) - 80; while (y < size.height) { drawLine(Color.White, Offset(size.width * k / 3, y), Offset(size.width * k / 3, y + 40), 8f); y += 80 } }
            }
            items.forEach { (l, y, wd) -> Box(Modifier.offset(x = w * (l / 3f) + w / 6 - 32.dp, y = h * y)) { Pic(wd.emoji, 64.dp) } }
            val cx by androidx.compose.animation.core.animateDpAsState(w * (lane / 3f) + w / 6 - 36.dp, label = "car")
            Text("🚗", fontSize = 64.sp, modifier = Modifier.offset(x = cx, y = h * 0.8f).graphicsLayer { rotationZ = -90f })
        } }
        Text("👆 المس الطريق لتغيّر المسار", fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(6.dp))
    }
}

// 19 ── Paper pinwheel: swipe to spin (no microphone)
@Composable
fun PinwheelGame(host: GameHost) {
    var speed by remember { mutableFloatStateOf(0f) }
    var angle by remember { mutableFloatStateOf(0f) }
    var spins by remember { mutableIntStateOf(0) }
    var colorIdx by remember { mutableIntStateOf(0) }
    val sparks = remember { mutableStateListOf<Triple<Offset, Color, Long>>() }
    LaunchedEffect(Unit) {
        var last = 0L; var acc = 0f
        while (spins < GameHost.ROUNDS) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f); last = now
                angle += speed * dt; acc += speed * dt
                speed *= (1 - dt * 0.8f)
                if (acc > 1440f) { acc = 0f; spins++; colorIdx = (colorIdx + 1) % COLORS.size; host.say(COLORS[colorIdx].name); host.correct() }
                sparks.removeAll { now - it.third > 900_000_000L }
                if (speed > 300 && Random.nextInt(4) == 0) sparks.add(Triple(Offset(Random.nextFloat(), Random.nextFloat()), COLORS.random().color, now))
            }
        }
        delay(400); host.finish(GameHost.ROUNDS, GameHost.ROUNDS)
    }
    GameFrame(host, "المروحة الورقية 🎐", spins, spins) {
        Text("امسح الشاشة بسرعة لتدور المروحة! 💨", fontWeight = FontWeight.Bold, color = Ink, fontSize = 18.sp)
        Box(Modifier.weight(1f).fillMaxWidth().pointerInput(Unit) {
            detectDragGestures { c, d -> c.consume(); speed = (speed + hypot(d.x, d.y) * 6f).coerceAtMost(2400f); if (Random.nextInt(8) == 0) Sounds.playFx(Fx.WIND, 0.2f) }
        }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val now = System.nanoTime()
                sparks.forEach { (p, c, st) -> val k = (now - st) / 9e8f; drawCircle(c.copy(alpha = 1 - k), 10f * (1 + k), Offset(p.x * size.width, p.y * size.height - k * 80)) }
                val c = Offset(size.width / 2, size.height * 0.42f); val r = size.minDimension * 0.34f
                drawLine(Color(0xFF8D6E63), c, Offset(c.x, size.height), 14f)
                rotate(angle, c) {
                    repeat(4) { k ->
                        rotate(k * 90f, c) {
                            val p = Path().apply { moveTo(c.x, c.y); lineTo(c.x, c.y - r); lineTo(c.x + r * 0.7f, c.y - r * 0.3f); close() }
                            drawPath(p, COLORS[(k + colorIdx) % COLORS.size].color)
                            val p2 = Path().apply { moveTo(c.x, c.y); lineTo(c.x + r * 0.7f, c.y - r * 0.3f); lineTo(c.x + r * 0.3f, c.y); close() }
                            drawPath(p2, COLORS[(k + colorIdx) % COLORS.size].color.copy(alpha = 0.6f))
                        }
                    }
                }
                drawCircle(Color(0xFFFFD166), 18f, c)
            }
        }
        Text("🌀 ${spins} / ${GameHost.ROUNDS}", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Ink, modifier = Modifier.padding(8.dp))
    }
}

// 20 ── Flower garden: plant the asked number of flowers
@Composable
fun GardenGame(host: GameHost) = Rounds(host, "حديقة الزهور 🌷") { r ->
    val n = remember { (2..(4 + host.level)).random() }
    val color = remember { listOf("🌷" to "حمراء", "🌻" to "صفراء", "🪻" to "بنفسجية", "🌸" to "وردية", "🌼" to "صفراء فاتحة").random() }
    val planted = remember { mutableStateListOf<Offset>() }
    Prompt(host, "ازرع ${NUM_AR[n]} أزهار ${color.second}", color.first)
    LtrField { BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(24.dp))
        .background(Brush.verticalGradient(listOf(Color(0xFF8FD3FF), Color(0xFF8FD3FF), Color(0xFF8D6E63))))
        .pointerInput(Unit) {
            detectTapGestures { p ->
                if (planted.size >= n) return@detectTapGestures
                planted.add(Offset(p.x / size.width, (p.y / size.height).coerceAtLeast(0.45f)))
                Sounds.playFx(Fx.POP); host.say(NUM_AR[planted.size])
                if (planted.size == n) r.win(null)
            }
        }) {
        Text("☀️", fontSize = 50.sp, modifier = Modifier.offset(x = 16.dp, y = 10.dp).floating())
        planted.forEach { p -> Text(color.first, fontSize = 52.sp, modifier = Modifier.offset(x = maxWidth * p.x - 26.dp, y = maxHeight * p.y - 40.dp).popIn()) }
        Text("👆 المس الأرض لتزرع", Modifier.align(Alignment.BottomCenter).padding(10.dp), fontWeight = FontWeight.Bold, color = Color.White)
    } }
}
