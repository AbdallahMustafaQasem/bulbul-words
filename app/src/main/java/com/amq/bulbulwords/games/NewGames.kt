package com.amq.bulbulwords.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.Fx
import com.amq.bulbulwords.data.Season
import com.amq.bulbulwords.data.Seasons
import com.amq.bulbulwords.data.Sounds
import com.amq.bulbulwords.ui.GameDef
import com.amq.bulbulwords.ui.motion.bouncyClick
import com.amq.bulbulwords.ui.motion.floating
import com.amq.bulbulwords.ui.motion.hop
import com.amq.bulbulwords.ui.motion.popIn
import com.amq.bulbulwords.ui.motion.pulse
import com.amq.bulbulwords.ui.motion.rememberClock
import com.amq.bulbulwords.ui.motion.wiggle
import kotlin.math.sin

private val LANTERN = GameDef("lantern", "زيّن فانوس رمضان", "🏮", Color(0xFF6A0DAD)) { LanternGame(it) }
private val TREE = GameDef("wintertree", "زيّن شجرة الشتاء", "🌲", Color(0xFF2D6A4F)) { WinterTreeGame(it) }
private val ICEFISH = GameDef("icefish", "صيد الشتاء", "🎣", Color(0xFF1565C0)) { FishingGame(it, winter = true) }
private val EIDIYA = GameDef("eidiya", "العيدية", "💰", Color(0xFFD4A017)) { EidiyaGame(it) }
private val CAKE = GameDef("cake", "كعكة عيد الميلاد", "🎂", Color(0xFFFF7EB6)) { CakeGame(it) }

/** Season games: the current season's games come first, the rest stay playable all year. */
fun seasonGames(): List<GameDef> {
    val first = when (Seasons.current()) {
        Season.RAMADAN -> listOf(LANTERN, EIDIYA)
        Season.EID -> listOf(EIDIYA, LANTERN)
        Season.WINTER -> listOf(TREE, ICEFISH)
        Season.BIRTHDAY -> listOf(CAKE)
        Season.NONE -> emptyList()
    }
    return first + (listOf(LANTERN, TREE, ICEFISH, EIDIYA, CAKE) - first.toSet())
}

private fun DrawScopeLantern(s: androidx.compose.ui.graphics.drawscope.DrawScope, glow: Float, gems: List<Color>, t: Float) = with(s) {
    val w = size.width; val h = size.height; val cx = w / 2
    // glow
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE066).copy(alpha = 0.25f + glow * 0.5f), Color.Transparent), Offset(cx, h * 0.55f), w * 0.6f), w * 0.6f, Offset(cx, h * 0.55f))
    // ring and cap
    drawCircle(Color(0xFFD4A017), w * 0.05f, Offset(cx, h * 0.06f), style = Stroke(w * 0.015f))
    drawPath(Path().apply { moveTo(cx - w * 0.2f, h * 0.22f); lineTo(cx, h * 0.1f); lineTo(cx + w * 0.2f, h * 0.22f); close() }, Color(0xFFD4A017))
    // body
    val body = Path().apply { moveTo(cx - w * 0.22f, h * 0.22f); lineTo(cx + w * 0.22f, h * 0.22f); lineTo(cx + w * 0.3f, h * 0.55f); lineTo(cx + w * 0.2f, h * 0.85f); lineTo(cx - w * 0.2f, h * 0.85f); lineTo(cx - w * 0.3f, h * 0.55f); close() }
    drawPath(body, Brush.verticalGradient(listOf(Color(0xFFFFF3B0).copy(alpha = 0.4f + glow * 0.6f), Color(0xFFFFB703).copy(alpha = 0.4f + glow * 0.6f))))
    drawPath(body, Color(0xFFB8860B), style = Stroke(w * 0.018f))
    // flame
    val f = 1f + sin(t * 9) * 0.08f
    if (glow > 0.05f) drawOval(Color(0xFFFF7F11), Offset(cx - w * 0.04f, h * 0.5f - h * 0.08f * f), Size(w * 0.08f, h * 0.14f * f))
    drawLine(Color(0xFFB8860B), Offset(cx, h * 0.22f), Offset(cx, h * 0.85f), w * 0.01f)
    drawRoundRect(Color(0xFFD4A017), Offset(cx - w * 0.24f, h * 0.85f), Size(w * 0.48f, h * 0.06f), CornerRadius(12f))
    // gem slots
    val slots = listOf(0.3f to 0.3f, 0.7f to 0.3f, 0.25f to 0.55f, 0.75f to 0.55f, 0.32f to 0.78f, 0.68f to 0.78f, 0.5f to 0.18f, 0.5f to 0.88f)
    slots.forEachIndexed { i, (x, y) ->
        val c = gems.getOrNull(i)
        if (c != null) { drawCircle(c, w * 0.045f, Offset(w * x, h * y)); drawCircle(Color.White.copy(alpha = 0.6f), w * 0.015f, Offset(w * x - w * 0.012f, h * y - w * 0.012f)) }
        else drawCircle(Color(0x55000000), w * 0.03f, Offset(w * x, h * y), style = Stroke(3f))
    }
}

