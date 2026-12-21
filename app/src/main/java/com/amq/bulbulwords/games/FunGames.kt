package com.amq.bulbulwords.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.Category
import com.amq.bulbulwords.data.Fx
import com.amq.bulbulwords.data.Lang
import com.amq.bulbulwords.data.Settings
import com.amq.bulbulwords.data.Sounds
import com.amq.bulbulwords.data.Word
import com.amq.bulbulwords.ui.GameDef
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
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

fun funGames(): List<GameDef> = listOf(
    GameDef("mole", "اضرب الخلد", "🔨", Color(0xFF8D5524)) { MoleGame(it) },
    GameDef("bubblewrap", "فقاعات التغليف", "🫧", Color(0xFF00BBF9)) { BubbleWrapGame(it) },
    GameDef("fireworks", "الألعاب النارية", "🎆", Color(0xFF3B2F63)) { FireworksGame(it) },
    GameDef("popcorn", "الفشار", "🍿", Color(0xFFFFB703)) { PopcornGame(it) },
    GameDef("frog", "الضفدع القافز", "🐸", Color(0xFF2EAD5B)) { FrogJumpGame(it) },
    GameDef("gifts", "الهدايا والشبابيك", "🎁", Color(0xFFE63946)) { GiftsGame(it) },
    GameDef("fishing", "صيد السمك", "🎣", Color(0xFF1982C4)) { FishingGame(it, winter = false) },
    GameDef("guessanimal", "خمّن الحيوان", "🔊", Color(0xFFF15BB5)) { GuessAnimalGame(it) },
    GameDef("feedbulbul", "أطعم بلبل", "🐦", Color(0xFFFF9F1C)) { FeedBulbulGame(it) },
    GameDef("scratch", "بطاقات الخدش", "🪙", Color(0xFF6C757D)) { ScratchGame(it) },
    GameDef("bugs", "الحشرات الضاحكة", "🐞", Color(0xFF8AC926)) { BugsGame(it) },
    GameDef("bricks", "كسر الطوب", "🧱", Color(0xFFFF595E)) { BricksGame(it, shapes = false) },
    GameDef("bricksshapes", "كسر الطوب بالأشكال", "🔺", Color(0xFF6A4C93)) { BricksGame(it, shapes = true) },
    GameDef("toss", "تصويب الكرات", "🎯", Color(0xFFFF7F11)) { TossGame(it) },
    GameDef("bunny", "الأرنب القافز", "🐰", Color(0xFFFF7EB6)) { BunnyGame(it) },
    GameDef("rope", "نط الحبل", "🪢", Color(0xFF00A6A6)) { RopeGame(it) },
    GameDef("longcat", "القطة الطويلة", "🐈", Color(0xFFFFA94D)) { LongCatGame(it) },
    GameDef("drive", "السواقة", "🚗", Color(0xFF4361EE)) { DriveGame(it) },
    GameDef("pinwheel", "المروحة الورقية", "🎐", Color(0xFF52A675)) { PinwheelGame(it) },
    GameDef("garden", "حديقة الزهور", "🌷", Color(0xFF06D6A0)) { GardenGame(it) },
)

