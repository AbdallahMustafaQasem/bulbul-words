package com.amq.bulbulwords.games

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.Category
import com.amq.bulbulwords.data.Fx
import com.amq.bulbulwords.data.Lang
import com.amq.bulbulwords.data.Sounds
import com.amq.bulbulwords.data.WordRepo
import com.amq.bulbulwords.ui.GameDef
import com.amq.bulbulwords.ui.motion.bouncyClick
import com.amq.bulbulwords.ui.motion.floating
import com.amq.bulbulwords.ui.motion.hop
import com.amq.bulbulwords.ui.motion.popIn
import com.amq.bulbulwords.ui.motion.wiggle

fun learnGames(): List<GameDef> = listOf(
    GameDef("harakat", "حروف المد والحركات", "🔤", Color(0xFFFB8500)) { HarakatGame(it) },
    GameDef("flags", "أعلام الدول", "🏳️", Color(0xFF118AB2)) { FlagsGame(it) },
    GameDef("sizes", "الأحجام", "📏", Color(0xFF8AC926)) { SizesGame(it) },
    GameDef("compare", "المقارنة", "⚖️", Color(0xFF9B5DE5)) { CompareGame(it) },
    GameDef("rightleft", "اليمين واليسار", "👉", Color(0xFFFF595E)) { RightLeftGame(it) },
    GameDef("scenes", "مناظر الحيوانات", "🏞️", Color(0xFF2EAD5B)) { ScenesGame(it) },
    GameDef("toys", "الألعاب", "🧸", Color(0xFFFF7B54)) { ToysGame(it) },
    GameDef("same", "أيّها نفس الشكل؟", "👯", Color(0xFFF15BB5)) { SameGame(it) },
    GameDef("match", "وصّل بالشبيه", "🔗", Color(0xFF00A6A6)) { MatchGame(it) },
    GameDef("face", "ركّب الوجه", "😊", Color(0xFFFFB703)) { FaceGame(it) },
    GameDef("add", "الجمع", "➕", Color(0xFF7B2CBF)) { AddGame(it) },
)

@Composable
private fun BigOption(text: String, color: Color = Color.White, size: Int = 100, fontSize: Int = 44, onClick: () -> Unit) {
    Box(Modifier.size(size.dp).clip(RoundedCornerShape(26.dp)).background(color).bouncyClick(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(text, fontSize = fontSize.sp, fontWeight = FontWeight.Black, color = Ink, textAlign = TextAlign.Center)
    }
}

// 1 ── Long vowels and short vowel marks (the Arabic counterpart of vowels)
@Composable
private fun HarakatGame(host: GameHost) = Rounds(host, "حروف المد والحركات 🔤") { r ->
    val letters = listOf("ب", "ت", "د", "ر", "س", "م", "ن", "ل", "ك", "ف")
    val l = remember { letters.random() }
    val long = remember { r.round % 2 == 1 }
    val forms = if (long) listOf("${l}ا" to "مد بالألف", "${l}و" to "مد بالواو", "${l}ي" to "مد بالياء") else listOf("${l}َ" to "فتحة", "${l}ُ" to "ضمة", "${l}ِ" to "كسرة")
    val target = remember { forms.random() }
    Prompt(host, if (long) "أين ${target.first}؟ (${target.second})" else "أين ${target.first}؟ (${target.second})", say = target.first)
    Spacer(Modifier.height(20.dp))
    Text(if (long) "ا  و  ي" else "  َ    ُ    ِ", fontSize = 40.sp, color = host.accent, fontWeight = FontWeight.Black)
    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        remember { forms.shuffled() }.forEach { f ->
            BigOption(f.first, size = 110, fontSize = 52) { host.speaker.sayText(f.first, Lang.FUSHA); if (f == target) r.win(null) else r.miss() }
        }
    }
}

