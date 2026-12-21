package com.amq.bulbulwords.ui.music

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.amq.bulbulwords.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.Fx
import com.amq.bulbulwords.data.Inst
import com.amq.bulbulwords.data.Lang
import com.amq.bulbulwords.data.Music
import com.amq.bulbulwords.data.Song
import com.amq.bulbulwords.data.Songs
import com.amq.bulbulwords.data.Sounds
import com.amq.bulbulwords.data.Synth
import com.amq.bulbulwords.games.Ink
import com.amq.bulbulwords.ui.ActCtx
import com.amq.bulbulwords.ui.ActDef
import com.amq.bulbulwords.ui.ActFrame
import com.amq.bulbulwords.ui.motion.Confetti
import com.amq.bulbulwords.ui.motion.StarBurst
import com.amq.bulbulwords.ui.motion.bouncyClick
import com.amq.bulbulwords.ui.motion.floating
import com.amq.bulbulwords.ui.motion.hop
import com.amq.bulbulwords.ui.motion.popIn
import com.amq.bulbulwords.ui.motion.pulse
import com.amq.bulbulwords.ui.motion.rememberClock
import com.amq.bulbulwords.ui.motion.wiggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

private val PIANO_NOTES = intArrayOf(60, 62, 64, 65, 67, 69, 71, 72)
/** Key index on our 8-key piano for a MIDI note (nearest white key, octave-folded). */
private fun keyOf(midi: Int): Int {
    var m = midi
    while (m < 60) m += 12
    while (m > 72) m -= 12
    val i = PIANO_NOTES.indexOfFirst { it >= m }
    return if (i < 0) 7 else i
}

fun songActs(): List<ActDef> = listOf(
    ActDef("listen", "استمع للأغنية", "🎧", Color(0xFF2F80ED)) { SongPicker(it, "🎧 استمع للأغنية") { s, c -> ListenSong(c, s) } },
    ActDef("playalong", "اعزف معي", "🎶", Color(0xFFF15BB5)) { SongPicker(it, "🎶 اعزف معي") { s, c -> PlayAlong(c, s) } },
    ActDef("simon", "كرّر اللحن", "🔁", Color(0xFF8AC926)) { RepeatMelody(it) },
    ActDef("rhythms", "الإيقاعات", "🎚️", Color(0xFFFF924C)) { RhythmsAct(it, genre = false) },
    ActDef("genre", "نوع الموسيقى", "🎼", Color(0xFF9B5DE5)) { RhythmsAct(it, genre = true) },
    ActDef("stage", "مسرح الحفلة", "🎭", Color(0xFFE63946)) { ConcertStage(it) },
    ActDef("bedroom", "غرف النوم", "🌙", Color(0xFF4267AC)) { Bedrooms(it) },
)

fun soundActs(): List<ActDef> = listOf(
    ActDef("dj", "لوحة DJ", "🎧", Color(0xFF6A4C93)) { DjBoard(it) },
    ActDef("fx1", "مؤثرات 1", "💥", Color(0xFFFF595E)) { FxBoard(it, 0) },
    ActDef("fx2", "مؤثرات 2", "⚡", Color(0xFF1982C4)) { FxBoard(it, 1) },
    ActDef("fx3", "مؤثرات 3", "🌀", Color(0xFF2EAD5B)) { FxBoard(it, 2) },
    ActDef("mixed", "أصوات منوعة", "🤖", Color(0xFFFF924C)) { MixedBoard(it) },
)

// ───────────────────────── Songs ─────────────────────────

@Composable
private fun SongPicker(ctx: ActCtx, title: String, content: @Composable (Song, ActCtx) -> Unit) {
    var song by remember { mutableStateOf<Song?>(null) }
    val s = song
    if (s != null) {
        content(s, ActCtx(ctx.speaker, ctx.accent, { song = null; Music.stop() }))
        androidx.activity.compose.BackHandler { song = null; Music.stop() }
        return
    }
    ActFrame(ctx, title) {
        LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(Songs.LIST) { i, x ->
                com.amq.bulbulwords.ui.MenuCard(com.amq.bulbulwords.ui.MenuItem(x.emoji, x.title, KeyColors[i % KeyColors.size]) { song = x }, i)
            }
        }
    }
}