// 1 ── Whack-a-mole
@Composable
private fun MoleGame(host: GameHost) = Rounds(host, "اضرب الخلد 🔨") { r ->
    val words = remember { wordsOf(Category.ANIMALS).shuffled().take(4) }
    val target = words[0]
    val up = remember { mutableStateListOf(-1, -1, -1, -1, -1, -1) }
    var hit by remember { mutableIntStateOf(-1) }
    LaunchedEffect(Unit) {
        delay(900)
        while (hit < 0) {
            val hole = (0 until 6).random()
            up[hole] = if (Random.nextInt(3) == 0) 0 else (1..3).random().let { if (it < words.size) it else 0 }
            if ((0 until 6).none { up[it] == 0 }) up[(0 until 6).filter { it != hole }.random()] = 0
            delay(1400L - r.round * 60)
            if (hit < 0) for (i in 0 until 6) if (Random.nextBoolean()) up[i] = -1
        }
    }
    Prompt(host, "اضرب ${arDef(target.ar)}!", target.emoji)
    Spacer(Modifier.height(12.dp))
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.SpaceEvenly) {
        (0 until 3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                (0 until 2).forEach { c ->
                    val i = row * 2 + c
                    val who = up[i]
                    val y by animateFloatAsState(if (who >= 0) 0f else 1f, tween(220), label = "m")
                    Box(Modifier.size(140.dp, 120.dp), contentAlignment = Alignment.BottomCenter) {
                        Box(Modifier.size(130.dp, 44.dp).clip(RoundedCornerShape(50)).background(Color(0xFF5D3A1A)))
                        Box(Modifier.size(110.dp, 110.dp).clip(RoundedCornerShape(topStart = 60.dp, topEnd = 60.dp)).padding(bottom = 20.dp), contentAlignment = Alignment.BottomCenter) {
                            if (who >= 0) Box(Modifier.graphicsLayer { translationY = y * 100 * density }.bouncyClick(sound = false) {
                                if (who == 0) { hit = i; Sounds.playFx(Fx.BOING); host.say(target); r.win(target) } else { Sounds.playFx(Fx.WOODBLOCK); r.miss() }
                            }) { Pic(words[who].emoji, 80.dp, Modifier.graphicsLayer { rotationZ = if (hit == i) 20f else 0f }) }
                        }
                        if (hit == i) Text("💥", fontSize = 40.sp, modifier = Modifier.align(Alignment.TopCenter))
                    }
                }
            }
        }
    }
}

// 2 ── Bubble wrap
@Composable
private fun BubbleWrapGame(host: GameHost) {
    val words = remember { host.emojiPool().shuffled().take(20) }
    val popped = remember { mutableStateListOf<Int>() }
    GameFrame(host, "فقاعات التغليف 🫧", popped.size * GameHost.ROUNDS / 20, popped.size) {
        Text("افرقع كل الفقاعات!", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Ink)
        Spacer(Modifier.height(10.dp))
        Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0x55B3E5FC)).padding(8.dp), verticalArrangement = Arrangement.SpaceEvenly) {
            (0 until 5).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    (0 until 4).forEach { c ->
                        val i = row * 4 + c
                        val p = i in popped
                        Box(
                            Modifier.size(78.dp).clip(CircleShape).background(if (p) Brush.radialGradient(listOf(Color(0x33FFFFFF), Color(0x22FFFFFF))) else Brush.radialGradient(listOf(Color.White, Color(0xFF9EE7F5), Color(0xFF48CAE4)), center = Offset(60f, 60f)))
                                .bouncyClick(enabled = !p, sound = false) {
                                    popped.add(i); Sounds.playFx(Fx.POP); host.say(words[i]); host.touched = true
                                    if (popped.size == 20) host.finish(GameHost.ROUNDS, GameHost.ROUNDS)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (p) Pic(words[i].emoji, 50.dp, Modifier.popIn()) else Box(Modifier.size(22.dp).offset((-14).dp, (-14).dp).clip(CircleShape).background(Color.White.copy(alpha = 0.8f)))
                        }
                    }
                }
            }
        }
    }
}