// 2 ── Flags (Arab countries first)
private val FLAGS = listOf(
    "🇸🇦" to "السعودية", "🇪🇬" to "مصر", "🇯🇴" to "الأردن", "🇦🇪" to "الإمارات", "🇰🇼" to "الكويت", "🇶🇦" to "قطر", "🇧🇭" to "البحرين", "🇴🇲" to "عُمان",
    "🇮🇶" to "العراق", "🇸🇾" to "سوريا", "🇱🇧" to "لبنان", "🇵🇸" to "فلسطين", "🇾🇪" to "اليمن", "🇲🇦" to "المغرب", "🇩🇿" to "الجزائر", "🇹🇳" to "تونس",
    "🇱🇾" to "ليبيا", "🇸🇩" to "السودان", "🇲🇷" to "موريتانيا", "🇹🇷" to "تركيا", "🇺🇸" to "أمريكا", "🇬🇧" to "بريطانيا", "🇫🇷" to "فرنسا", "🇩🇪" to "ألمانيا",
    "🇮🇹" to "إيطاليا", "🇪🇸" to "إسبانيا", "🇯🇵" to "اليابان", "🇨🇳" to "الصين", "🇮🇳" to "الهند", "🇧🇷" to "البرازيل", "🇨🇦" to "كندا", "🇦🇺" to "أستراليا",
    "🇲🇽" to "المكسيك", "🇷🇺" to "روسيا", "🇰🇷" to "كوريا", "🇵🇰" to "باكستان", "🇮🇩" to "إندونيسيا", "🇲🇾" to "ماليزيا", "🇳🇬" to "نيجيريا", "🇦🇷" to "الأرجنتين",
)

@Composable
private fun FlagsGame(host: GameHost) = Rounds(host, "أعلام الدول 🏳️") { r ->
    val opts = remember { (if (r.round < 5) FLAGS.take(19) else FLAGS).shuffled().take(host.choices.coerceAtLeast(3)) }
    val target = remember { opts.random() }
    Prompt(host, "أين علم ${target.second}؟")
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
        opts.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { f ->
                    Column(Modifier.padding(8.dp).clip(RoundedCornerShape(24.dp)).background(Color.White).bouncyClick { host.say(f.second); if (f == target) r.win(null) else r.miss() }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(f.first, fontSize = 80.sp)
                    }
                }
            }
        }
    }
}

// 3 ── Sizes: big, medium, small
@Composable
private fun SizesGame(host: GameHost) = Rounds(host, "الأحجام 📏") { r ->
    val w = remember { host.emojiPool().random() }
    val sizes = listOf(140 to "الكبير", 95 to "المتوسط", 55 to "الصغير")
    val target = remember { if (host.level == 0) listOf(sizes[0], sizes[2]).random() else sizes.random() }
    val order = remember { sizes.shuffled() }
    Prompt(host, "أعطني ${arDef(w.ar)} ${target.second.removePrefix("ال").let { "ال$it" }}", say = "أعطني ${arDef(w.ar)} ${target.second}")
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
        order.forEach { s ->
            Box(Modifier.padding(bottom = 40.dp).bouncyClick { if (s == target) r.win(w) else r.miss() }) { Pic(w.emoji, s.first.dp) }
        }
    }
}