@Composable
private fun LanternGame(host: GameHost) {
    val gems = remember { mutableStateListOf<Color>() }
    Rounds(host, "زيّن فانوس رمضان 🏮") { r ->
        val opts = remember { COLORS.shuffled().take(host.choices.coerceAtLeast(3)) }
        val target = remember { opts.random() }
        val t = rememberClock()
        Prompt(host, "ضع الجوهرة ذات اللون ${target.name}", target.emoji)
        Box(Modifier.weight(1f).fillMaxWidth().padding(8.dp).clip(RoundedCornerShape(28.dp)).background(Brush.verticalGradient(listOf(Color(0xFF1A1446), Color(0xFF3B2A7A)))), contentAlignment = Alignment.Center) {
            Text("🌙", fontSize = 44.sp, modifier = Modifier.align(Alignment.TopStart).padding(14.dp).floating())
            Text("✨", fontSize = 26.sp, modifier = Modifier.align(Alignment.TopEnd).padding(20.dp).pulse())
            val glow by animateFloatAsState(gems.size / 8f, label = "glow")
            Canvas(Modifier.fillMaxSize(0.8f)) { DrawScopeLantern(this, glow, gems, t) }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            opts.forEach { c ->
                Box(Modifier.size(70.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color.White, c.color, c.color))).bouncyClick(sound = false) {
                    host.say(c.name)
                    if (c == target) { gems.add(c.color); Sounds.playFx(Fx.MAGIC); r.win(null) } else r.miss()
                })
            }
        }
    }
}

@Composable
private fun WinterTreeGame(host: GameHost) {
    val balls = remember { mutableStateListOf<Color>() }
    Rounds(host, "زيّن شجرة الشتاء 🌲") { r ->
        val opts = remember { COLORS.shuffled().take(host.choices.coerceAtLeast(3)) }
        val target = remember { opts.random() }
        val t = rememberClock()
        Prompt(host, "علّق الكرة ذات اللون ${target.name}", target.emoji)
        Box(Modifier.weight(1f).fillMaxWidth().padding(8.dp).clip(RoundedCornerShape(28.dp)).background(Brush.verticalGradient(listOf(Color(0xFFB3E5FC), Color(0xFFE3F2FD), Color.White))), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height; val cx = w / 2
                for (i in 0 until 30) { val x = (i * 73 % 100) / 100f * w; val y = ((i * 41 % 100) / 100f * h + t * 40 * (1 + i % 3)) % h; drawCircle(Color.White, 4f + i % 3, Offset(x, y)) }
                drawRect(Color(0xFF795548), Offset(cx - w * 0.05f, h * 0.78f), Size(w * 0.1f, h * 0.12f))
                listOf(Triple(0.2f, 0.42f, 0.32f), Triple(0.38f, 0.6f, 0.26f), Triple(0.55f, 0.8f, 0.2f)).forEachIndexed { k, (top, bot, half) ->
                    drawPath(Path().apply { moveTo(cx, h * (top - 0.08f)); lineTo(cx + w * (half + 0.08f), h * bot); lineTo(cx - w * (half + 0.08f), h * bot); close() }, if (k % 2 == 0) Color(0xFF2D6A4F) else Color(0xFF40916C))
                }
                drawCircle(Color(0xFFFFD60A), w * 0.04f, Offset(cx, h * 0.11f))
                val slots = listOf(0.5f to 0.3f, 0.4f to 0.4f, 0.6f to 0.42f, 0.33f to 0.56f, 0.66f to 0.58f, 0.45f to 0.66f, 0.28f to 0.76f, 0.72f to 0.76f)
                slots.forEachIndexed { i, (x, y) ->
                    val c = balls.getOrNull(i)
                    if (c != null) { drawCircle(c, w * 0.04f, Offset(w * x, h * y)); drawCircle(Color.White.copy(alpha = 0.7f), w * 0.012f, Offset(w * x - w * 0.012f, h * y - w * 0.012f)) }
                }
                if (balls.size == 8) for (i in 0 until 12) { val a = i / 12f * 6.28f + t; drawCircle(Color(0xFFFFF176).copy(alpha = 0.6f + 0.4f * sin(t * 6 + i)), 6f, Offset(cx + kotlin.math.cos(a) * w * 0.25f, h * 0.5f + sin(a) * h * 0.25f)) }
            }
            Text("⛄", fontSize = 50.sp, modifier = Modifier.align(Alignment.BottomStart).padding(10.dp).wiggle(true, 5f, 1500))
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            opts.forEach { c ->
                Box(Modifier.size(70.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color.White, c.color, c.color))).bouncyClick(sound = false) {
                    host.say(c.name)
                    if (c == target) { balls.add(c.color); Sounds.playFx(Fx.TRIANGLE); r.win(null) } else r.miss()
                })
            }
        }
    }
}

