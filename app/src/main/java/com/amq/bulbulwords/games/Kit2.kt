package com.amq.bulbulwords.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.amq.bulbulwords.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.Category
import com.amq.bulbulwords.data.Lang
import com.amq.bulbulwords.data.Settings
import com.amq.bulbulwords.data.Word
import com.amq.bulbulwords.data.WordRepo
import com.amq.bulbulwords.ui.motion.bouncyClick
import com.amq.bulbulwords.ui.motion.pulse
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What a round gets: report a right answer (with the word, for stickers) or a miss. */
class RoundScope(val round: Int, val win: (Word?) -> Unit, val miss: () -> Unit, val host: GameHost)

/**
 * Runs [rounds] rounds. Each round's [body] is composed fresh (its remembered state resets). A win on the first
 * try scores; a miss never ends the game.
 */
@Composable
fun Rounds(host: GameHost, title: String, rounds: Int = GameHost.ROUNDS, pauseMs: Long = 1000, body: @Composable ColumnScope.(RoundScope) -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var first by remember(round) { mutableStateOf(true) }
    var done by remember(round) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    GameFrame(host, title, round, score) {
        key(round) {
            body(RoundScope(round, win = { w ->
                if (done) return@RoundScope
                done = true
                host.correct(if (first) w else null)
                if (first) score++
                val s = score
                scope.launch {
                    delay(pauseMs)
                    if (round + 1 >= rounds) host.finish(s, rounds) else round++
                }
            }, miss = { if (!done) { first = false; host.wrong() } }, host = host))
        }
    }
}

/** The spoken instruction with a replay button. Says it when the round starts. */
@Composable
fun Prompt(host: GameHost, text: String, emoji: String? = null, say: String = text, lang: Lang = Lang.FUSHA, delayMs: Long = 400) {
    LaunchedEffect(text) { delay(delayMs); host.speaker.sayText(say, lang) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha = 0.85f)).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(host.accent).bouncyClick { host.speaker.sayText(say, lang) }, contentAlignment = Alignment.Center) {
            Text("🔊", fontSize = 26.sp)
        }
        Spacer(Modifier.width(10.dp))
        Text(text, Modifier.weight(1f), fontSize = 22.sp, fontWeight = FontWeight.Black, color = Ink, textAlign = TextAlign.Start)
        if (emoji != null) Pic(emoji, 48.dp, Modifier.pulse())
    }
}

/** Words with real emoji (no hand-drawn pictures) from the host pool, falling back to all words. */
/** Words with an emoji picture. In a mixed game only things that can follow "the": no actions or feelings. */
fun GameHost.emojiPool(): List<Word> = pool
    .let { p -> p.filter { it.cat != Category.ACTIONS && it.cat != Category.FEELINGS }.ifEmpty { p } }
    .filter { !it.emoji.startsWith("draw:") && !it.emoji.startsWith("txt:") }.ifEmpty { WordRepo.of(null).filter { !it.emoji.startsWith("draw:") } }
fun GameHost.say(text: String) = speaker.sayText(text, Lang.FUSHA)
fun wordsOf(vararg c: Category) = c.flatMap { WordRepo.of(it) }.filter { !it.emoji.startsWith("draw:") }
/** An English word inside a sentence: "Give me the orange". Keeps TV and French fries. */
fun String.inSentence() = if (length > 1 && !this[1].isUpperCase() && !startsWith("French")) replaceFirstChar { it.lowercaseChar() } else this
fun Word.label() = text(Settings.lang)

/** Arabic colour names used across games. */
data class NamedColor(val name: String, val color: Color, val emoji: String)
val COLORS = listOf(
    NamedColor("أحمر", Color(0xFFE63946), "🔴"), NamedColor("أزرق", Color(0xFF1E88E5), "🔵"), NamedColor("أخضر", Color(0xFF2EAD5B), "🟢"),
    NamedColor("أصفر", Color(0xFFFFC300), "🟡"), NamedColor("برتقالي", Color(0xFFFF7F11), "🟠"), NamedColor("بنفسجي", Color(0xFF8E44AD), "🟣"),
    NamedColor("وردي", Color(0xFFFF7EB6), "🌸"), NamedColor("بني", Color(0xFF8D5524), "🟤"),
)
val NUM_AR = listOf("صفر", "واحد", "اثنان", "ثلاثة", "أربعة", "خمسة", "ستة", "سبعة", "ثمانية", "تسعة", "عشرة")

/** Tracks where drop targets are on screen, for drag-and-drop games. */
class DropZones {
    val rects = HashMap<Int, Rect>()
    fun at(p: Offset): Int? = rects.entries.firstOrNull { it.value.inflate(24f).contains(p) }?.key
}

fun Modifier.dropZone(zones: DropZones, id: Int): Modifier = this.onGloballyPositioned { zones.rects[id] = it.boundsInRoot() }

/** Play areas that mix touch positions with placed items: x always grows to the right, in both languages. */
@Composable
fun LtrField(content: @Composable () -> Unit) = androidx.compose.runtime.CompositionLocalProvider(
    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr, content = content,
)

/** Three or four big picture choices in a row/grid. */
@Composable
fun Choices(items: List<Word>, size: Int = 130, onPick: (Word) -> Unit) {
    val rows = items.chunked(if (items.size == 4) 2 else items.size)
    androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                r.forEach { w -> PictureCard(w.emoji, w.label(), Color.White, size.dp) { onPick(w) } }
            }
        }
    }
}