// 4 ── Comparison: more/less, longer/shorter, heavier/lighter
@Composable
private fun CompareGame(host: GameHost) = Rounds(host, "المقارنة ⚖️") { r ->
    val kind = remember { r.round % 3 }
    when (kind) {
        0 -> {
            val a = remember { (1..4).random() }; val b = remember { (a + 1..7).random() }
            val askMore = remember { listOf(true, false).random() }
            val fruit = remember { listOf("🍎", "🍓", "🍌", "⭐", "🎈").random() }
            val sides = remember { listOf(a, b).shuffled() }
            Prompt(host, if (askMore) "أين الأكثر؟" else "أين الأقل؟")
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                sides.forEach { n ->
                    Box(Modifier.size(160.dp).clip(CircleShape).background(Color.White).bouncyClick { if ((n == b) == askMore) r.win(null) else r.miss() }, contentAlignment = Alignment.Center) {
                        Text(fruit.repeat(n).chunked(fruit.length * 3).joinToString("\n"), fontSize = 28.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        1 -> {
            val askLong = remember { listOf(true, false).random() }
            val lens = remember { listOf(0.9f, 0.45f).shuffled() }
            Prompt(host, if (askLong) "أين القطار الأطول؟" else "أين القطار الأقصر؟")
            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.SpaceEvenly) {
                lens.forEach { l ->
                    Row(Modifier.fillMaxWidth(l).clip(RoundedCornerShape(20.dp)).background(Color.White).bouncyClick { if ((l > 0.5f) == askLong) r.win(null) else r.miss() }.padding(10.dp)) {
                        Text("🚂" + "🚃".repeat(if (l > 0.5f) 4 else 1), fontSize = 40.sp, maxLines = 1)
                    }
                }
            }
        }
        else -> {
            val heavy = listOf("🐘" to "الفيل", "🚚" to "الشاحنة", "🦛" to "فرس النهر", "🐋" to "الحوت", "🏠" to "البيت")
            val light = listOf("🐭" to "الفأر", "🪶" to "الريشة", "🎈" to "البالون", "🐜" to "النملة", "🍃" to "الورقة")
            val pair = remember { listOf(heavy.random(), light.random()).shuffled() }
            val askHeavy = remember { listOf(true, false).random() }
            Prompt(host, if (askHeavy) "أيهما أثقل؟" else "أيهما أخف؟")
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                pair.forEach { p ->
                    Column(Modifier.clip(RoundedCornerShape(26.dp)).background(Color.White).bouncyClick { host.say(p.second); if ((p in heavy) == askHeavy) r.win(null) else r.miss() }.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(p.first, fontSize = 84.sp)
                        Text(p.second, fontWeight = FontWeight.Bold, color = Ink)
                    }
                }
            }
            Text("⚖️", fontSize = 60.sp, modifier = Modifier.wiggle(true, 8f, 1600))
        }
    }
}

// 5 ── Right and left
@Composable
private fun RightLeftGame(host: GameHost) = Rounds(host, "اليمين واليسار 👉") { r ->
    val askRight = remember { listOf(true, false).random() }
    val mode = remember { r.round % 2 }
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (mode == 0) {
                Prompt(host, if (askRight) "المس السهم الذي يشير إلى اليمين" else "المس السهم الذي يشير إلى اليسار")
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    remember { listOf("👈" to false, "👉" to true).shuffled() }.forEach { (e, right) ->
                        Text(e, fontSize = 100.sp, modifier = Modifier.bouncyClick { if (right == askRight) r.win(null) else r.miss() })
                    }
                }
            } else {
                val goingRight = remember { listOf(true, false).random() }
                val anim by animateFloatAsState(if (goingRight) 1f else -1f, tween(1), label = "rl")
                val x = remember { androidx.compose.animation.core.Animatable(0f) }
                androidx.compose.runtime.LaunchedEffect(Unit) { while (true) { x.animateTo(anim * 120f, tween(1400)); x.snapTo(0f) } }
                Prompt(host, "إلى أين تذهب السيارة؟")
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("🚗", fontSize = 90.sp, modifier = Modifier.graphicsLayer { translationX = x.value * density; scaleX = if (goingRight) -1f else 1f })
                }
                Row(Modifier.fillMaxWidth().padding(bottom = 20.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    BigOption("⬅️ يسار", size = 150, fontSize = 26) { if (!goingRight) r.win(null) else r.miss() }
                    BigOption("يمين ➡️", size = 150, fontSize = 26) { if (goingRight) r.win(null) else r.miss() }
                }
            }
        }
    }
}

