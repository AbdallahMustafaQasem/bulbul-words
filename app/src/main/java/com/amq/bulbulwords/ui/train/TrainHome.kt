package com.amq.bulbulwords.ui.train

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.amq.bulbulwords.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.Category
import com.amq.bulbulwords.data.Engage
import com.amq.bulbulwords.data.Fx
import com.amq.bulbulwords.data.Lang
import com.amq.bulbulwords.data.Music
import com.amq.bulbulwords.data.Progress
import com.amq.bulbulwords.data.Reward
import com.amq.bulbulwords.data.Season
import com.amq.bulbulwords.data.Seasons
import com.amq.bulbulwords.data.Settings
import com.amq.bulbulwords.data.Songs
import com.amq.bulbulwords.data.Sounds
import com.amq.bulbulwords.data.Speaker
import com.amq.bulbulwords.data.Station
import com.amq.bulbulwords.data.WordRepo
import com.amq.bulbulwords.games.Ink
import com.amq.bulbulwords.ui.motion.Bulbul
import com.amq.bulbulwords.ui.motion.Confetti
import com.amq.bulbulwords.ui.motion.Mood
import com.amq.bulbulwords.ui.motion.Motion
import com.amq.bulbulwords.ui.motion.PointingHand
import com.amq.bulbulwords.ui.motion.bouncyClick
import com.amq.bulbulwords.ui.motion.floating
import com.amq.bulbulwords.ui.motion.popIn
import com.amq.bulbulwords.ui.motion.pulse
import com.amq.bulbulwords.ui.motion.rememberClock
import com.amq.bulbulwords.ui.motion.wiggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

enum class WagonId(val title: String, val en: String, val color: Color, val icon: String, val riders: List<String>) {
    LEARN("تعلّم", "Learn", Color(0xFFFF8A3D), "📚", listOf("🦁", "🍎", "🚗")),
    GAMES("ألعاب", "Games", Color(0xFF9B5DE5), "🎮", listOf("🧩", "🎈", "🎯")),
    MUSIC("موسيقى", "Music", Color(0xFF2F80ED), "🎹", listOf("🥁", "🎵", "🎸")),
    DRAW("ارسم", "Draw", Color(0xFFF15BB5), "🎨", listOf("✏️", "🌈", "🖍️")),
    HOME("بيت بلبل", "Bulbul's nest", Color(0xFF2EAD5B), "🪺", listOf("🐦", "🎁", "🗺️")),
    ALBUM("ملصقاتي", "Stickers", Color(0xFFF4B400), "🌟", listOf("🏅", "⭐", "✨")),
    PARENTS("الأهل", "Parents", Color(0xFF7D8597), "🔒", listOf("👨‍👩‍👧")),
}

/** 1 = close up; smaller = the camera is further back on the home screen. */
private const val CAMERA_ZOOM = 0.68f

/** Is it night right now? (or the space world, which is always starry) */
private fun isNight(st: Station): Boolean {
    val h = java.time.LocalTime.now().hour
    return st.id == 7 || h >= 19 || h < 6
}

/** [name] false for the voice: a recorded greeting cannot contain the child's name. */
private fun greeting(name: Boolean = true): String {
    val n = if (name) Settings.childName.ifBlank { null } else null
    val h = java.time.LocalTime.now().hour
    val base = when { h < 12 -> "صباح الخير"; h < 18 -> "مرحبًا"; else -> "مساء الخير" }
    return if (n != null) "$base يا $n!" else "$base!"
}

/**
 * The home screen: Bulbul's train rolling through a living, parallax world. Each wagon is a door to a part of
 * the app. Music plays, wheels spin, smoke puffs; surprises appear (daily gift, balloon, passenger, mystery wagon).
 */
