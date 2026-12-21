package com.amq.bulbulwords.ui.engage

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.absoluteOffset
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
import androidx.compose.foundation.verticalScroll
import com.amq.bulbulwords.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.COMPANIONS
import com.amq.bulbulwords.data.Category
import com.amq.bulbulwords.data.Engage
import com.amq.bulbulwords.data.Fx
import com.amq.bulbulwords.data.Inst
import com.amq.bulbulwords.data.ItemKind
import com.amq.bulbulwords.data.Lang
import com.amq.bulbulwords.data.Music
import com.amq.bulbulwords.data.Progress
import com.amq.bulbulwords.data.Reward
import com.amq.bulbulwords.data.Settings
import com.amq.bulbulwords.data.ShopItem
import com.amq.bulbulwords.data.Songs
import com.amq.bulbulwords.data.Sounds
import com.amq.bulbulwords.data.Speaker
import com.amq.bulbulwords.games.Ink
import com.amq.bulbulwords.ui.ActDef
import com.amq.bulbulwords.ui.TopBar
import com.amq.bulbulwords.ui.motion.Bulbul
import com.amq.bulbulwords.ui.motion.Confetti
import com.amq.bulbulwords.ui.motion.Mood
import com.amq.bulbulwords.ui.motion.bouncyClick
import com.amq.bulbulwords.ui.motion.floating
import com.amq.bulbulwords.ui.motion.popIn
import com.amq.bulbulwords.ui.motion.pulse
import com.amq.bulbulwords.ui.motion.rememberClock
import com.amq.bulbulwords.ui.motion.wiggle
import com.amq.bulbulwords.ui.train.Locomotive
import com.amq.bulbulwords.ui.train.RewardDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin

private val Green = Color(0xFF2EAD5B)

// ───────────────────────── Bulbul's nest ─────────────────────────

/** Where nest furniture sits in the room, as fractions of the room box. */
private val NEST_SPOTS = mapOf(
    "n_bed" to Offset(0.08f, 0.66f), "n_lamp" to Offset(0.82f, 0.52f), "n_plant" to Offset(0.86f, 0.74f),
    "n_ball" to Offset(0.62f, 0.82f), "n_teddy" to Offset(0.24f, 0.78f), "n_frame" to Offset(0.42f, 0.08f),
    "n_books" to Offset(0.06f, 0.42f), "n_guitar" to Offset(0.72f, 0.3f), "n_rocket" to Offset(0.14f, 0.2f),
    "n_balloon" to Offset(0.62f, 0.1f),
)