@Composable
private fun ListenSong(ctx: ActCtx, song: Song) {
    var cur by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    var inst by remember { mutableStateOf(song.inst) }
    var stop by remember { mutableStateOf<() -> Unit>({}) }
    var confetti by remember { mutableIntStateOf(0) }
    fun start() { playing = true; stop = Music.playOnce(song, inst, onNote = { cur = keyOf(song.notes[it].first) }, onDone = { playing = false; cur = -1; confetti++ }) }
    LaunchedEffect(Unit) { delay(400); start() }
    DisposableEffect(Unit) { onDispose { stop() } }
    ActFrame(ctx, "${song.emoji} ${song.title}") {
        Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(song.emoji, fontSize = 90.sp, modifier = Modifier.hop(cur, 16f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Inst.PIANO to "🎹", Inst.XYLO to "🌈", Inst.MUSICBOX to "🎁", Inst.FLUTE to "🪈", Inst.MEOW to "🐱").forEach { (i, e) ->
                    Text(e, Modifier.size(52.dp).clip(CircleShape).background(if (inst == i) Color(0xFFFFD166) else Color.White).bouncyClick { inst = i; stop(); start() }.padding(top = 8.dp), fontSize = 26.sp, textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(if (playing) "⏸️ إيقاف" else "▶️ اعزف مرة أخرى", Modifier.clip(RoundedCornerShape(50)).background(ctx.accent).bouncyClick { if (playing) { stop(); playing = false; cur = -1 } else start() }.padding(horizontal = 28.dp, vertical = 10.dp), color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF3B2F63)).padding(10.dp)) {
                PianoKeys(inst, Modifier.fillMaxSize(), highlight = cur)
            }
        }
        Confetti(confetti)
    }
}

@Composable
private fun PlayAlong(ctx: ActCtx, song: Song) {
    val notes = remember(song) { song.notes.filter { it.first > 0 } }
    var idx by remember { mutableIntStateOf(0) }
    var stars by remember { mutableIntStateOf(0) }
    var burst by remember { mutableIntStateOf(0) }
    var confetti by remember { mutableIntStateOf(0) }
    val target = notes.getOrNull(idx)?.let { keyOf(it.first) } ?: -1
    ActFrame(ctx, "🎶 ${song.title}") {
        Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (idx >= notes.size) "رائع! عزفت الأغنية كلها 🎉" else "اضغط المفتاح المضيء ✨", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Ink)
            Text("⭐ $stars", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Ink)
            // progress dots
            Box(Modifier.fillMaxWidth().height(14.dp).padding(horizontal = 20.dp).clip(RoundedCornerShape(7.dp)).background(Color(0x22000000))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(idx.toFloat() / notes.size).background(ctx.accent))
            }
            Box(Modifier.weight(0.3f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(song.emoji, fontSize = 70.sp, modifier = Modifier.hop(idx, 18f))
                StarBurst(burst)
            }
            Box(Modifier.weight(0.7f).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF3B2F63)).padding(10.dp)) {
                PianoKeys(Inst.PIANO, Modifier.fillMaxSize(), highlight = target) { k ->
                    if (k == target) {
                        idx++; if (idx % 4 == 0) { stars++; burst++ }
                        if (idx >= notes.size) { confetti++; Sounds.playFx(Fx.CHEER); com.amq.bulbulwords.data.Progress.addStars(2) }
                    }
                }
            }
            if (idx >= notes.size) Text("🔁 مرة أخرى", Modifier.padding(top = 8.dp).clip(RoundedCornerShape(50)).background(ctx.accent).bouncyClick { idx = 0; stars = 0 }.padding(horizontal = 26.dp, vertical = 10.dp), color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
        }
        Confetti(confetti)
    }
}