@Composable
fun TrainHome(
    speaker: Speaker,
    onWagon: (WagonId) -> Unit,
    onMystery: () -> Unit,
    onJourney: () -> Unit,
    onGarage: () -> Unit,
) {
    val ver = Engage.version + Progress.version
    val station = remember(ver) { Engage.station() }
    val season = remember { Seasons.current() }
    val night = remember(station) { isNight(station) }
    val scope = rememberCoroutineScope()
    var reward by remember { mutableStateOf<Reward?>(null) }
    var confetti by remember { mutableIntStateOf(0) }
    var bulbulMood by remember { mutableStateOf(Mood.WAVE) }
    var lastTouch by remember { mutableStateOf(System.currentTimeMillis()) }
    var nudge by remember { mutableStateOf<WagonId?>(null) }
    var showHand by remember { mutableStateOf(!Engage.seenTutorial("train")) }
    var arrival by remember { mutableStateOf<Station?>(null) }
    val speed = remember { Animatable(1f) }
    val entrance = remember { Animatable(if (Motion.reduced) 0f else 1f) }

    // Music, greeting and arrival check on open.
    DisposableEffect(Unit) {
        Music.playLoop(Songs.TRAIN)
        onDispose { Music.stop() }
    }
    LaunchedEffect(Unit) {
        Engage.markVisit()
        Sounds.playFx(Engage.whistle(), 0.6f)
        entrance.animateTo(0f, tween(1600))
        delay(200)
        val away = Engage.daysAway
        speaker.sayText(
            when {
                away >= 2 -> "اشتقت لك! هيا نركب القطار"
                season != Season.NONE -> "${season.greeting} ${greeting(name = false)}"
                else -> "${greeting(name = false)} اختر عربة"
            }, Lang.FUSHA,
        )
        delay(1800); bulbulMood = Mood.IDLE
        val unlocked = Engage.unlockedStations() - 1
        if (unlocked > Engage.celebratedStation) {
            Engage.celebratedStation = unlocked
            Engage.currentStation = unlocked
            arrival = Engage.STATIONS[unlocked]
        }
    }
    // Idle nudge after 15 s without a touch.
    LaunchedEffect(lastTouch) {
        delay(15_000)
        nudge = listOf(WagonId.LEARN, WagonId.GAMES, WagonId.MUSIC, WagonId.DRAW).random()
        bulbulMood = Mood.WAVE
        speaker.sayText("هيا نلعب! جرّب ${nudge!!.title}", Lang.FUSHA)
        delay(2500); bulbulMood = Mood.IDLE
    }

    fun open(w: WagonId) {
        lastTouch = System.currentTimeMillis()
        if (showHand) { showHand = false; Engage.markTutorial("train") }
        scope.launch {
            Sounds.playFx(Fx.TOOT, 0.5f)
            speaker.sayText(w.title, Lang.FUSHA)
            speed.animateTo(0f, tween(350))
            onWagon(w)
            speed.snapTo(1f)
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope { while (true) { awaitPointerEvent(); lastTouch = System.currentTimeMillis() } }
        }
    ) {
        val tablet = maxWidth >= 600.dp
        val trainH: Dp = if (tablet) 250.dp else 196.dp
        val fgH: Dp = if (tablet) 100.dp else 70.dp
        val clock = rememberClock(!Motion.reduced)
        val world = clock * 70f * (if (Motion.reduced) 0f else 1f) // px-ish units scaled by density inside

        // The train drives the way the language reads: leftward in Arabic, rightward in English.
        val right = com.amq.bulbulwords.data.I18n.english
        val flip = if (right) Modifier.graphicsLayer { scaleX = -1f } else Modifier
        // Camera zoom: the whole world (scenery, train, flowers) is drawn a little smaller so more of it fits.
        val real = LocalDensity.current
        val zoomed = remember(real) { Density(real.density * CAMERA_ZOOM, real.fontScale) }

        // Background world
        CompositionLocalProvider(LocalDensity provides zoomed) {
            Scene(station, night, season, world * speed.value.coerceAtLeast(0.05f), fgH, Modifier.fillMaxSize().then(flip))
        }

        Column(Modifier.fillMaxSize()) {
            Header(
                night = night, stage = Engage.bulbulStage(), mood = bulbulMood, stars = Engage.wallet(), station = station,
                onBulbul = { bulbulMood = Mood.HAPPY; Sounds.playFx(Fx.BOING); speaker.sayText("تغريد! أنا بلبل", Lang.FUSHA); scope.launch { delay(1500); bulbulMood = Mood.IDLE } },
                onJourney = onJourney, onGarage = onGarage,
            )
            LanguageSwitch(Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(8.dp))
            SunStamps()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                // Sky surprises
                if (Engage.dailyGiftReady()) {
                    Box(Modifier.align(Alignment.Center).offset(x = (-70).dp, y = (-10).dp)) {
                        Text("🎁", fontSize = 64.sp, modifier = Modifier.floating(10f, 1800).wiggle(true, 10f).bouncyClick {
                            Sounds.playFx(Fx.MAGIC); reward = Engage.openDailyGift(); confetti++
                        })
                    }
                }
                if (Engage.balloonReady()) {
                    val bx = remember { Animatable(0f) }
                    LaunchedEffect(Unit) { while (true) { bx.animateTo(1f, tween(9000)); bx.snapTo(0f) } }
                    Box(Modifier.fillMaxSize()) {
                        Text("🎈", fontSize = 58.sp, modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(x = (sin(bx.value * 6.28f) * 90).dp, y = (-bx.value * 260).dp)
                            .bouncyClick { Sounds.playFx(Fx.POP); reward = Engage.popBalloon(); confetti++ })
                    }
                }
                if (Engage.weeklyGiftReady()) {
                    Text("🏆", fontSize = 56.sp, modifier = Modifier.align(Alignment.TopStart).padding(16.dp).pulse().bouncyClick {
                        Sounds.playFx(Fx.TADA); reward = Engage.openWeeklyGift(); confetti++
                    })
                }
                SurprisePassenger(speaker, Modifier.align(Alignment.BottomEnd))
            }
            // The train
            val scroll = rememberScrollState()
            // It rolls in from the side it drives away from.
            val arrive = remember { Animatable(if (Motion.reduced) 0f else 1f) }
            LaunchedEffect(Unit) { if (!Motion.reduced) { delay(300); arrive.animateTo(0f, tween(2600, easing = androidx.compose.animation.core.FastOutSlowInEasing)) } }
            CompositionLocalProvider(LocalLayoutDirection provides if (right) LayoutDirection.Rtl else LayoutDirection.Ltr, LocalDensity provides zoomed) {
                Row(
                    Modifier.fillMaxWidth().height(trainH + 24.dp).graphicsLayer { translationX = arrive.value * size.width * (if (right) -1 else 1) }.horizontalScroll(scroll),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Start,
                ) {
                    Spacer(Modifier.width(16.dp))
                    Locomotive(trainH, clock, season, onClick = {
                        lastTouch = System.currentTimeMillis()
                        Sounds.playFx(Engage.whistle()); bulbulMood = Mood.WAVE
                        scope.launch { delay(1500); bulbulMood = Mood.IDLE }
                    }, mood = bulbulMood)
                    val wagons = WagonId.values().toList()
                    val passengers = remember(ver) { passengersList() }
                    wagons.forEach { w ->
                        Coupler(trainH)
                        Box {
                            Wagon(w, trainH, clock, nudge == w, onClick = { open(w) })
                            if (showHand && w == WagonId.LEARN) PointingHand(Modifier.align(Alignment.Center).offset(y = 30.dp))
                            if (w == WagonId.HOME && Engage.dailyGiftReady()) Text("🎁", fontSize = 30.sp, modifier = Modifier.align(Alignment.TopCenter).offset(y = (-18).dp).wiggle())
                        }
                        if (w == WagonId.MUSIC && !Engage.mysteryDone()) {
                            Coupler(trainH)
                            MysteryWagon(trainH, clock) { lastTouch = System.currentTimeMillis(); onMystery() }
                        }
                    }
                    if (passengers.isNotEmpty()) { Coupler(trainH); PassengerCoach(passengers, trainH, clock) }
                    Spacer(Modifier.width(24.dp))
                }
            }
            if (!Engage.seenTutorial("trainScroll")) {
                LaunchedEffect(scroll.value) { if (scroll.value > 200) Engage.markTutorial("trainScroll") }
            }
            CompositionLocalProvider(LocalDensity provides zoomed) { Box(Modifier.fillMaxWidth().height(fgH)) {
                if (!Engage.seenTutorial("trainScroll")) Text("👈 اسحب القطار لترى كل العربات", Modifier.align(Alignment.Center).zIndex(2f).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.9f)).padding(horizontal = 14.dp, vertical = 6.dp).pulse(0.97f, 1.03f), fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                Foreground(world * speed.value, station, Modifier.fillMaxSize().then(flip))
            } }
        }
        Confetti(confetti)
        reward?.let { r -> RewardDialog(r) { reward = null } }
        arrival?.let { st ->
            LaunchedEffect(st) { Sounds.playFx(Fx.CHEER); confetti++; speaker.sayText("وصلنا إلى ${st.name}!", Lang.FUSHA) }
            RewardDialog(Reward(st.emoji, "وصلنا إلى ${st.name}! عالم جديد")) { arrival = null }
        }
    }
}