@Composable
fun BulbulHomeScreen(speaker: Speaker, onBack: () -> Unit, onJourney: () -> Unit, onGarage: () -> Unit, onAct: (ActDef) -> Unit) {
    val ver = Engage.version + Progress.version
    val stage = Engage.bulbulStage()
    val scope = rememberCoroutineScope()
    var mood by remember { mutableStateOf(Mood.WAVE) }
    var sleeping by remember { mutableStateOf(false) }
    var food by remember { mutableStateOf<String?>(null) }
    var ball by remember { mutableIntStateOf(0) }
    var showCompanions by remember { mutableStateOf(false) }
    var showBadges by remember { mutableStateOf(false) }
    var confetti by remember { mutableIntStateOf(0) }
    var reward by remember { mutableStateOf<Reward?>(null) }
    val fly = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    DisposableEffect(Unit) { Music.playLoop(Songs.HOME); onDispose { Music.stop() } }
    LaunchedEffect(Unit) {
        speaker.sayText(if (Engage.daysAway >= 2) "اشتقت لك كثيرًا!" else "أهلًا بك في عشي!", Lang.FUSHA)
        delay(1500); mood = Mood.IDLE
    }
    fun react(m: Mood, ms: Long = 1600) { mood = m; scope.launch { delay(ms); if (!sleeping) mood = Mood.IDLE } }

    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFBDEFD0), Color(0xFFFFF8EC))))) {
        TopBar("🪺 بيت بلبل", Green, onBack) {
            Text("⭐ ${Engage.wallet()}", Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFFE08A)).padding(horizontal = 12.dp, vertical = 6.dp), fontWeight = FontWeight.Black, color = Ink, fontSize = 18.sp)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            // Room
            BoxWithConstraints(
                Modifier.fillMaxWidth().aspectRatio(1.15f).clip(RoundedCornerShape(30.dp))
            ) {
                val dim by animateFloatAsState(if (sleeping) 0.55f else 0f, tween(800), label = "dim")
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width; val h = size.height
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFFFE3B3), Color(0xFFFFD08A))), size = Size(w, h * 0.72f))
                    // wallpaper dots
                    for (i in 0 until 8) for (j in 0 until 5) drawCircle(Color.White.copy(alpha = 0.35f), 4.dp.toPx(), Offset(w * (i + 0.5f) / 8, h * 0.72f * (j + 0.5f) / 5))
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFC68B59), Color(0xFF9C6644))), Offset(0f, h * 0.72f), Size(w, h * 0.28f))
                    // window with sky
                    drawRoundRect(if (sleeping) Color(0xFF1B1446) else Color(0xFF8FD3FF), Offset(w * 0.36f, h * 0.2f), Size(w * 0.28f, h * 0.26f), androidx.compose.ui.geometry.CornerRadius(16.dp.toPx()))
                    drawRoundRect(Color.White, Offset(w * 0.36f, h * 0.2f), Size(w * 0.28f, h * 0.26f), androidx.compose.ui.geometry.CornerRadius(16.dp.toPx()), style = Stroke(6.dp.toPx()))
                    drawLine(Color.White, Offset(w * 0.5f, h * 0.2f), Offset(w * 0.5f, h * 0.46f), 5.dp.toPx())
                    // nest
                    drawOval(Color(0xFF8D5524), Offset(w * 0.3f, h * 0.7f), Size(w * 0.4f, h * 0.14f))
                    drawOval(Color(0xFFB07D48), Offset(w * 0.33f, h * 0.68f), Size(w * 0.34f, h * 0.1f))
                    drawRect(Color(0xFF0B1340).copy(alpha = dim), size = size)
                    if (sleeping) repeat(12) { i -> drawCircle(Color(0xFFFFF4C2), 2.5.dp.toPx(), Offset(w * ((i * 37 % 100) / 100f), h * ((i * 53 % 60) / 100f))) }
                }
                if (sleeping) Text("🌙", fontSize = 30.sp, modifier = Modifier.offset(x = maxWidth * 0.42f, y = maxHeight * 0.24f))
                // furniture
                Engage.nestItems().forEach { id ->
                    val spot = NEST_SPOTS[id] ?: return@forEach
                    val item = Engage.SHOP.first { it.id == id }
                    Text(item.emoji, fontSize = 40.sp, modifier = Modifier.offset(x = maxWidth * spot.x, y = maxHeight * spot.y).popIn().bouncyClick {
                        Sounds.playFx(listOf(Fx.BOING, Fx.POP, Fx.SPRING, Fx.MAGIC).random()); speaker.sayText(item.name, Lang.FUSHA)
                    })
                }
                // Bulbul
                val size = maxWidth * 0.42f
                Box(
                    Modifier.offset(x = maxWidth * 0.29f, y = maxHeight * 0.36f)
                        .absoluteOffset { IntOffset(fly.value.x.roundToInt(), fly.value.y.roundToInt()) }
                        .size(size)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { if (!sleeping) { Sounds.playFx(Fx.BOING); speaker.sayText("هههه! هذا يدغدغ", Lang.FUSHA); react(Mood.HAPPY) } },
                                onDoubleTap = { scope.launch { Sounds.playFx(Fx.JUMP); fly.animateTo(Offset(0f, -180f), tween(220)); fly.animateTo(Offset.Zero, spring(0.4f)) } },
                                onLongPress = {
                                    react(Mood.HAPPY, 3500)
                                    Music.playOnce(Songs.LIST.first { it.id == "twinkle" }.let { s -> com.amq.bulbulwords.data.Song(s.id, s.title, s.emoji, 150, s.notes.take(14), Inst.FLUTE) })
                                },
                            )
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDrag = { ch, d -> ch.consume(); scope.launch { fly.snapTo(fly.value + d) }; mood = Mood.HAPPY },
                                onDragEnd = { scope.launch { Sounds.playFx(Fx.SWOOSH); fly.animateTo(Offset.Zero, spring(0.5f, Spring.StiffnessLow)); react(Mood.IDLE, 0) } },
                            )
                        },
                ) { Bulbul(size, if (sleeping) Mood.SLEEP else mood, stage) }
                food?.let { f -> Text(f, fontSize = 42.sp, modifier = Modifier.offset(x = maxWidth * 0.2f, y = maxHeight * 0.45f).popIn().wiggle()) }
                if (ball > 0) BouncingBall(ball, Modifier.fillMaxSize())
            }
            Spacer(Modifier.height(10.dp))
            // Care buttons
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                CareButton("🍓", "أطعمه", Color(0xFFFF6B6B)) {
                    sleeping = false
                    val f = listOf("🍓", "🍎", "🍌", "🍇", "🌽", "🍪").random()
                    food = f; Sounds.playFx(Fx.POP)
                    scope.launch { delay(700); food = null; Sounds.playFx(Fx.BURP, 0.5f); speaker.sayText("لذيذ! شكرًا", Lang.FUSHA); react(Mood.HAPPY) }
                }
                CareButton(if (sleeping) "☀️" else "🌙", if (sleeping) "أيقظه" else "نيّمه", Color(0xFF5B5FC7)) {
                    sleeping = !sleeping
                    if (sleeping) { mood = Mood.SLEEP; Sounds.playFx(Fx.YAWN); Music.stop(); Music.playLoop(Songs.LULLABIES[0], beat = false) }
                    else { Music.stop(); Music.playLoop(Songs.HOME); Sounds.playFx(Fx.CUCKOO, 0.5f); react(Mood.WAVE) }
                }
                CareButton("🎾", "العب معه", Color(0xFFFF9F1C)) { sleeping = false; ball++; Sounds.playFx(Fx.BOING); react(Mood.HAPPY, 2500) }
            }
            Spacer(Modifier.height(14.dp))
            GrowthCard(stage)
            Spacer(Modifier.height(14.dp))
            val tiles = listOf(
                Triple("🗺️", "رحلة القطار", Color(0xFF2F80ED)) to onJourney,
                Triple("🛠️", "ورشة القطار", Color(0xFFFF8A3D)) to onGarage,
                Triple(COMPANIONS[Settings.companion].emoji, "اختر رفيقك", Color(0xFF9B5DE5)) to { showCompanions = true },
                Triple("🏅", "شاراتي", Color(0xFFF4B400)) to { showBadges = true },
            )
            tiles.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEachIndexed { i, (t, click) ->
                        Box(Modifier.weight(1f)) { com.amq.bulbulwords.ui.MenuCard(com.amq.bulbulwords.ui.MenuItem(t.first, t.second, t.third, onClick = click), i, height = 130) }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.height(10.dp))
        }
    }
    Confetti(confetti)
    reward?.let { RewardDialog(it) { reward = null } }
    if (showCompanions) CompanionDialog(speaker) { showCompanions = false }
    if (showBadges) BadgesDialog { showBadges = false }
    if (ver < 0) Text("")
}