/** Simon-style: watch the buttons light up, then repeat the tune. It grows by one note each time. */
@Composable
private fun RepeatMelody(ctx: ActCtx) {
    val buttons = listOf(Triple("🐸", Color(0xFF8AC926), 60), Triple("🐱", Color(0xFFFF595E), 64), Triple("🐶", Color(0xFF1982C4), 67), Triple("🐥", Color(0xFFFFCA3A), 72))
    val seq = remember { mutableStateListOf(buttons.indices.random()) }
    var showing by remember { mutableStateOf(true) }
    var lit by remember { mutableIntStateOf(-1) }
    var pos by remember { mutableIntStateOf(0) }
    var round by remember { mutableIntStateOf(0) }
    var best by remember { mutableIntStateOf(0) }
    var burst by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(round) {
        showing = true; delay(800)
        for (i in seq) { lit = i; Sounds.playNote(Inst.MARIMBA, buttons[i].third); delay(520); lit = -1; delay(180) }
        showing = false; pos = 0
    }
    ActFrame(ctx, "🔁 كرّر اللحن") {
        Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (showing) "👀 استمع وانظر..." else "👆 دورك! كرّر", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Ink)
            Text("الطول: ${seq.size} · الأفضل: $best", fontSize = 16.sp, color = Ink.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    buttons.indices.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            row.forEach { i ->
                                val (e, c, n) = buttons[i]
                                val on = lit == i
                                val sc by animateFloatAsState(if (on) 1.1f else 1f, label = "sm")
                                Box(
                                    Modifier.size(150.dp).graphicsLayer { scaleX = sc; scaleY = sc }.clip(RoundedCornerShape(36.dp))
                                        .background(if (on) Color.White else c).bouncyClick(enabled = !showing, sound = false) {
                                            scope.launch { lit = i; delay(250); lit = -1 }
                                            Sounds.playNote(Inst.MARIMBA, n)
                                            if (seq[pos] == i) {
                                                pos++
                                                if (pos == seq.size) { best = maxOf(best, seq.size); burst++; Sounds.playFx(Fx.STAR); seq.add(buttons.indices.random()); scope.launch { delay(700); round++ } }
                                            } else {
                                                Sounds.playFx(Fx.WRONG_SOFT)
                                                seq.clear(); seq.add(buttons.indices.random()); scope.launch { delay(900); round++ }
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) { Text(e, fontSize = 70.sp) }
                            }
                        }
                    }
                }
                StarBurst(burst)
            }
        }
    }
}