private fun passengersList(): List<String> {
    val mastered = WordRepo.of(Category.ANIMALS).filter { Progress.isMastered(it.id) && !it.emoji.startsWith("draw:") }.map { it.emoji }
    return (Engage.passengers().toList() + mastered).distinct().take(8)
}

// ───────────────────────── Header ─────────────────────────

@Composable
private fun Header(night: Boolean, stage: Int, mood: Mood, stars: Int, station: Station, onBulbul: () -> Unit, onJourney: () -> Unit, onGarage: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)).bouncyClick(onClick = onBulbul),
            contentAlignment = Alignment.Center,
        ) { Bulbul(60.dp, mood, stage) }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(greeting(), fontSize = 20.sp, fontWeight = FontWeight.Black, color = if (night) Color.White else Ink, maxLines = 1, style = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color(0x66000000), Offset(0f, 3f), 6f)))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "📍 ${station.name}",
                    Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.8f)).bouncyClick(onClick = onJourney)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "🛠️",
                    Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.8f)).bouncyClick(onClick = onGarage)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    fontSize = 13.sp,
                )
            }
        }
        Text(
            "⭐ $stars",
            Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFFE08A)).padding(horizontal = 12.dp, vertical = 6.dp),
            fontSize = 18.sp, fontWeight = FontWeight.Black, color = Ink,
        )
        Spacer(Modifier.width(6.dp))
        SoundToggles()
    }
}

/** The app's only language switch: it changes the words and voices on every screen. */
@Composable
private fun LanguageSwitch(modifier: Modifier = Modifier) {
    Row(
        modifier.padding(top = 4.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.9f)).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🌐", Modifier.padding(horizontal = 8.dp), fontSize = 20.sp)
        Lang.values().forEach { l ->
            val on = Settings.lang == l
            Text(
                l.label,
                Modifier.clip(RoundedCornerShape(50)).background(if (on) Color(0xFF4361EE) else Color.Transparent)
                    .clickable { if (!on) { Settings.lang = l; Settings.save(); Sounds.playFx(Fx.POP) } }
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                fontSize = 16.sp, fontWeight = FontWeight.Black, color = if (on) Color.White else Ink,
            )
        }
    }
}

/** Music and sound-effect switches, shown on every main screen. */
@Composable
fun SoundToggles(musicSong: com.amq.bulbulwords.data.Song? = Songs.TRAIN) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            if (Settings.musicOn) "🎵" else "🔇",
            Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)).clickable {
                Settings.musicOn = !Settings.musicOn; Settings.save()
                if (Settings.musicOn) musicSong?.let { Music.playLoop(it) } else Music.stop()
            }.padding(top = 6.dp),
            fontSize = 20.sp, textAlign = TextAlign.Center,
        )
        Text(
            if (Settings.sfxOn) "🔊" else "🔈",
            Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)).clickable {
                Settings.sfxOn = !Settings.sfxOn; Settings.save()
            }.padding(top = 6.dp),
            fontSize = 20.sp, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SunStamps() {
    val stamps = Engage.weekStamps()
    val goal = Settings.dailyGoal.coerceAtLeast(1)
    val today = Progress.version.let { Progress.today() }
    Row(
        Modifier.padding(horizontal = 12.dp).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.7f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        stamps.forEach { Text(if (it) "☀️" else "⚪", fontSize = 15.sp, modifier = Modifier.padding(horizontal = 1.dp)) }
        Spacer(Modifier.width(10.dp))
        val frac = (today.toFloat() / goal).coerceIn(0f, 1f)
        Box(Modifier.width(90.dp).height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(0x22000000))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(frac).background(Brush.horizontalGradient(listOf(Color(0xFFFFCA3A), Color(0xFFFF8A3D)))))
        }
        Spacer(Modifier.width(6.dp))
        Text(if (frac >= 1f) "🎉" else "🎯", fontSize = 15.sp)
    }
}

// ───────────────────────── Scene ─────────────────────────

private class EmojiCache(val measurer: androidx.compose.ui.text.TextMeasurer) {
    private val map = HashMap<String, TextLayoutResult>()
    fun get(e: String, sp: Int): TextLayoutResult = map.getOrPut("$e$sp") { measurer.measure(e, TextStyle(fontSize = sp.sp)) }
}

@Composable
private fun rememberEmoji(): EmojiCache { val m = rememberTextMeasurer(); return remember(m) { EmojiCache(m) } }