// 3 ── Fireworks
@Composable
private fun FireworksGame(host: GameHost) = Rounds(host, "الألعاب النارية 🎆") { r ->
    val options = remember { COLORS.take(6).shuffled().take(3 + host.level.coerceAtMost(1)) }
    val target = options[0]
    val bursts = remember { mutableStateListOf<Triple<Offset, Color, Long>>() }
    val t = rememberClock()
    Prompt(host, "فجّر النجمة ال${target.name.removePrefix("ال")}ء".let { "فجّر النجمة ذات اللون ${target.name}" })
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF0B1340), Color(0xFF3B2A7A))))
        .pointerInput(Unit) { detectTapGestures { p -> bursts.add(Triple(p, COLORS.random().color, System.nanoTime())); Sounds.playFx(Fx.POP, 0.5f) } }) {
        val w = maxWidth; val h = maxHeight
        Canvas(Modifier.fillMaxSize()) {
            val now = System.nanoTime(); t.let { }
            bursts.removeAll { now - it.third > 1_200_000_000L }
            bursts.forEach { (p, c, st) ->
                val k = (now - st) / 1.2e9f
                repeat(14) { i ->
                    val a = i * 2 * Math.PI / 14
                    val d = k * 160 * density
                    drawCircle(c.copy(alpha = 1 - k), 6 * density, p + Offset((cos(a) * d).toFloat(), (sin(a) * d + k * k * 60 * density).toFloat()))
                }
            }
        }
        val pos = remember { options.indices.shuffled() }
        options.forEachIndexed { i, nc ->
            val x = w * (0.12f + pos[i] * (0.76f / options.size.coerceAtLeast(1)))
            Canvas(Modifier.offset(x = x, y = h * (0.2f + 0.25f * (i % 2))).size(90.dp).floating(10f, 1300 + i * 200).bouncyClick(sound = false) {
                Sounds.playFx(Fx.ROCKET, 0.5f)
                if (i == 0) { Sounds.playFx(Fx.CHEER, 0.5f); r.win(null) } else r.miss()
            }) {
                val c = center; val R = size.minDimension * 0.48f
                val star = Path().apply { for (k in 0 until 10) { val a = -Math.PI / 2 + k * Math.PI / 5; val rr = if (k % 2 == 0) R else R * 0.45f; val px = c.x + (cos(a) * rr).toFloat(); val py = c.y + (sin(a) * rr).toFloat(); if (k == 0) moveTo(px, py) else lineTo(px, py) }; close() }
                drawCircle(Brush.radialGradient(listOf(nc.color.copy(alpha = 0.6f), Color.Transparent), c, R * 1.1f), R * 1.1f, c)
                drawPath(star, nc.color)
                drawPath(star, Color.White.copy(alpha = 0.7f), style = Stroke(4f))
            }
        }
    }
}

// 4 ── Popcorn
@Composable
private fun PopcornGame(host: GameHost) = Rounds(host, "الفشار 🍿") { r ->
    val n = remember { (2..(4 + host.level * 2)).random() }
    val popped = remember { mutableStateListOf<Int>() }
    Prompt(host, if (popped.size < n) "المس حبات الذرة لتصبح فشارًا!" else "كم حبة فشار؟")
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        (0 until n).forEach { i ->
            val p = i in popped
            Text(if (p) "🍿" else "🌽", fontSize = if (n > 5) 40.sp else 56.sp, modifier = Modifier.hop(if (p) i else null, 40f).bouncyClick(enabled = !p, sound = false) {
                popped.add(i); Sounds.playFx(Fx.POP); host.say(NUM_AR[popped.size])
            })
        }
    }
    if (popped.size == n) {
        val opts = remember { (listOf(n) + (1..8).filter { it != n }.shuffled().take(2)).shuffled() }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(bottom = 20.dp)) {
            opts.forEach { k ->
                Text("$k", Modifier.size(90.dp).clip(CircleShape).background(Color.White).bouncyClick { if (k == n) r.win(null) else r.miss() }.padding(top = 10.dp),
                    fontSize = 46.sp, fontWeight = FontWeight.Black, color = Ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

// 5 ── Frog jump onto the right lily pad
@Composable
private fun FrogJumpGame(host: GameHost) = Rounds(host, "الضفدع القافز 🐸") { r ->
    val words = remember { host.emojiPool().shuffled().take(host.choices.coerceAtLeast(3)) }
    val target = remember { words.random() }
    val frog = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scope = rememberCoroutineScope()
    Prompt(host, "اقفز إلى ${arDef(target.ar)}", target.emoji)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF4FC3F7), Color(0xFF0277BD))))) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
        val pads = remember(w) { words.indices.map { Offset(w * (0.18f + 0.64f * it / (words.size - 1).coerceAtLeast(1)), h * (0.28f + 0.12f * (it % 2))) } }
        words.forEachIndexed { i, wd ->
            Box(Modifier.offset { IntOffset((pads[i].x - 60.dp.toPx()).roundToInt(), (pads[i].y - 45.dp.toPx()).roundToInt()) }.size(120.dp, 90.dp).clip(CircleShape).background(Color(0xFF43A047))
                .bouncyClick(sound = false) {
                    scope.launch {
                        Sounds.playFx(Fx.JUMP)
                        val start = Offset(w / 2, h * 0.85f)
                        frog.animateTo(pads[i] - start + Offset(0f, -20f), tween(450, easing = FastOutSlowInEasing))
                        if (wd == target) { Sounds.playFx(Fx.SPLASH, 0.4f); host.say(target); r.win(target) } else { r.miss(); delay(300); frog.animateTo(Offset.Zero, tween(400)) }
                    }
                }, contentAlignment = Alignment.Center) { Pic(wd.emoji, 54.dp) }
        }
        Box(Modifier.offset { IntOffset((w / 2 - 40.dp.toPx() + frog.value.x).roundToInt(), (h * 0.85f - 40.dp.toPx() + frog.value.y).roundToInt()) }) { Text("🐸", fontSize = 60.sp) }
    }
}