/** Background beats (or musical moods) with a small xylophone to play along. */
@Composable
private fun RhythmsAct(ctx: ActCtx, genre: Boolean) {
    class Beat(val emoji: String, val name: String, val bpm: Int, val steps: List<List<Fx>>, val bg: List<Color>, val inst: Inst)
    val K = Fx.KICK; val S = Fx.SNARE; val H = Fx.HIHAT; val C = Fx.CLAP; val B = Fx.BONGO_HI; val L = Fx.BONGO_LO; val W = Fx.SHAKER
    val beats = if (!genre) listOf(
        Beat("🥁", "روك", 110, listOf(listOf(K, H), listOf(H), listOf(S, H), listOf(H), listOf(K, H), listOf(K, H), listOf(S, H), listOf(H)), listOf(Color(0xFFFF595E), Color(0xFFFFCA3A)), Inst.XYLO),
        Beat("💃", "رقص", 124, listOf(listOf(K), listOf(H), listOf(K, C), listOf(H), listOf(K), listOf(H), listOf(K, C), listOf(H, W)), listOf(Color(0xFFFF7EB6), Color(0xFF9B5DE5)), Inst.XYLO),
        Beat("🪘", "طبلة", 100, listOf(listOf(L), listOf(), listOf(B), listOf(B), listOf(L), listOf(B), listOf(B), listOf()), listOf(Color(0xFFC46A2B), Color(0xFFFFCA3A)), Inst.MARIMBA),
        Beat("👏", "تصفيق", 96, listOf(listOf(C), listOf(), listOf(C), listOf(), listOf(C), listOf(C), listOf(C), listOf()), listOf(Color(0xFF8AC926), Color(0xFF00C2D1)), Inst.XYLO),
        Beat("🚂", "قطار", 132, listOf(listOf(K, W), listOf(W), listOf(S, W), listOf(W), listOf(K, W), listOf(W), listOf(S, W), listOf(Fx.TOOT)), listOf(Color(0xFF1982C4), Color(0xFF8FD3FF)), Inst.MUSICBOX),
    ) else listOf(
        Beat("🌙", "هادئ", 72, listOf(listOf(H), listOf(), listOf(), listOf(), listOf(K), listOf(), listOf(), listOf()), listOf(Color(0xFF283A8A), Color(0xFF6C5CE7)), Inst.MUSICBOX),
        Beat("🎉", "مرح", 118, listOf(listOf(K), listOf(H), listOf(S), listOf(H), listOf(K), listOf(K), listOf(S), listOf(H)), listOf(Color(0xFFFFCA3A), Color(0xFFFF924C)), Inst.XYLO),
        Beat("💃", "رقص", 128, listOf(listOf(K, H), listOf(H), listOf(K, C), listOf(H), listOf(K, H), listOf(H), listOf(K, C), listOf(W)), listOf(Color(0xFFFF7EB6), Color(0xFF9B5DE5)), Inst.SAX),
        Beat("🥁", "مارش", 112, listOf(listOf(K), listOf(S), listOf(S), listOf(S), listOf(K), listOf(S), listOf(Fx.DRUMROLL), listOf()), listOf(Color(0xFF2EAD5B), Color(0xFFB5E48C)), Inst.ACCORDION),
    )
    var sel by remember { mutableIntStateOf(-1) }
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(sel) {
        if (sel < 0) return@LaunchedEffect
        val b = beats[sel]; step = 0
        while (true) {
            b.steps[step % b.steps.size].forEach { Sounds.playFx(it, 0.6f) }
            delay((60000 / b.bpm / 2).toLong()); step++
        }
    }
    val bg = if (sel >= 0) beats[sel].bg else listOf(ctx.accent.copy(alpha = 0.3f), Color(0xFFFFF8EC))
    ActFrame(ctx, if (genre) "🎼 نوع الموسيقى" else "🎚️ الإيقاعات", bg = Brush.verticalGradient(bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                beats.forEachIndexed { i, b ->
                    Column(Modifier.clip(RoundedCornerShape(20.dp)).background(if (sel == i) Color.White else Color.White.copy(alpha = 0.55f)).bouncyClick { sel = if (sel == i) -1 else i }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(b.emoji, fontSize = 34.sp, modifier = if (sel == i) Modifier.wiggle(true, 10f, 500) else Modifier)
                        Text(b.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                    }
                }
            }
            Box(Modifier.weight(0.35f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val beat = sel >= 0 && step % 2 == 0
                val sc by animateFloatAsState(if (beat) 1.18f else 1f, tween(90), label = "spk")
                Text(if (sel < 0) "👆 اختر إيقاعًا" else "🔊", fontSize = if (sel < 0) 26.sp else 90.sp, fontWeight = FontWeight.Black, color = Ink, modifier = Modifier.graphicsLayer { scaleX = sc; scaleY = sc })
            }
            Box(Modifier.weight(0.65f).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha = 0.5f)).padding(8.dp)) {
                val inst = if (sel >= 0) beats[sel].inst else Inst.XYLO
                KeysSurface(8, rects = { s -> val w = s.width / 8; (0 until 8).map { i -> val h = s.height * (0.95f - i * 0.05f); androidx.compose.ui.geometry.Rect(i * w + 4, (s.height - h) / 2, (i + 1) * w - 4, (s.height + h) / 2) } },
                    modifier = Modifier.fillMaxSize(), onHit = { Sounds.playNote(inst, PIANO_NOTES[it] + 12) }) { i, r, g, _, tc ->
                    drawRoundRect(if (g > 0) Color.White else KeyColors[i], r.topLeft, r.size, androidx.compose.ui.geometry.CornerRadius(18f))
                    val n = NoteNames.of(PIANO_NOTES[i]); if (n.isNotEmpty()) drawCentered(tc.get(n, 14, Ink, true), r.center)
                }
            }
        }
    }
}

// ───────────────────────── Concert stage ─────────────────────────