@Composable
private fun BouncingBall(key: Int, modifier: Modifier) {
    val p = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { p.animateTo(1f, tween(2200)) }
    if (p.value >= 1f) return
    BoxWithConstraints(modifier) {
        val x = maxWidth * (0.1f + 0.8f * p.value)
        val bounce = kotlin.math.abs(sin(p.value * Math.PI * 4)).toFloat()
        Text("🎾", fontSize = 34.sp, modifier = Modifier.offset(x = x, y = maxHeight * (0.82f - 0.4f * bounce)).graphicsLayer { rotationZ = p.value * 720 })
    }
}

@Composable
private fun CareButton(emoji: String, label: String, color: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(78.dp).clip(CircleShape).background(color).bouncyClick(onClick = onClick), contentAlignment = Alignment.Center) {
            Text(emoji, fontSize = 38.sp)
        }
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}

@Composable
private fun GrowthCard(stage: Int) {
    val learned = Engage.learnedCount()
    val next = (stage + 1) * 25
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White).padding(14.dp)) {
        Text("بلبل يكبر كلما تعلّمت", fontWeight = FontWeight.Black, color = Ink, fontSize = 17.sp)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Engage.STAGE_EMOJI.forEachIndexed { i, e ->
                Text(e, fontSize = if (i == stage) 46.sp else 30.sp, modifier = if (i == stage) Modifier.pulse() else Modifier.graphicsLayer { alpha = if (i < stage) 1f else 0.3f })
                if (i < 3) Text("➜", color = Ink.copy(alpha = 0.3f), modifier = Modifier.graphicsLayer { scaleX = -1f })
            }
        }
        if (stage < 3) {
            val frac = ((learned - stage * 25) / 25f).coerceIn(0f, 1f)
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(Color(0x1A000000))) {
                Box(Modifier.fillMaxWidth(frac).height(14.dp).clip(RoundedCornerShape(7.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF8AC926), Green))))
            }
            Text("تعلّم ${next - learned} كلمة أخرى ليكبر بلبل", fontSize = 13.sp, color = Ink.copy(alpha = 0.7f))
        } else Text("بلبل أصبح ملوّنًا! أنت رائع 🌈", fontSize = 13.sp, color = Ink.copy(alpha = 0.7f))
    }
}