@Composable
private fun Scene(st: Station, night: Boolean, season: Season, world: Float, fgH: Dp, modifier: Modifier) {
    val em = rememberEmoji()
    val t = rememberClock(!Motion.reduced)
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val d = density
        val railY = h - fgH.toPx()
        // 1. Sky
        val sky = if (night) listOf(Color(0xFF0B1340), Color(0xFF283A8A)) else st.sky
        drawRect(Brush.verticalGradient(sky, endY = railY))
        if (night) {
            val r = java.util.Random(7)
            repeat(50) {
                val x = r.nextFloat() * w; val y = r.nextFloat() * railY * 0.7f
                val tw = 0.4f + 0.6f * abs(sin(t * (1 + r.nextFloat() * 2) + it))
                drawCircle(Color.White.copy(alpha = tw), (1f + r.nextFloat() * 2f) * d, Offset(x, y))
            }
        }
        // 2. Sun / moon (smiles and turns slowly)
        val sc = Offset(w * 0.2f, railY * 0.36f)
        if (night) {
            drawCircle(Color(0xFFFFF4C2), 34 * d, sc)
            drawCircle(sky[0], 30 * d, sc + Offset(14 * d, -8 * d))
            if (season == Season.RAMADAN) { val l = em.get("🏮", 28); drawText(l, topLeft = Offset(w * 0.75f, railY * 0.08f + sin(t * 2) * 6 * d)) }
        } else {
            rotate(t * 12f, sc) {
                repeat(12) { i ->
                    val a = i * 30.0 * Math.PI / 180
                    drawLine(Color(0xFFFFD23F), sc + Offset((cos(a) * 46 * d).toFloat(), (sin(a) * 46 * d).toFloat()), sc + Offset((cos(a) * 62 * d).toFloat(), (sin(a) * 62 * d).toFloat()), 6 * d, StrokeCap.Round)
                }
            }
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF176), Color(0xFFFFC107)), sc, 40 * d), 38 * d, sc)
            drawCircle(Color(0xFF5D4037), 4 * d, sc + Offset(-12 * d, -6 * d)); drawCircle(Color(0xFF5D4037), 4 * d, sc + Offset(12 * d, -6 * d))
            drawArc(Color(0xFF5D4037), 20f, 140f, false, sc + Offset(-15 * d, -8 * d), Size(30 * d, 24 * d), style = Stroke(3.5f * d, cap = StrokeCap.Round))
            drawCircle(Color(0xFFFF8A80).copy(alpha = 0.6f), 5 * d, sc + Offset(-22 * d, 6 * d)); drawCircle(Color(0xFFFF8A80).copy(alpha = 0.6f), 5 * d, sc + Offset(22 * d, 6 * d))
        }
        // 3. Clouds (slow)
        val cloudCol = if (night) Color(0x55FFFFFF) else Color.White.copy(alpha = 0.92f)
        repeat(5) { i ->
            val span = w + 240 * d
            val x = ((i * span / 5 + world * 0.2f * d) % span) - 120 * d
            val y = railY * (0.12f + 0.09f * (i % 3)) + sin(t * 0.6f + i) * 4 * d
            val s = (0.7f + 0.15f * (i % 3)) * d
            drawCircle(cloudCol, 26 * s, Offset(x, y)); drawCircle(cloudCol, 34 * s, Offset(x + 30 * s, y - 10 * s))
            drawCircle(cloudCol, 24 * s, Offset(x + 62 * s, y)); drawRoundRect(cloudCol, Offset(x - 10 * s, y), Size(80 * s, 24 * s), CornerRadius(12 * s))
        }
        if (!night) repeat(3) { k ->
            val bx = ((t * (38 + k * 9) * d + k * w / 3) % (w + 80 * d)) - 40 * d
            val by = railY * (0.42f + 0.08f * k) + sin(t * 2f + k) * 10 * d
            val l = em.get("🕊️", 22 + k * 4)
            drawText(l, topLeft = Offset(w - bx, by))
        } else {
            val ph = (t / 6f) % 1f
            if (ph < 0.25f) { val p = ph / 0.25f; val s0 = Offset(w * (0.9f - p * 0.6f), railY * (0.15f + p * 0.2f)); drawLine(Brush.linearGradient(listOf(Color.Transparent, Color.White), s0 + Offset(60 * d, -20 * d), s0), s0 + Offset(60 * d, -20 * d), s0, 3 * d, StrokeCap.Round) }
        }
        // 4. Hills (two layers)
        fun hills(base: Float, amp: Float, len: Float, speed: Float, col: Color) {
            val p = Path(); p.moveTo(0f, railY)
            var x = 0f
            val off = world * speed * d
            while (x <= w + 10) { p.lineTo(x, base - amp * (0.5f + 0.5f * sin((x - off) / len))); x += 8f }
            p.lineTo(w, railY); p.close(); drawPath(p, col)
        }
        val g = st.ground
        val hill1 = if (st.id == 2) Color(0xFF2E86DE) else if (night) lerp(g, Color(0xFF0B1340), 0.55f) else lerp(g, Color.White, 0.35f)
        val hill2 = if (st.id == 2) Color(0xFF54A0FF) else if (night) lerp(g, Color(0xFF0B1340), 0.35f) else g
        if (st.id == 6) { // snowy peaks
            repeat(4) { i ->
                val span = w + 300 * d
                val x = ((i * span / 4 + world * 0.3f * d) % span) - 150 * d
                val m = Path().apply { moveTo(x - 110 * d, railY - 40 * d); lineTo(x, railY - 220 * d); lineTo(x + 110 * d, railY - 40 * d); close() }
                drawPath(m, Color(0xFF9DB4D6))
                val cap = Path().apply { moveTo(x - 38 * d, railY - 145 * d); lineTo(x, railY - 220 * d); lineTo(x + 38 * d, railY - 145 * d); close() }
                drawPath(cap, Color.White)
            }
        }
        hills(railY - 110 * d, 60 * d, 140 * d, 0.4f, hill1)
        run {
            val ty = railY - 100 * d
            val span = w + 400 * d
            val x0 = ((t * 55 * d) % span) - 300 * d
            val cols = listOf(Color(0xFFE63946), Color(0xFFFFB703), Color(0xFF2EC4B6), Color(0xFF9B5DE5), Color(0xFFFF7EB6))
            cols.forEachIndexed { i, c ->
                val x = x0 - i * 46 * d
                drawRoundRect(c, Offset(x, ty - 26 * d), Size(40 * d, 24 * d), CornerRadius(6 * d))
                if (i == 0) { drawRect(Color(0xFF3D3D4E), Offset(x + 26 * d, ty - 40 * d), Size(8 * d, 14 * d)); val ph = (t * 1.5f) % 1f; drawCircle(Color.White.copy(alpha = (1 - ph) * 0.8f), (4 + ph * 8) * d, Offset(x + 30 * d - ph * 30 * d, ty - 44 * d - ph * 20 * d)) }
                else drawRoundRect(Color.White.copy(alpha = 0.8f), Offset(x + 8 * d, ty - 22 * d), Size(24 * d, 10 * d), CornerRadius(3 * d))
                drawCircle(Color(0xFF2D2D3A), 5 * d, Offset(x + 10 * d, ty)); drawCircle(Color(0xFF2D2D3A), 5 * d, Offset(x + 30 * d, ty))
            }
        }
        hills(railY - 40 * d, 40 * d, 90 * d, 0.6f, hill2)
        // 5. Props near the track
        val props = st.props
        val gap = 120 * d
        val n = (w / gap).toInt() + 3
        val shift = (world * 0.75f * d) % gap
        for (i in -1 until n) {
            val idx = floor((i * gap + world * 0.75f * d) / gap).toInt()
            val e = props[((idx % props.size) + props.size) % props.size]
            val l = em.get(e, if (idx % 2 == 0) 38 else 30)
            val x = i * gap - shift + (if (idx % 2 == 0) 0f else 50 * d)
            drawText(l, topLeft = Offset(w - x - l.size.width, railY - l.size.height - 18 * d - (if (idx % 2 == 0) 22 * d else 0f)))
        }
        // 6. Rails with moving sleepers
        drawRect(if (st.id == 2) Color(0xFF8D6E63) else Color(0xFFB08968), Offset(0f, railY - 6 * d), Size(w, 14 * d))
        val sl = 26 * d
        var sx = -((world * d) % sl)
        while (sx < w) { drawRect(Color(0xFF6D4C41), Offset(w - sx - 12 * d, railY - 8 * d), Size(12 * d, 18 * d)); sx += sl }
        drawLine(Color(0xFF8E9AAF), Offset(0f, railY - 6 * d), Offset(w, railY - 6 * d), 5 * d)
        drawLine(Color(0xFF5C677D), Offset(0f, railY + 2 * d), Offset(w, railY + 2 * d), 3 * d)
        // 7. Ground below rails
        drawRect(Brush.verticalGradient(listOf(g, lerp(g, Color.Black, 0.15f)), startY = railY + 8 * d), Offset(0f, railY + 8 * d), Size(w, h - railY))
        // Season overlay: snow
        if (season == Season.WINTER || st.id == 6) {
            val r = java.util.Random(3)
            repeat(60) {
                val x0 = r.nextFloat() * w; val sp = 20 + r.nextFloat() * 40
                val y = ((r.nextFloat() * h + t * sp * d) % h)
                drawCircle(Color.White.copy(alpha = 0.9f), (2 + r.nextFloat() * 3) * d, Offset(x0 + sin(t + it) * 10 * d, y))
            }
        }
    }
}