// 6 ── Gifts and windows: open them to find the asked one
@Composable
private fun GiftsGame(host: GameHost) = Rounds(host, "الهدايا والشبابيك 🎁") { r ->
    val words = remember { host.emojiPool().shuffled().take(6) }
    val target = remember { words.random() }
    val open = remember { mutableStateListOf<Int>() }
    Prompt(host, "أين ${arDef(target.ar)}؟ افتح الهدايا", null)
    Spacer(Modifier.height(10.dp))
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.SpaceEvenly) {
        (0 until 3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                (0 until 2).forEach { c ->
                    val i = row * 2 + c
                    val o = i in open
                    val wd = words[i]
                    Box(Modifier.size(130.dp, 120.dp).clip(RoundedCornerShape(22.dp)).background(if (row == 1) Color(0xFF8ECAE6) else Color.White).bouncyClick(enabled = !o, sound = false) {
                        open.add(i); Sounds.playFx(Fx.MAGIC, 0.5f); host.say(wd)
                        if (wd == target) r.win(target) else r.miss()
                    }, contentAlignment = Alignment.Center) {
                        if (o) Pic(wd.emoji, 76.dp, Modifier.popIn()) else Text(if (row == 1) "🪟" else "🎁", fontSize = 70.sp, modifier = Modifier.wiggle(true, 4f, 1200 + i * 90))
                    }
                }
            }
        }
    }
}

// 7 ── Fishing (also the winter fishing game)
@Composable
fun FishingGame(host: GameHost, winter: Boolean) = Rounds(host, if (winter) "صيد الشتاء 🎣❄️" else "صيد السمك 🎣") { r ->
    val words = remember { host.emojiPool().shuffled().take(4) }
    val target = words[0]
    val t = rememberClock()
    var caught by remember { mutableIntStateOf(-1) }
    Prompt(host, "اصطد السمكة التي عليها ${arDef(target.ar)}", target.emoji)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(24.dp))
        .background(if (winter) Brush.verticalGradient(listOf(Color(0xFFE3F2FD), Color(0xFF90CAF9), Color(0xFF1565C0))) else Brush.verticalGradient(listOf(Color(0xFF81D4FA), Color(0xFF0277BD), Color(0xFF01579B))))) {
        val w = maxWidth; val h = maxHeight
        if (winter) { Box(Modifier.fillMaxWidth().height(40.dp).background(Color.White)); Box(Modifier.offset(x = w * 0.08f, y = (-6).dp)) { Bulbul(90.dp, Mood.HAPPY, 2, hat = "wool") } }
        else Text("🛶", fontSize = 64.sp, modifier = Modifier.offset(x = w * 0.05f, y = 0.dp))
        words.forEachIndexed { i, wd ->
            val dir = if (i % 2 == 0) 1 else -1
            val speed = 0.06f + i * 0.015f
            val p = ((t * speed + i * 0.27f) % 1f)
            val x = if (dir > 0) (w + 120.dp) * p - 120.dp else w - (w + 120.dp) * p
            val y = h * (0.28f + i * 0.17f) + (sin(t * 2 + i) * 8).dp
            Row(Modifier.offset(x = x, y = if (caught == i) 0.dp else y).bouncyClick(enabled = caught < 0, sound = false) {
                if (wd == target) { caught = i; Sounds.playFx(Fx.SPLASH); host.say(target); r.win(target) } else { Sounds.playFx(Fx.BUBBLES, 0.5f); r.miss() }
            }, verticalAlignment = Alignment.CenterVertically) {
                Text("🐟", fontSize = 56.sp, modifier = Modifier.graphicsLayer { scaleX = if (dir > 0) -1f else 1f })
                Box(Modifier.size(54.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)), contentAlignment = Alignment.Center) { Pic(wd.emoji, 40.dp) }
            }
        }
    }
}