@Composable
private fun CompanionDialog(speaker: Speaker, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(30.dp)).background(Color.White).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("اختر رفيقك في الألعاب", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Ink)
            Spacer(Modifier.height(10.dp))
            COMPANIONS.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { c ->
                        val i = COMPANIONS.indexOf(c)
                        val sel = Settings.companion == i
                        Column(
                            Modifier.clip(RoundedCornerShape(20.dp)).background(if (sel) Color(0xFFFFE08A) else Color(0xFFF4F4F8))
                                .bouncyClick { Settings.companion = i; Settings.save(); speaker.sayText("${c.name}! ${c.cheer}", Lang.FUSHA) }.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(c.emoji, fontSize = 40.sp, modifier = if (sel) Modifier.wiggle() else Modifier)
                            Text(c.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Text("تم ✔", Modifier.clip(RoundedCornerShape(50)).background(Green).bouncyClick(onClick = onDismiss).padding(horizontal = 40.dp, vertical = 12.dp), color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
        }
    }
}

@Composable
private fun BadgesDialog(onDismiss: () -> Unit) {
    val badges = Engage.badges()
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(30.dp)).background(Color.White).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🏅 شاراتي", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ink)
            Text("أكمل ملصقات مجموعة لتربح شارتها", fontSize = 13.sp, color = Ink.copy(alpha = 0.7f))
            Spacer(Modifier.height(10.dp))
            Category.values().toList().chunked(5).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { c ->
                        val got = c.id in badges
                        val ws = com.amq.bulbulwords.data.WordRepo.of(c)
                        val n = ws.count { Progress.isMastered(it.id) }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(54.dp)) {
                            Box(Modifier.size(50.dp).clip(CircleShape).background(if (got) c.color else Color(0xFFE9E9EF)), contentAlignment = Alignment.Center) {
                                Text(c.emoji, fontSize = 26.sp, modifier = Modifier.graphicsLayer { alpha = if (got) 1f else 0.35f })
                            }
                            Text("$n/${ws.size}", fontSize = 10.sp, color = Ink)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text("حسنًا", Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFF4B400)).bouncyClick(onClick = onDismiss).padding(horizontal = 40.dp, vertical = 12.dp), color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
        }
    }
}

// ───────────────────────── Journey map ─────────────────────────