private fun lerp(a: Color, b: Color, f: Float) = Color(a.red + (b.red - a.red) * f, a.green + (b.green - a.green) * f, a.blue + (b.blue - a.blue) * f, 1f)

@Composable
private fun Foreground(world: Float, st: Station, modifier: Modifier) {
    val em = rememberEmoji()
    val t = rememberClock(!Motion.reduced)
    Canvas(modifier) {
        val w = size.width; val d = density
        val items = if (st.id == 2) listOf("🐚", "🦀", "🌊", "🐠") else if (st.id == 7) listOf("✨", "⭐", "🌟", "💫") else if (st.id == 6) listOf("❄️", "⛄", "🌲", "❄️") else listOf("🌷", "🌼", "🍄", "🌸", "🌻", "🌿")
        val gap = 70 * d
        val n = (w / gap).toInt() + 3
        val shift = (world * 1.3f * d) % gap
        for (i in -1 until n) {
            val idx = floor((i * gap + world * 1.3f * d) / gap).toInt()
            val e = items[((idx % items.size) + items.size) % items.size]
            val l = em.get(e, 24)
            drawText(l, topLeft = Offset(w - (i * gap - shift) - l.size.width, size.height * (if (idx % 2 == 0) 0.25f else 0.55f)))
        }
        // butterflies
        repeat(2) { k ->
            val x = ((t * 40 * d + k * w / 2) % (w + 60 * d)) - 30 * d
            val y = size.height * 0.2f + sin(t * 3 + k) * 12 * d
            val l = em.get("🦋", 22)
            drawText(l, topLeft = Offset(x, y))
        }
    }
}

// ───────────────────────── Train parts ─────────────────────────

@Composable
private fun Coupler(h: Dp) {
    Box(Modifier.width(14.dp).height(h), contentAlignment = Alignment.BottomCenter) {
        Box(Modifier.padding(bottom = 34.dp).width(14.dp).height(8.dp).background(Color(0xFF3D3D4E)))
    }
}