@Composable
private fun ConcertStage(ctx: ActCtx) {
    val curtain = remember { Animatable(0f) }
    val performers = listOf(
        Triple("🐦", "بلبل", Inst.FLUTE), Triple("🐱", "القطة", Inst.MEOW), Triple("🐻", "الدب", Inst.BASS), Triple("🐸", "الضفدع", Inst.FROG),
        Triple("🐰", "الأرنب", Inst.XYLO), Triple("🐘", "الفيل", Inst.SAX), Triple("🐧", "البطريق", Inst.BELL), Triple("🤖", "الروبوت", Inst.ORGAN),
    )
    var playing by remember { mutableIntStateOf(-1) }
    var stop by remember { mutableStateOf<() -> Unit>({}) }
    var clap by remember { mutableIntStateOf(0) }
    val t = rememberClock()
    LaunchedEffect(Unit) { Sounds.playFx(Fx.DRUMROLL); delay(500); curtain.animateTo(1f, tween(1400, easing = FastOutSlowInEasing)); Sounds.playFx(Fx.APPLAUSE, 0.5f) }
    DisposableEffect(Unit) { onDispose { stop() } }
    ActFrame(ctx, "🎭 مسرح الحفلة", bg = Brush.verticalGradient(listOf(Color(0xFF2B1B3D), Color(0xFF4A2C5E))), titleColor = Color.White) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = maxWidth; val h = maxHeight
            Canvas(Modifier.fillMaxSize()) {
                // spotlights
                listOf(0.2f, 0.5f, 0.8f).forEachIndexed { k, fx ->
                    val sway = sin(t * 0.8f + k) * size.width * 0.08f
                    val p = Path().apply { moveTo(size.width * fx, 0f); lineTo(size.width * fx + sway - 90, size.height * 0.72f); lineTo(size.width * fx + sway + 90, size.height * 0.72f); close() }
                    drawPath(p, Color(0xFFFFF59D).copy(alpha = 0.12f))
                }
                // floor
                drawRect(Brush.verticalGradient(listOf(Color(0xFF8B5A2B), Color(0xFF5D3A1A)), startY = size.height * 0.68f), Offset(0f, size.height * 0.68f), Size(size.width, size.height * 0.32f))
            }
            // performers in two rows
            performers.forEachIndexed { i, (e, n, inst) ->
                val col = i % 4; val row = i / 4
                val on = playing == i
                Column(
                    Modifier.offset(x = 26.dp + (w - 52.dp) * (col * 0.25f), y = h * (0.16f + row * 0.26f)).width((w - 52.dp) * 0.25f).bouncyClick {
                        stop(); playing = i
                        val song = Songs.LIST.random()
                        stop = Music.playOnce(Song(song.id, song.title, song.emoji, song.bpm + 20, song.notes.take(10), inst), inst, onDone = { playing = -1; clap++; Sounds.playFx(Fx.APPLAUSE, 0.6f) })
                        ctx.speaker.sayText(n, Lang.FUSHA)
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(e, fontSize = 50.sp, modifier = if (on) Modifier.wiggle(true, 14f, 380).hop(t.toInt(), 12f) else Modifier.floating(3f, 1800, i * 40))
                    Text(n, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    if (on) Text("🎵", fontSize = 20.sp, modifier = Modifier.floating(8f, 500))
                }
            }
            // audience
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("🧒", "👧", "👦", "👶", "🧑", "👵", "👴").forEachIndexed { k, e ->
                    Text(if (clap % 2 == 1 && k % 2 == 0) "👏" else e, fontSize = 28.sp, modifier = Modifier.graphicsLayer { rotationZ = sin(t * 3 + k) * 8; translationY = if (playing >= 0) sin(t * 8 + k) * 8 * density else 0f })
                }
            }
            // curtains
            Box(Modifier.fillMaxHeight().width(w * 0.5f * (1 - curtain.value) + 24.dp).background(Brush.horizontalGradient(listOf(Color(0xFFB71C1C), Color(0xFFE53935), Color(0xFFB71C1C)))))
            Box(Modifier.align(Alignment.TopEnd).fillMaxHeight().width(w * 0.5f * (1 - curtain.value) + 24.dp).background(Brush.horizontalGradient(listOf(Color(0xFFB71C1C), Color(0xFFE53935), Color(0xFFB71C1C)))))
            Box(Modifier.fillMaxWidth().height(36.dp).background(Brush.verticalGradient(listOf(Color(0xFF7F0000), Color(0xFFC62828)))))
            if (curtain.value > 0.95f && playing < 0) Text("👆 اختر من يعزف", Modifier.align(Alignment.Center).offset(y = h * 0.12f).clip(RoundedCornerShape(50)).background(Color.White).padding(horizontal = 14.dp, vertical = 6.dp).pulse(), fontWeight = FontWeight.Black, color = Ink)
        }
    }
}

// ───────────────────────── Bedrooms ─────────────────────────