@Composable
fun JourneyScreen(speaker: Speaker, onBack: () -> Unit) {
    val ver = Engage.version
    val unlocked = Engage.unlockedStations()
    val learned = Engage.learnedCount()
    val t = rememberClock()
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF8FD3FF), Color(0xFFD9F7BE))))) {
        TopBar("🗺️ رحلة القطار", Color(0xFF2F80ED), onBack)
        val next = Engage.STATIONS.getOrNull(unlocked)
        if (next != null) Text(
            "تعلّم ${next.needWords - learned} كلمة للوصول إلى ${next.emoji} ${next.name}",
            Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(50)).background(Color.White).padding(horizontal = 14.dp, vertical = 8.dp),
            fontWeight = FontWeight.Bold, color = Ink,
        )
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            val stepH = 130.dp
            val mw = maxWidth
            val total = stepH * Engage.STATIONS.size + 60.dp
            Box(Modifier.fillMaxWidth().height(total)) {
                Canvas(Modifier.fillMaxSize()) {
                    val path = Path()
                    Engage.STATIONS.forEachIndexed { i, _ ->
                        val x = size.width * (if (i % 2 == 0) 0.28f else 0.72f)
                        val y = size.height - (stepH.toPx() * (i + 0.5f)) - 30.dp.toPx()
                        if (i == 0) path.moveTo(x, y) else {
                            val px = size.width * (if ((i - 1) % 2 == 0) 0.28f else 0.72f)
                            val py = y + stepH.toPx()
                            path.cubicTo(px, py - stepH.toPx() * 0.5f, x, y + stepH.toPx() * 0.5f, x, y)
                        }
                    }
                    drawPath(path, Color(0xFF8D6E63), style = Stroke(22.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(path, Color(0xFFFFE0B2), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 18f), -t * 60f)))
                }
                Engage.STATIONS.forEachIndexed { i, st ->
                    val open = i < unlocked
                    val cur = i == Engage.currentStation
                    val x = mw * (if (i % 2 == 0) 0.28f else 0.72f) - 50.dp
                    val y = total - stepH * (i + 0.5f) - 30.dp - 50.dp
                    Column(
                        Modifier.offset(x = x, y = y).width(100.dp).bouncyClick(enabled = open) {
                            Engage.currentStation = i; Sounds.playFx(Engage.whistle(), 0.6f); speaker.sayText(st.name, Lang.FUSHA)
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.size(86.dp).clip(CircleShape).background(if (open) Brush.verticalGradient(st.sky) else Brush.verticalGradient(listOf(Color(0xFFBDBDBD), Color(0xFF9E9E9E)))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(if (open) st.emoji else "🔒", fontSize = 42.sp, modifier = if (cur) Modifier.pulse() else Modifier)
                            if (cur) Text("🚂", fontSize = 30.sp, modifier = Modifier.align(Alignment.TopEnd).offset(x = 14.dp, y = (-10).dp).floating(4f, 800))
                        }
                        Text(if (open) st.name else "❓ ${st.needWords}", fontWeight = FontWeight.Black, color = Ink, fontSize = 14.sp,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.85f)).padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
            }
        }
    }
    if (ver < 0) Text("")
}

// ───────────────────────── Garage ─────────────────────────