private fun DrawScope.wheel(c: Offset, r: Float, angle: Float) {
    drawCircle(Color(0xFF2D2D3A), r, c)
    drawCircle(Color(0xFFB0B7C3), r * 0.78f, c)
    drawCircle(Color(0xFF2D2D3A), r * 0.2f, c)
    rotate(angle, c) {
        repeat(4) { i ->
            val a = i * Math.PI / 4
            drawLine(Color(0xFF2D2D3A), c + Offset((cos(a) * r * 0.75f).toFloat(), (sin(a) * r * 0.75f).toFloat()), c - Offset((cos(a) * r * 0.75f).toFloat(), (sin(a) * r * 0.75f).toFloat()), r * 0.12f)
        }
    }
}

@Composable
private fun Wagon(w: WagonId, h: Dp, clock: Float, nudged: Boolean, onClick: () -> Unit) {
    val width = h * 1.12f
    val decos = Engage.decos()
    val locked = w == WagonId.PARENTS
    val bob = if (Motion.reduced) 0f else sin(clock * 9f + w.ordinal) * 1.6f
    Box(
        Modifier.width(width).height(h).wiggle(nudged, 4f).bouncyClick(sound = false, onClick = onClick),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val W = size.width; val H = size.height; val d = density
            val bodyTop = H * 0.16f; val bodyBottom = H - 34 * d
            val y0 = bob * d
            // shadow
            drawOval(Color(0x33000000), Offset(W * 0.08f, H - 12 * d), Size(W * 0.84f, 10 * d))
            // body
            drawRoundRect(
                Brush.verticalGradient(listOf(lerp(w.color, Color.White, 0.18f), w.color, lerp(w.color, Color.Black, 0.15f)), startY = bodyTop, endY = bodyBottom),
                Offset(4 * d, bodyTop + y0), Size(W - 8 * d, bodyBottom - bodyTop), CornerRadius(22 * d),
            )
            // stripe
            drawRect(Color.White.copy(alpha = 0.35f), Offset(4 * d, bodyBottom - 30 * d + y0), Size(W - 8 * d, 6 * d))
            // roof
            drawRoundRect(lerp(w.color, Color.Black, 0.3f), Offset(-2 * d, bodyTop - 14 * d + y0), Size(W + 4 * d, 22 * d), CornerRadius(12 * d))
            // windows
            val winW = (W - 8 * d) * 0.36f; val winH = (bodyBottom - bodyTop) * 0.42f
            val night = java.time.LocalTime.now().hour.let { it >= 19 || it < 6 }
            listOf(0.1f, 0.54f).forEach { fx ->
                drawRoundRect(if (night) Color(0xFFFFF3B0) else Color(0xFFDDF4FF), Offset(4 * d + (W - 8 * d) * fx, bodyTop + 14 * d + y0), Size(winW, winH), CornerRadius(14 * d))
                drawRoundRect(Color.White, Offset(4 * d + (W - 8 * d) * fx, bodyTop + 14 * d + y0), Size(winW, winH), CornerRadius(14 * d), style = Stroke(4 * d))
            }
            // undercarriage + wheels
            drawRect(Color(0xFF3D3D4E), Offset(18 * d, bodyBottom - 4 * d), Size(W - 36 * d, 10 * d))
            val ang = clock * 360f * (if (com.amq.bulbulwords.data.I18n.english) 1 else -1)
            wheel(Offset(W * 0.25f, H - 22 * d), 18 * d, ang)
            wheel(Offset(W * 0.75f, H - 22 * d), 18 * d, ang)
        }
        // window riders
        val riders = w.riders
        Row(
            Modifier.fillMaxWidth().padding(top = h * 0.16f + 18.dp + bob.dp, start = 10.dp, end = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            listOf(riders.getOrElse(0) { "" }, riders.getOrElse(1) { riders[0] }).forEachIndexed { i, e ->
                Text(e, fontSize = (h.value * 0.17f).sp, modifier = if (locked) Modifier else Modifier.floating(5f, 1300 + i * 300, i * 120))
            }
        }
        // label
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp + (-bob).dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${w.icon} ${if (Settings.lang == Lang.EN) w.en else w.title}",
                Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.92f)).padding(horizontal = 12.dp, vertical = 3.dp),
                fontSize = (h.value * 0.1f).sp, fontWeight = FontWeight.Black, color = Ink, maxLines = 1,
            )
        }
        // decorations on the roof
        if (decos.isNotEmpty() && !locked) {
            val icons = decos.mapNotNull { id -> Engage.SHOP.firstOrNull { it.id == id }?.emoji }
            Row(Modifier.align(Alignment.TopCenter).offset(y = (h.value * 0.16f - 26).dp + bob.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                (0 until 5).forEach { i -> Text(icons[i % icons.size], fontSize = 16.sp) }
            }
        }
        if (Seasons.current() == Season.RAMADAN && !locked) Text("🏮", fontSize = 22.sp, modifier = Modifier.align(Alignment.TopStart).offset(x = 10.dp, y = (h.value * 0.16f - 6).dp).wiggle(true, 12f, 1600))
        if (Seasons.current() == Season.EID && !locked) Text("🎈", fontSize = 26.sp, modifier = Modifier.align(Alignment.TopEnd).offset(y = (-6).dp).floating(6f))
    }
}