@Composable
private fun Bedrooms(ctx: ActCtx) {
    class Room(val name: String, val sleeper: String, val wall: Color, val toys: List<Pair<String, Fx>>, val song: Song)
    val rooms = listOf(
        Room("غرفة بلبل", "🐦", Color(0xFF6C8EBF), listOf("✈️" to Fx.PLANE, "🪆" to Fx.MAGIC, "🐴" to Fx.CLAP, "🚂" to Fx.TOOT), Songs.LULLABIES[0]),
        Room("غرفة القطة", "🐱", Color(0xFFB48EAD), listOf("🧶" to Fx.BOING, "🐭" to Fx.KISS, "🎈" to Fx.POP, "🔔" to Fx.TRIANGLE), Songs.LULLABIES[1]),
        Room("غرفة الدب", "🐻", Color(0xFF7FA67F), listOf("🚗" to Fx.HORN, "🤖" to Fx.ROBOT, "🦆" to Fx.SPRING, "🥁" to Fx.SNARE), Songs.LULLABIES[2]),
    )
    var sel by remember { mutableIntStateOf(0) }
    var light by remember { mutableStateOf(true) }
    val room = rooms[sel]
    DisposableEffect(sel) { Music.playLoop(room.song, beat = false, gain = 0.4f); onDispose { Music.stop() } }
    val t = rememberClock()
    val dark by animateFloatAsState(if (light) 0f else 0.62f, tween(900), label = "dark")
    ActFrame(ctx, "🌙 ${room.name}", bg = Brush.verticalGradient(listOf(room.wall, Color(0xFF2B2160))), titleColor = Color.White) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                rooms.forEachIndexed { i, r ->
                    Text(r.sleeper, Modifier.size(58.dp).clip(CircleShape).background(if (sel == i) Color.White else Color.White.copy(alpha = 0.4f)).bouncyClick { sel = i }.padding(top = 6.dp), fontSize = 32.sp, textAlign = TextAlign.Center)
                }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val w = maxWidth; val h = maxHeight
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF8D6E63), Color(0xFF5D4037)), startY = size.height * 0.75f), Offset(0f, size.height * 0.75f), Size(size.width, size.height * 0.25f))
                    // bed
                    drawRoundRect(Color(0xFF8E44AD), Offset(size.width * 0.25f, size.height * 0.58f), Size(size.width * 0.5f, size.height * 0.2f), androidx.compose.ui.geometry.CornerRadius(30f))
                    drawRoundRect(Color(0xFFF5F5F5), Offset(size.width * 0.27f, size.height * 0.55f), Size(size.width * 0.15f, size.height * 0.07f), androidx.compose.ui.geometry.CornerRadius(20f))
                    drawRoundRect(Color(0xFF5DADE2), Offset(size.width * 0.38f, size.height * 0.6f), Size(size.width * 0.37f, size.height * 0.12f), androidx.compose.ui.geometry.CornerRadius(26f))
                    drawRect(Color(0xFF0B1340).copy(alpha = dark), size = size)
                    if (!light) repeat(16) { i ->
                        val tw = 0.4f + 0.6f * kotlin.math.abs(sin(t * 1.5f + i))
                        drawCircle(Color(0xFFFFF4C2).copy(alpha = tw), 4f + (i % 3) * 2, Offset(size.width * ((i * 37 % 100) / 100f), size.height * ((i * 23 % 40) / 100f)))
                    }
                }
                // sleeper breathing
                val breathe = 1f + 0.05f * sin(t * 1.6f)
                Text(room.sleeper, fontSize = 64.sp, modifier = Modifier.offset(x = w * 0.28f, y = h * 0.43f).graphicsLayer { scaleX = breathe; scaleY = breathe })
                if (!light) Text("💤", fontSize = 30.sp, modifier = Modifier.offset(x = w * 0.42f, y = h * 0.36f).floating(10f, 1600))
                // lamp
                Column(Modifier.offset(x = w * 0.8f, y = h * 0.4f).bouncyClick { light = !light; Sounds.playFx(Fx.TICK) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("💡", fontSize = 44.sp, modifier = Modifier.graphicsLayer { alpha = if (light) 1f else 0.4f })
                    Text(if (light) "أطفئ" else "أشعل", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                // toys
                room.toys.forEachIndexed { i, (e, fx) ->
                    Text(e, fontSize = 44.sp, modifier = Modifier.offset(x = w * (0.04f + i * 0.2f), y = h * 0.8f).bouncyClick { Sounds.playFx(fx) }.floating(3f, 1500 + i * 200))
                }
                // moon in the window
                Text(if (light) "🪟" else "🌙", fontSize = 54.sp, modifier = Modifier.offset(x = w * 0.08f, y = h * 0.08f))
            }
        }
    }
}

// ───────────────────────── Sound boards ─────────────────────────