@Composable
private fun EidiyaGame(host: GameHost) = Rounds(host, "العيدية 💰") { r ->
    val kids = listOf("👦" to "أخاك", "👧" to "أختك", "👶" to "الصغير", "🧒" to "صديقك")
    val who = remember { kids.random() }
    val n = remember { (1..(3 + host.level * 2)).random() }
    var given by remember { mutableIntStateOf(0) }
    Prompt(host, "أعطِ ${who.second} ${NUM_AR[n]} ${if (n in 3..10) "دنانير" else "دينار"}", who.first)
    Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
        Box(contentAlignment = Alignment.Center) {
            Text("✉️", fontSize = 130.sp, modifier = Modifier.hop(given, 16f))
            Text("$given", fontSize = 40.sp, fontWeight = FontWeight.Black, color = Ink, modifier = Modifier.offset(y = 10.dp))
        }
        Text(who.first, fontSize = 60.sp, modifier = Modifier.floating())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(6) { Text("🪙", fontSize = 48.sp, modifier = Modifier.bouncyClick(sound = false) { if (given < 10) { given++; Sounds.playFx(Fx.COIN); host.say(NUM_AR[given]) } }) }
        }
    }
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        Text("↩️", fontSize = 40.sp, modifier = Modifier.clip(CircleShape).background(Color.White).bouncyClick { given = 0 }.padding(12.dp))
        Text("أعطِ ✔", Modifier.clip(RoundedCornerShape(50)).background(host.accent).bouncyClick {
            if (given == n) { Sounds.playFx(Fx.CHEER); host.say("شكرًا! عيد سعيد"); r.win(null) } else { r.miss(); given = 0 }
        }.padding(horizontal = 36.dp, vertical = 14.dp), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
    }
}

@Composable
private fun CakeGame(host: GameHost) = Rounds(host, "كعكة عيد الميلاد 🎂") { r ->
    val n = remember { (2..(4 + host.level)).random() }
    val out = remember { mutableStateListOf<Int>() }
    val t = rememberClock()
    Prompt(host, if (out.size < n) "انفخ الشموع! المس كل شمعة" else "كم شمعة أطفأت؟")
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                (0 until n).forEach { i ->
                    val off = i in out
                    Column(Modifier.bouncyClick(enabled = !off, sound = false) { out.add(i); Sounds.playFx(Fx.WIND, 0.6f); host.say(NUM_AR[out.size]) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (off) "💨" else "🔥", fontSize = 30.sp, modifier = if (off) Modifier.popIn() else Modifier.wiggle(true, 6f, 400 + i * 50))
                        Box(Modifier.size(16.dp, 60.dp).clip(RoundedCornerShape(6.dp)).background(COLORS[i % COLORS.size].color))
                    }
                }
            }
            Box(Modifier.size(260.dp, 70.dp).clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).background(Color(0xFFFFC8DD)))
            Box(Modifier.size(300.dp, 90.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF8D5524)))
        }
    }
    if (out.size == n) {
        val opts = remember { (listOf(n) + (1..8).filter { it != n }.shuffled().take(2)).shuffled() }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(bottom = 20.dp)) {
            opts.forEach { k ->
                Text("$k", Modifier.size(84.dp).clip(CircleShape).background(Color.White).bouncyClick { if (k == n) { Sounds.playFx(Fx.APPLAUSE); r.win(null) } else r.miss() }.padding(top = 8.dp), fontSize = 44.sp, fontWeight = FontWeight.Black, color = Ink, textAlign = TextAlign.Center)
            }
        }
    }
}