@Composable
private fun MysteryWagon(h: Dp, clock: Float, onClick: () -> Unit) {
    val width = h * 0.9f
    Box(Modifier.width(width).height(h).bouncyClick(onClick = onClick)) {
        Canvas(Modifier.fillMaxSize()) {
            val W = size.width; val H = size.height; val d = density
            val top = H * 0.2f; val bottom = H - 34 * d
            val hue = (clock * 60) % 360
            drawRoundRect(
                Brush.linearGradient(listOf(Color.hsv(hue, 0.6f, 0.95f), Color.hsv((hue + 120) % 360, 0.6f, 0.95f), Color.hsv((hue + 240) % 360, 0.6f, 0.95f))),
                Offset(4 * d, top), Size(W - 8 * d, bottom - top), CornerRadius(20 * d),
            )
            drawRect(Color(0xFF3D3D4E), Offset(16 * d, bottom - 4 * d), Size(W - 32 * d, 10 * d))
            wheel(Offset(W * 0.27f, H - 22 * d), 17 * d, clock * 360f * (if (com.amq.bulbulwords.data.I18n.english) 1 else -1))
            wheel(Offset(W * 0.73f, H - 22 * d), 17 * d, clock * 360f * (if (com.amq.bulbulwords.data.I18n.english) 1 else -1))
        }
        Text("❓", fontSize = (h.value * 0.3f).sp, modifier = Modifier.align(Alignment.Center).offset(y = (-10).dp).pulse().wiggle(true, 10f))
        Text("×2 ⭐", fontSize = 13.sp, fontWeight = FontWeight.Black, color = Ink,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 42.dp).clip(RoundedCornerShape(50)).background(Color.White).padding(horizontal = 8.dp, vertical = 2.dp))
    }
}

@Composable
private fun PassengerCoach(riders: List<String>, h: Dp, clock: Float) {
    val width = h * 1.0f
    Box(Modifier.width(width).height(h)) {
        Canvas(Modifier.fillMaxSize()) {
            val W = size.width; val H = size.height; val d = density
            val top = H * 0.36f; val bottom = H - 34 * d
            drawRoundRect(Color(0xFFFFD166), Offset(4 * d, top), Size(W - 8 * d, bottom - top), CornerRadius(16 * d))
            drawRect(Color(0xFF3D3D4E), Offset(16 * d, bottom - 4 * d), Size(W - 32 * d, 10 * d))
            wheel(Offset(W * 0.27f, H - 22 * d), 17 * d, clock * 360f * (if (com.amq.bulbulwords.data.I18n.english) 1 else -1))
            wheel(Offset(W * 0.73f, H - 22 * d), 17 * d, clock * 360f * (if (com.amq.bulbulwords.data.I18n.english) 1 else -1))
        }
        Row(Modifier.align(Alignment.Center).offset(y = (-4).dp), horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
            riders.take(4).forEachIndexed { i, e -> Text(e, fontSize = (h.value * 0.15f).sp, modifier = Modifier.floating(6f, 900 + i * 170, i * 80)) }
        }
    }
}