// 6 ── Animal scenes: farm, jungle, sea, polar
@Composable
private fun ScenesGame(host: GameHost) = Rounds(host, "مناظر الحيوانات 🏞️") { r ->
    class Scene(val name: String, val bg: List<Color>, val animals: List<Pair<String, String>>, val deco: String)
    val scenes = listOf(
        Scene("المزرعة", listOf(Color(0xFF9BE0FF), Color(0xFF9BD770)), listOf("🐄" to "البقرة", "🐑" to "الخروف", "🐔" to "الدجاجة", "🐖" to "الخنزير الصغير", "🐴" to "الحصان", "🦆" to "البطة"), "🚜"),
        Scene("الغابة", listOf(Color(0xFF7FD6A8), Color(0xFF2E7D32)), listOf("🦁" to "الأسد", "🐒" to "القرد", "🐘" to "الفيل", "🦒" to "الزرافة", "🐯" to "النمر", "🦜" to "الببغاء"), "🌴"),
        Scene("البحر", listOf(Color(0xFF4FC3F7), Color(0xFF01579B)), listOf("🐬" to "الدلفين", "🐙" to "الأخطبوط", "🐠" to "السمكة", "🦀" to "السلطعون", "🐳" to "الحوت", "🐢" to "السلحفاة"), "🫧"),
        Scene("القطب", listOf(Color(0xFFE3F2FD), Color(0xFFB3E5FC)), listOf("🐧" to "البطريق", "🐻‍❄️" to "الدب القطبي", "🦭" to "الفقمة", "🦊" to "الثعلب", "🐋" to "الحوت", "🦌" to "الرنة"), "❄️"),
    )
    val sc = remember { scenes[r.round % 4] }
    val target = remember { sc.animals.random() }
    Prompt(host, "${sc.name}: أين ${target.second}؟")
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(28.dp)).background(Brush.verticalGradient(sc.bg))) {
        val pos = remember { listOf(0.08f to 0.12f, 0.55f to 0.08f, 0.3f to 0.38f, 0.68f to 0.42f, 0.1f to 0.68f, 0.58f to 0.72f).shuffled() }
        Text(sc.deco, fontSize = 50.sp, modifier = Modifier.align(Alignment.Center).graphicsLayer { alpha = 0.5f })
        sc.animals.forEachIndexed { i, (e, n) ->
            val (x, y) = pos[i]
            Text(e, fontSize = 62.sp, modifier = Modifier.offset(x = maxWidth * x, y = maxHeight * y).floating(4f, 1500 + i * 230, i * 50).bouncyClick(sound = false) {
                host.say(n); if (e == target.first) r.win(null) else r.miss()
            })
        }
    }
}

// 7 ── Toys (new category) with their sounds
@Composable
private fun ToysGame(host: GameHost) = Rounds(host, "الألعاب 🧸") { r ->
    val toys = remember { WordRepo.of(Category.TOYS).shuffled().take(host.choices.coerceAtLeast(3)) }
    val target = remember { toys.random() }
    Prompt(host, "أين ${arDef(target.ar)}؟", say = "أين ${arDef(target.ar)}؟")
    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
        Choices(toys, 130) { w -> host.speaker.sayText(w.sound ?: w.ar, Lang.FUSHA); if (w == target) r.win(w) else r.miss() }
    }
}

// 8 ── Which two are the same?
@Composable
private fun SameGame(host: GameHost) = Rounds(host, "أيّها نفس الشكل؟ 👯") { r ->
    val cards = remember {
        val ws = host.emojiPool().distinctBy { it.emoji }.shuffled().take(3 + host.level)
        (ws + ws[0]).shuffled()
    }
    val picked = remember { mutableStateListOf<Int>() }
    Prompt(host, "جد الصورتين المتشابهتين")
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
        cards.indices.chunked(if (cards.size > 4) 3 else 2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { i ->
                    val sel = i in picked
                    Box(Modifier.padding(6.dp).size(104.dp).clip(RoundedCornerShape(24.dp)).background(if (sel) Color(0xFFB8F2C0) else Color.White).bouncyClick {
                        if (sel) { picked.remove(i); return@bouncyClick }
                        picked.add(i)
                        if (picked.size == 2) {
                            if (cards[picked[0]].emoji == cards[picked[1]].emoji) r.win(cards[i]) else { r.miss(); picked.clear() }
                        }
                    }, contentAlignment = Alignment.Center) { Pic(cards[i].emoji, 70.dp) }
                }
            }
        }
    }
}