/** 24 pads that toggle looping parts; all loops stay in time with each other. */
@Composable
private fun DjBoard(ctx: ActCtx) {
    class Loop(val emoji: String, val color: Color, val play: (Int) -> Unit)
    val bass = intArrayOf(48, 48, 55, 55, 53, 53, 55, 55)
    val mel1 = intArrayOf(72, 0, 76, 0, 79, 0, 76, 0)
    val mel2 = intArrayOf(67, 69, 72, 69, 67, 64, 62, 64)
    val arp = intArrayOf(60, 64, 67, 72, 67, 64, 60, 64)
    fun fx(f: Fx, pattern: String) = { s: Int -> if (pattern[s % pattern.length] == 'x') Sounds.playFx(f, 0.55f) }
    fun mel(inst: Inst, n: IntArray, shift: Int = 0) = { s: Int -> val m = n[s % n.size]; if (m > 0) Sounds.playNote(inst, m + shift, 0.45f) }
    val loops = listOf(
        Loop("🦶", Color(0xFFE63946), fx(Fx.KICK, "x...x...")), Loop("🥁", Color(0xFFFF924C), fx(Fx.SNARE, "..x...x.")), Loop("🎩", Color(0xFFFFCA3A), fx(Fx.HIHAT, "xxxxxxxx")),
        Loop("👏", Color(0xFF8AC926), fx(Fx.CLAP, "....x..x")), Loop("🥄", Color(0xFF52A675), fx(Fx.SHAKER, ".x.x.x.x")), Loop("🐮", Color(0xFF1982C4), fx(Fx.COWBELL, "x..x..x.")),
        Loop("🪘", Color(0xFF4267AC), fx(Fx.BONGO_HI, "x.x..x..")), Loop("🪵", Color(0xFF6A4C93), fx(Fx.WOODBLOCK, "...x...x")), Loop("💥", Color(0xFFFF7EB6), fx(Fx.CYMBAL, "x.......")),
        Loop("🎸", Color(0xFFE63946), mel(Inst.BASS, bass)), Loop("🎹", Color(0xFFFF924C), mel(Inst.PIANO, mel1)), Loop("🌈", Color(0xFFFFCA3A), mel(Inst.XYLO, mel2)),
        Loop("🎷", Color(0xFF8AC926), mel(Inst.SAX, mel1, -12)), Loop("🔔", Color(0xFF52A675), mel(Inst.BELL, arp, 12)), Loop("🪈", Color(0xFF1982C4), mel(Inst.FLUTE, mel2, 12)),
        Loop("🪗", Color(0xFF4267AC), mel(Inst.ACCORDION, arp)), Loop("🎵", Color(0xFF6A4C93), mel(Inst.MUSICBOX, arp, 12)), Loop("🐱", Color(0xFFFF7EB6), mel(Inst.MEOW, mel1)),
        Loop("🐸", Color(0xFFE63946), mel(Inst.FROG, bass, 12)), Loop("🤖", Color(0xFFFF924C), fx(Fx.ROBOT, "x.......")), Loop("⚡", Color(0xFFFFCA3A), fx(Fx.LASER, "..x...x.")),
        Loop("🌀", Color(0xFF8AC926), fx(Fx.BOING, "x...x...")), Loop("🫧", Color(0xFF52A675), fx(Fx.POP, "x.x.x.x.")), Loop("🚂", Color(0xFF1982C4), fx(Fx.TOOT, "x.......")),
    )
    val on = remember { mutableStateListOf<Int>() }
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        var s = 0
        while (true) {
            on.toList().forEach { loops[it].play(s) }
            step = s; s = (s + 1) % 8
            delay(230)
        }
    }
    ActFrame(ctx, "🎧 لوحة DJ", bg = Brush.verticalGradient(listOf(Color(0xFF1E1840), Color(0xFF3B2F63))), titleColor = Color.White) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                repeat(8) { i -> Box(Modifier.size(16.dp).clip(CircleShape).background(if (step == i) Color(0xFF00F5D4) else Color(0x33FFFFFF))) }
            }
            LazyVerticalGrid(GridCells.Fixed(4), Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(loops) { i, l ->
                    val active = i in on
                    val pulse by animateFloatAsState(if (active && step % 2 == 0) 1.06f else 1f, tween(100), label = "dj")
                    Box(
                        Modifier.aspectRatio(1f).graphicsLayer { scaleX = pulse; scaleY = pulse }.clip(RoundedCornerShape(18.dp))
                            .background(if (active) l.color else l.color.copy(alpha = 0.25f)).bouncyClick(sound = false) { if (active) on.remove(i) else on.add(i) },
                        contentAlignment = Alignment.Center,
                    ) { Text(l.emoji, fontSize = 30.sp) }
                }
            }
            Text("⏹️ إيقاف الكل", Modifier.align(Alignment.CenterHorizontally).padding(6.dp).clip(RoundedCornerShape(50)).background(Color.White).bouncyClick { on.clear() }.padding(horizontal = 24.dp, vertical = 8.dp), fontWeight = FontWeight.Black, color = Ink)
        }
    }
}