@Composable
internal fun Locomotive(h: Dp, clock: Float, season: Season, onClick: () -> Unit, mood: Mood) {
    val width = h * 1.3f
    val color = Engage.trainColor()
    val model = Engage.trainModel()
    val rainbow = Engage.selected(com.amq.bulbulwords.data.ItemKind.COLOR) == "c_rainbow"
    // Drawn facing right; mirrored in Arabic so the train drives right-to-left like the text.
    // Fixed LTR inside so the driver sits in the cab whatever the screen direction.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Box(Modifier.width(width).height(h).graphicsLayer { scaleX = if (com.amq.bulbulwords.data.I18n.english) 1f else -1f }.bouncyClick(sound = false, onClick = onClick)) {
        Canvas(Modifier.fillMaxSize()) {
            val W = size.width; val H = size.height; val d = density
            val bottom = H - 34 * d
            val bob = if (Motion.reduced) 0f else sin(clock * 9f) * 1.6f * d
            val body: Brush = if (rainbow) Brush.horizontalGradient(Motion.Party) else Brush.verticalGradient(listOf(lerp(color, Color.White, 0.2f), color, lerp(color, Color.Black, 0.2f)))
            drawOval(Color(0x33000000), Offset(W * 0.05f, H - 12 * d), Size(W * 0.9f, 10 * d))
            when (model) {
                "m_fast" -> {
                    val p = Path().apply {
                        moveTo(6 * d, H * 0.3f + bob); lineTo(W * 0.55f, H * 0.3f + bob)
                        cubicTo(W * 0.9f, H * 0.3f + bob, W, bottom - 30 * d + bob, W - 4 * d, bottom + bob)
                        lineTo(6 * d, bottom + bob); close()
                    }
                    drawPath(p, body)
                    drawRoundRect(Color(0xFFDDF4FF), Offset(W * 0.58f, H * 0.36f + bob), Size(W * 0.2f, H * 0.18f), CornerRadius(12 * d))
                    drawRect(Color.White.copy(alpha = 0.5f), Offset(6 * d, bottom - 26 * d + bob), Size(W * 0.9f, 6 * d))
                }
                else -> {
                    // cab
                    drawRoundRect(body, Offset(6 * d, H * 0.12f + bob), Size(W * 0.4f, bottom - H * 0.12f), CornerRadius(14 * d))
                    drawRoundRect(lerp(color, Color.Black, 0.35f), Offset(0f, H * 0.08f + bob), Size(W * 0.46f, 18 * d), CornerRadius(9 * d))
                    // boiler
                    drawRoundRect(body, Offset(W * 0.36f, H * 0.42f + bob), Size(W * 0.56f, bottom - H * 0.42f), CornerRadius(30 * d))
                    if (model == "m_candy") repeat(5) { i -> drawRect(Color.White.copy(alpha = 0.6f), Offset(W * (0.42f + i * 0.1f), H * 0.42f + bob), Size(10 * d, bottom - H * 0.42f)) }
                    // boiler front
                    drawCircle(lerp(color, Color.Black, 0.3f), (bottom - H * 0.42f) * 0.42f, Offset(W * 0.9f, (H * 0.42f + bottom) / 2 + bob))
                    drawCircle(Color(0xFFFFF176), 9 * d, Offset(W * 0.93f, (H * 0.42f + bottom) / 2 + bob))
                    // chimney
                    if (model == "m_candy") {
                        drawLine(Color.White, Offset(W * 0.7f, H * 0.42f + bob), Offset(W * 0.7f, H * 0.2f + bob), 6 * d)
                        drawCircle(Brush.sweepGradient(listOf(Color(0xFFFF4FA3), Color.White, Color(0xFFFF4FA3)), Offset(W * 0.7f, H * 0.17f + bob)), 18 * d, Offset(W * 0.7f, H * 0.17f + bob))
                    } else if (model == "m_space") {
                        val fin = Path().apply { moveTo(W * 0.4f, H * 0.42f + bob); lineTo(W * 0.3f, H * 0.2f + bob); lineTo(W * 0.5f, H * 0.42f + bob); close() }
                        drawPath(fin, Color(0xFFE63946))
                        drawRoundRect(Color(0xFFB0B7C3), Offset(W * 0.64f, H * 0.24f + bob), Size(W * 0.12f, H * 0.2f), CornerRadius(8 * d))
                    } else {
                        val ch = Path().apply {
                            moveTo(W * 0.64f, H * 0.42f + bob); lineTo(W * 0.66f, H * 0.24f + bob); lineTo(W * 0.6f, H * 0.17f + bob)
                            lineTo(W * 0.8f, H * 0.17f + bob); lineTo(W * 0.74f, H * 0.24f + bob); lineTo(W * 0.76f, H * 0.42f + bob); close()
                        }
                        drawPath(ch, Color(0xFF3D3D4E))
                    }
                    // cab window
                    drawRoundRect(Color(0xFFDDF4FF), Offset(W * 0.07f, H * 0.22f + bob), Size(W * 0.28f, H * 0.3f), CornerRadius(12 * d))
                    // cow-catcher
                    val cc = Path().apply { moveTo(W * 0.86f, bottom + bob); lineTo(W, bottom + 18 * d); lineTo(W * 0.86f, bottom + 18 * d); close() }
                    drawPath(cc, Color(0xFF3D3D4E))
                }
            }
            drawRect(Color(0xFF3D3D4E), Offset(12 * d, bottom - 4 * d), Size(W * 0.84f, 10 * d))
            // smoke (or flames for the space train)
            if (!Motion.reduced && model != "m_fast") {
                repeat(5) { i ->
                    val ph = ((clock * 0.9f + i / 5f) % 1f)
                    val origin = Offset(W * 0.7f, H * 0.15f)
                    val c = origin + Offset(-ph * W * 0.7f, -ph * H * 0.35f)
                    if (model == "m_space") drawCircle(listOf(Color(0xFFFFCA3A), Color(0xFFFF7F11), Color(0xFFE63946))[i % 3].copy(alpha = 1 - ph), (6 + ph * 10) * d, Offset(W * 0.05f - ph * 40 * d, bottom - 30 * d + sin(clock * 20 + i) * 4 * d))
                    else drawCircle(Color.White.copy(alpha = (1 - ph) * 0.85f), (10 + ph * 22) * d, c)
                }
            }
            // wheels: two big, one small, with a connecting rod
            val ang = clock * 360f
            val r1 = 24 * d
            val c1 = Offset(W * 0.2f, H - 26 * d); val c2 = Offset(W * 0.5f, H - 26 * d); val c3 = Offset(W * 0.8f, H - 18 * d)
            wheel(c1, r1, ang); wheel(c2, r1, ang); wheel(c3, 16 * d, ang * 1.5f)
            val rad = Math.toRadians(ang.toDouble())
            val o = Offset((cos(rad) * r1 * 0.55f).toFloat(), (sin(rad) * r1 * 0.55f).toFloat())
            drawLine(Color(0xFFE0E0E0), c1 + o, c2 + o, 5 * d, StrokeCap.Round)
        }
        // Bulbul the driver in the cab window
        if (model != "m_fast") {
            Box(Modifier.offset(x = width * 0.06f, y = h * 0.19f)) { Bulbul(width * 0.32f, mood, Engage.bulbulStage(), hat = if (season == Season.WINTER) "wool" else if (season == Season.BIRTHDAY || season == Season.EID) "party" else null) }
        } else {
            Box(Modifier.offset(x = width * 0.58f, y = h * 0.28f)) { Bulbul(width * 0.22f, mood, Engage.bulbulStage()) }
        }
        if (season == Season.BIRTHDAY) Text("🎂", fontSize = 30.sp, modifier = Modifier.align(Alignment.TopEnd).offset(x = (-20).dp, y = (h.value * 0.25f).dp))
    }
}
}

// ───────────────────────── Surprises ─────────────────────────

@Composable
private fun SurprisePassenger(speaker: Speaker, modifier: Modifier) {
    var who by remember { mutableStateOf<com.amq.bulbulwords.data.Word?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            delay((25_000L..45_000L).random())
            who = WordRepo.of(Category.ANIMALS).filter { !it.emoji.startsWith("draw:") }.randomOrNull()
            delay(9000)
            who = null
        }
    }
    val w = who ?: return
    Column(modifier.padding(end = 18.dp, bottom = 6.dp).popIn(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("👋", fontSize = 20.sp, modifier = Modifier.wiggle(true, 20f, 500))
        Text(w.emoji, fontSize = 54.sp, modifier = Modifier.floating(4f, 700).bouncyClick {
            Sounds.playFx(Fx.MAGIC)
            speaker.say(w)
            Engage.addPassenger(w.emoji)
            who = null
        })
    }
}

@Composable
fun RewardDialog(r: Reward, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.clip(RoundedCornerShape(32.dp)).background(Brush.verticalGradient(listOf(Color(0xFFFFF4D6), Color.White))).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(r.emoji, fontSize = 110.sp, modifier = Modifier.popIn().wiggle(true, 6f))
            Spacer(Modifier.height(8.dp))
            Text(r.text, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            Text(
                "رائع! 🎉",
                Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Color(0xFF2EC4B6)).bouncyClick(onClick = onDismiss).padding(vertical = 14.dp),
                color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
            )
        }
    }
}