@Composable
fun GarageScreen(speaker: Speaker, onBack: () -> Unit) {
    val ver = Engage.version + Progress.version
    var tab by remember { mutableIntStateOf(0) }
    var confetti by remember { mutableIntStateOf(0) }
    var noStars by remember { mutableStateOf(false) }
    val kinds = listOf(ItemKind.COLOR to "🎨 الألوان", ItemKind.MODEL to "🚂 الشكل", ItemKind.DECO to "✨ الزينة", ItemKind.WHISTLE to "📯 الصفارة", ItemKind.NEST to "🪺 العش")
    val clock = rememberClock()
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFFFD6A5), Color(0xFFFFF8EC))))) {
        TopBar("🛠️ ورشة القطار", Color(0xFFFF8A3D), onBack) {
            Text("⭐ ${Engage.wallet()}", Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFFE08A)).padding(horizontal = 12.dp, vertical = 6.dp), fontWeight = FontWeight.Black, color = Ink, fontSize = 18.sp)
        }
        Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                Locomotive(170.dp, clock, com.amq.bulbulwords.data.Season.NONE, { Sounds.playFx(Engage.whistle()) }, Mood.HAPPY)
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            kinds.forEachIndexed { i, (_, l) ->
                Text(l, Modifier.clip(RoundedCornerShape(50)).background(if (tab == i) Ink else Color.White).bouncyClick { tab = i }.padding(horizontal = 14.dp, vertical = 9.dp),
                    color = if (tab == i) Color.White else Ink, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(10.dp))
        val kind = kinds[tab].first
        val items = Engage.SHOP.filter { it.kind == kind }
        LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.weight(1f).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items) { item -> ShopCard(item, ver) { ok ->
                if (ok) { confetti++; Sounds.playFx(item.fx ?: Fx.MAGIC); speaker.sayText(item.name, Lang.FUSHA) } else { noStars = true; Sounds.playFx(Fx.WRONG_SOFT) }
            } }
        }
    }
    Confetti(confetti)
    if (noStars) RewardDialog(Reward("⭐", "اجمع نجومًا أكثر بالتعلّم واللعب!")) { noStars = false }
}

@Composable
private fun ShopCard(item: ShopItem, ver: Int, onResult: (Boolean) -> Unit) {
    val owned = item.id in Engage.owned()
    val selected = when (item.kind) {
        ItemKind.DECO -> item.id in Engage.decos()
        ItemKind.NEST -> owned
        else -> Engage.selected(item.kind) == item.id
    }
    Column(
        Modifier.clip(RoundedCornerShape(22.dp)).background(if (selected) Color(0xFFB8F2C0) else Color.White)
            .bouncyClick {
                if (!owned) { if (Engage.buy(item)) { if (item.kind == ItemKind.DECO) Engage.toggleDeco(item.id) else if (item.kind != ItemKind.NEST) Engage.select(item); onResult(true) } else onResult(false) }
                else when (item.kind) {
                    ItemKind.DECO -> { Engage.toggleDeco(item.id); onResult(true) }
                    ItemKind.NEST -> onResult(true)
                    else -> { Engage.select(item); onResult(true) }
                }
            }.padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (item.kind == ItemKind.COLOR) Box(Modifier.size(50.dp).clip(CircleShape).background(if (item.id == "c_rainbow") Brush.sweepGradient(com.amq.bulbulwords.ui.motion.Motion.Party) else Brush.linearGradient(listOf(item.color, item.color))))
        else Text(item.emoji, fontSize = 44.sp)
        Text(item.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center, maxLines = 1)
        Text(if (owned) (if (selected) "✔" else "") else "⭐ ${item.cost}", fontSize = 13.sp, fontWeight = FontWeight.Black, color = if (owned) Green else Color(0xFFE08E0B))
    }
    if (ver < 0) Text("")
}

// ───────────────────────── Smart break ─────────────────────────

@Composable
fun BreakDialog(speaker: Speaker, onDismiss: () -> Unit) {
    val idea = remember { listOf("💧" to "هيا نشرب الماء!", "🦘" to "لنقفز 5 مرات!", "🙆" to "لنتمدد مثل القطة!", "👀" to "انظر من النافذة وعدّ 3 أشياء!", "🤗" to "اذهب واحضن ماما أو بابا!").random() }
    LaunchedEffect(Unit) { Sounds.playFx(Fx.YAWN); speaker.sayText("تعبنا، لنرتاح قليلًا! ${idea.second}", Lang.FUSHA) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(32.dp)).background(Brush.verticalGradient(listOf(Color(0xFFD7E3FF), Color.White))).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Bulbul(130.dp, Mood.SLEEP, Engage.bulbulStage())
            Text("وقت الاستراحة!", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Ink)
            Spacer(Modifier.height(6.dp))
            Text(idea.first, fontSize = 64.sp, modifier = Modifier.wiggle())
            Text(idea.second, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            Text("حسنًا 👍", Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF5B5FC7)).bouncyClick(onClick = onDismiss).padding(horizontal = 36.dp, vertical = 12.dp), color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
        }
    }
}