@Composable
private fun FxBoard(ctx: ActCtx, page: Int) {
    val boards = listOf(
        listOf("🎈" to Fx.POP, "🦘" to Fx.JUMP, "🛝" to Fx.SLIDE_DOWN, "🚀" to Fx.SLIDE_UP, "🔫" to Fx.LASER, "⛈️" to Fx.THUNDER, "💧" to Fx.DRIP, "🫧" to Fx.BUBBLES, "🌀" to Fx.BOING, "💨" to Fx.SWOOSH),
        listOf("⚡" to Fx.ZAP, "🪙" to Fx.COIN, "✨" to Fx.MAGIC, "🌟" to Fx.STAR, "🎉" to Fx.TADA, "🥁" to Fx.DRUMROLL, "🌊" to Fx.SPLASH, "🌬️" to Fx.WIND, "🧲" to Fx.SPRING, "📸" to Fx.SHUTTER),
        listOf("😴" to Fx.SNORE, "😘" to Fx.KISS, "🥱" to Fx.YAWN, "😮" to Fx.HICCUP, "🤢" to Fx.BURP, "👏" to Fx.APPLAUSE, "🥳" to Fx.CHEER, "⏰" to Fx.TICK, "🚨" to Fx.SIREN, "🛸" to Fx.ROCKET),
    )
    val items = boards[page]
    ActFrame(ctx, listOf("💥 مؤثرات 1", "⚡ مؤثرات 2", "🌀 مؤثرات 3")[page]) {
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(items) { i, (e, f) ->
                var k by remember { mutableIntStateOf(0) }
                Box(Modifier.aspectRatio(1f).popIn(i * 40).clip(RoundedCornerShape(26.dp)).background(KeyColors[(i + page * 3) % KeyColors.size]).bouncyClick(sound = false) { Sounds.playFx(f); k++ }, contentAlignment = Alignment.Center) {
                    Text(e, fontSize = 46.sp, modifier = Modifier.hop(if (k == 0) null else k, 20f))
                }
            }
        }
    }
}

@Composable
private fun MixedBoard(ctx: ActCtx) {
    val items = listOf(
        Triple("🐶", "كلب", null), Triple("🐱", "قطة", Fx.TOOT), Triple("🐮", "بقرة", null), Triple("🐑", "خروف", null), Triple("🦁", "أسد", null),
        Triple("😂", "ضحك", Fx.CHEER), Triple("🤖", "روبوت", Fx.ROBOT), Triple("✈️", "طائرة", Fx.PLANE), Triple("🚂", "قطار", Fx.WHISTLE), Triple("🚑", "إسعاف", Fx.SIREN),
        Triple("🛎️", "جرس الباب", Fx.DOORBELL), Triple("📞", "هاتف", Fx.PHONE), Triple("🚗", "سيارة", Fx.HORN), Triple("🕰️", "ساعة الوقواق", Fx.CUCKOO), Triple("🚀", "صاروخ", Fx.ROCKET),
    )
    val animalSound = mapOf("كلب" to "هو هو", "قطة" to "مياو", "بقرة" to "مووو", "خروف" to "ماااع", "أسد" to "زئير")
    ActFrame(ctx, "🤖 أصوات منوعة") {
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(items) { i, (e, name, f) ->
                var k by remember { mutableIntStateOf(0) }
                Column(
                    Modifier.aspectRatio(0.9f).popIn(i * 30).clip(RoundedCornerShape(24.dp)).background(Color.White).bouncyClick(sound = false) {
                        k++
                        val snd = animalSound[name]
                        if (snd != null) ctx.speaker.sayText("$snd! $name", Lang.FUSHA) else { f?.let { Sounds.playFx(it) }; ctx.speaker.sayText(name, Lang.FUSHA, queue = true) }
                    },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Text(e, fontSize = 44.sp, modifier = Modifier.hop(if (k == 0) null else k, 18f))
                    Text(name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1)
                }
            }
        }
    }
}