// 9 ── Match each thing with what goes with it (draws a line)
@Composable
private fun MatchGame(host: GameHost) = Rounds(host, "وصّل بالشبيه 🔗", pauseMs = 1300) { r ->
    val all = listOf("🐝" to "🍯", "🐄" to "🥛", "🐔" to "🥚", "🐒" to "🍌", "🐰" to "🥕", "🐶" to "🦴", "🐱" to "🐟", "🐼" to "🎋", "🌧️" to "☂️", "🦷" to "🪥", "🔑" to "🔒", "⚽" to "🥅", "✏️" to "📄", "🍳" to "🥚", "🌙" to "⭐")
    val pairs = remember { all.shuffled().take(3) }
    val right = remember { pairs.indices.shuffled() }
    var selLeft by remember { mutableIntStateOf(-1) }
    val done = remember { mutableStateListOf<Int>() }
    val leftPos = remember { HashMap<Int, Offset>() }
    val rightPos = remember { HashMap<Int, Offset>() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    Prompt(host, "وصّل كل صورة بما يناسبها")
    Box(Modifier.weight(1f).fillMaxWidth().onGloballyPositioned { origin = it.positionInRoot() }) {
        Canvas(Modifier.fillMaxSize()) {
            done.forEach { i ->
                val a = leftPos[i]; val b = rightPos[i]
                if (a != null && b != null) drawLine(COLORS[i].color, a - origin, b - origin, 12f, StrokeCap.Round)
            }
        }
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.fillMaxSize().weight(1f), verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
                pairs.forEachIndexed { i, (a, _) ->
                    Box(Modifier.size(100.dp).clip(CircleShape).background(if (selLeft == i) Color(0xFFFFD166) else if (i in done) Color(0xFFB8F2C0) else Color.White)
                        .onGloballyPositioned { leftPos[i] = it.boundsInRoot().center }
                        .bouncyClick(enabled = i !in done) { selLeft = i }, contentAlignment = Alignment.Center) { Text(a, fontSize = 56.sp) }
                }
            }
            Spacer(Modifier.width(60.dp))
            Column(Modifier.fillMaxSize().weight(1f), verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
                right.forEach { j ->
                    Box(Modifier.size(100.dp).clip(CircleShape).background(if (j in done) Color(0xFFB8F2C0) else Color.White)
                        .onGloballyPositioned { rightPos[j] = it.boundsInRoot().center }
                        .bouncyClick(enabled = j !in done) {
                            if (selLeft < 0) return@bouncyClick
                            if (selLeft == j) { done.add(j); Sounds.playFx(Fx.STAR); selLeft = -1; if (done.size == pairs.size) r.win(null) } else { r.miss(); selLeft = -1 }
                        }, contentAlignment = Alignment.Center) { Text(pairs[j].second, fontSize = 56.sp) }
                }
            }
        }
    }
}