// 8 ── Guess the animal by its sound only
@Composable
private fun GuessAnimalGame(host: GameHost) = Rounds(host, "خمّن الحيوان 🔊") { r ->
    val opts = remember { wordsOf(Category.ANIMALS, Category.BIRDS).filter { it.sound != null }.shuffled().take(host.choices.coerceAtLeast(3)) }
    val target = remember { opts.random() }
    LaunchedEffect(Unit) { delay(500); host.speaker.saySound(target) }
    Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
        Text("🔊", fontSize = 90.sp, modifier = Modifier.wiggle(true, 10f).bouncyClick { host.speaker.saySound(target) })
        Text("من صاحب هذا الصوت؟", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ink)
        Choices(opts, 120) { if (it == target) { host.say(target); r.win(target) } else r.miss() }
    }
}

// 9 ── Feed Bulbul by dragging food into his beak
@Composable
private fun FeedBulbulGame(host: GameHost) = Rounds(host, "أطعم بلبل 🐦") { r ->
    val foods = remember { wordsOf(Category.FRUITS, Category.VEGETABLES, Category.FOOD).shuffled().take(host.choices.coerceAtLeast(3)) }
    val target = remember { foods.random() }
    val zones = remember { DropZones() }
    var mood by remember { mutableStateOf(Mood.IDLE) }
    Prompt(host, "أطعم بلبل ${target.ar}", target.emoji)
    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.dropZone(zones, 1)) { Bulbul(200.dp, mood, 2) }
    }
    Text("👇 اسحب الطعام إلى بلبل", fontWeight = FontWeight.Bold, color = Ink)
    Row(Modifier.fillMaxWidth().padding(bottom = 20.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        foods.forEach { f ->
            DraggableItem(onDrop = { p ->
                if (zones.at(p) == 1) {
                    if (f == target) { Sounds.playFx(Fx.BURP, 0.5f); mood = Mood.HAPPY; host.say("لذيذ!"); r.win(target); true }
                    else { r.miss(); false }
                } else false
            }) { Pic(f.emoji, 70.dp) }
        }
    }
}

/** An item that follows the finger and snaps back unless [onDrop] (root position) accepts it. */
@Composable
fun DraggableItem(modifier: Modifier = Modifier, onDrop: (Offset) -> Boolean, content: @Composable () -> Unit) {
    val off = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var gone by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    if (gone) { Box(modifier.size(70.dp)); return }
    Box(
        modifier
            .androidx_onPos { origin = it }
            .absoluteOffset { IntOffset(off.value.x.roundToInt(), off.value.y.roundToInt()) }
            .graphicsLayer { val s = if (off.value != Offset.Zero) 1.15f else 1f; scaleX = s; scaleY = s }
            .pointerInput(Unit) {
                var last = Offset.Zero
                detectDragGestures(
                    onDragStart = { last = it; Sounds.playFx(Fx.TICK, 0.4f) },
                    onDrag = { c, d -> c.consume(); last += d; scope.launch { off.snapTo(off.value + d) } },
                    onDragEnd = {
                        val center = origin + off.value
                        if (onDrop(center)) gone = true else scope.launch { off.animateTo(Offset.Zero, spring(0.5f)) }
                    },
                )
            },
    ) { content() }
}

/** Calls [f] with this element's centre in root coordinates. */
fun Modifier.androidx_onPos(f: (Offset) -> Unit): Modifier = this.onGloballyPositioned { f(it.boundsInRoot().center) }