// 10 ── Build the face for a feeling
@Composable
private fun FaceGame(host: GameHost) = Rounds(host, "ركّب الوجه 😊", pauseMs = 1400) { r ->
    val feelings = listOf("فرحان" to (0 to 0), "حزين" to (1 to 1), "متفاجئ" to (2 to 2), "نعسان" to (3 to 1))
    val target = remember { feelings.random() }
    var eyes by remember { mutableIntStateOf(-1) }
    var mouth by remember { mutableIntStateOf(-1) }
    var hair by remember { mutableIntStateOf(0) }
    Prompt(host, "اجعل الوجه ${target.first}")
    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(230.dp)) {
            val c = center; val rad = size.minDimension * 0.42f
            val hairCol = listOf(Color(0xFF5D4037), Color(0xFFFFB703), Color(0xFFE63946), Color(0xFF212121))[hair]
            drawArc(hairCol, 180f, 180f, true, Offset(c.x - rad * 1.05f, c.y - rad * 1.12f), Size(rad * 2.1f, rad * 1.5f))
            drawCircle(Color(0xFFFFD6A5), rad, c)
            drawCircle(Color(0xFFFF8FA3).copy(alpha = 0.5f), rad * 0.13f, Offset(c.x - rad * 0.55f, c.y + rad * 0.15f))
            drawCircle(Color(0xFFFF8FA3).copy(alpha = 0.5f), rad * 0.13f, Offset(c.x + rad * 0.55f, c.y + rad * 0.15f))
            drawCircle(Color(0xFFE8A87C), rad * 0.08f, Offset(c.x, c.y + rad * 0.05f))
            listOf(-0.38f, 0.38f).forEach { dx ->
                val e = Offset(c.x + rad * dx, c.y - rad * 0.22f)
                when (eyes) {
                    0 -> drawArc(Ink, 200f, 140f, false, e - Offset(rad * 0.15f, rad * 0.05f), Size(rad * 0.3f, rad * 0.22f), style = Stroke(rad * 0.06f, cap = StrokeCap.Round))
                    1 -> { drawCircle(Ink, rad * 0.08f, e); drawLine(Ink, e + Offset(-rad * 0.15f, -rad * 0.2f + (if (dx < 0) 0f else -rad * 0.08f)), e + Offset(rad * 0.15f, -rad * 0.2f + (if (dx < 0) -rad * 0.08f else 0f)), rad * 0.04f) }
                    2 -> { drawCircle(Color.White, rad * 0.15f, e); drawCircle(Ink, rad * 0.07f, e) }
                    3 -> drawLine(Ink, e - Offset(rad * 0.13f, 0f), e + Offset(rad * 0.13f, 0f), rad * 0.06f, StrokeCap.Round)
                    else -> drawCircle(Color(0x33000000), rad * 0.1f, e)
                }
            }
            val m = Offset(c.x, c.y + rad * 0.45f)
            when (mouth) {
                0 -> drawArc(Color(0xFFB23A48), 10f, 160f, false, m - Offset(rad * 0.35f, rad * 0.25f), Size(rad * 0.7f, rad * 0.45f), style = Stroke(rad * 0.07f, cap = StrokeCap.Round))
                1 -> drawArc(Color(0xFFB23A48), 190f, 160f, false, m - Offset(rad * 0.3f, -rad * 0.02f), Size(rad * 0.6f, rad * 0.35f), style = Stroke(rad * 0.07f, cap = StrokeCap.Round))
                2 -> drawOval(Color(0xFFB23A48), m - Offset(rad * 0.13f, rad * 0.12f), Size(rad * 0.26f, rad * 0.3f))
                else -> drawLine(Color(0x33000000), m - Offset(rad * 0.2f, 0f), m + Offset(rad * 0.2f, 0f), rad * 0.05f)
            }
        }
    }
    @Composable fun Picker(label: String, opts: List<String>, sel: Int, onSel: (Int) -> Unit) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.width(70.dp), fontWeight = FontWeight.Black, color = Ink)
            opts.forEachIndexed { i, o ->
                Text(o, Modifier.padding(horizontal = 4.dp).size(58.dp).clip(CircleShape).background(if (sel == i) Color(0xFFFFD166) else Color.White).bouncyClick { onSel(i) }.padding(top = 8.dp), fontSize = 28.sp, textAlign = TextAlign.Center)
            }
        }
    }
    fun check(e: Int, m: Int) {
        if (e < 0 || m < 0) return
        if (e == target.second.first && m == target.second.second) r.win(null) else r.miss()
    }
    Picker("العينان", listOf("😊", "😢", "😲", "😴"), eyes) { eyes = it; check(it, mouth) }
    Picker("الفم", listOf("🙂", "🙁", "😮"), mouth) { mouth = it; check(eyes, it) }
    Picker("الشعر", listOf("🟤", "🟡", "🔴", "⚫"), hair) { hair = it }
}

// 11 ── Simple addition with pictures
@Composable
private fun AddGame(host: GameHost) = Rounds(host, "الجمع ➕") { r ->
    val a = remember { (1..3 + host.level).random() }
    val b = remember { (1..3).random() }
    val e = remember { listOf("🍎", "⭐", "🎈", "🐥", "🍓").random() }
    Prompt(host, "كم المجموع؟", say = "${NUM_AR[a]} زائد ${NUM_AR[b]} يساوي كم؟")
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Text(e.repeat(a), fontSize = 34.sp, modifier = Modifier.popIn())
        Text("  ➕  ", fontSize = 30.sp, fontWeight = FontWeight.Black, color = Ink)
        Text(e.repeat(b), fontSize = 34.sp, modifier = Modifier.popIn(200))
    }
    val opts = remember { (listOf(a + b) + (2..9).filter { it != a + b }.shuffled().take(2)).shuffled() }
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(bottom = 30.dp)) {
        opts.forEach { n -> BigOption("$n", size = 96) { host.say(NUM_AR[n]); if (n == a + b) r.win(null) else r.miss() } }
    }
}
