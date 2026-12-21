package com.amq.bulbulwords.ui.music

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import com.amq.bulbulwords.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.ui.motion.bouncyClick
import com.amq.bulbulwords.ui.motion.rememberClock

/** Rainbow key colours, one per scale degree. */
val KeyColors = listOf(
    Color(0xFFFF595E), Color(0xFFFF924C), Color(0xFFFFCA3A), Color(0xFF8AC926),
    Color(0xFF52A675), Color(0xFF1982C4), Color(0xFF4267AC), Color(0xFF6A4C93),
    Color(0xFFFF7EB6), Color(0xFF00C2D1), Color(0xFFB5179E), Color(0xFFF77F00),
)

/** How note names are shown on keys. Shared by every instrument. */
object NoteNames {
    var mode by mutableStateOf(0) // 0 = دو ري مي, 1 = C D E, 2 = none
    private val solfege = listOf("دو", "ري", "مي", "فا", "صول", "لا", "سي")
    private val solfegeEn = listOf("Do", "Re", "Mi", "Fa", "Sol", "La", "Si")
    private val letters = listOf("C", "D", "E", "F", "G", "A", "B")
    fun of(midi: Int): String {
        val idx = listOf(0, 2, 4, 5, 7, 9, 11).indexOf(((midi % 12) + 12) % 12)
        if (idx < 0 || mode == 2) return ""
        return if (mode == 0) (if (com.amq.bulbulwords.data.I18n.english) solfegeEn else solfege)[idx] else letters[idx]
    }
}

@Composable
fun NoteNameToggle() {
    Box(
        Modifier.size(46.dp).clip(CircleShape).background(Color.White).bouncyClick { NoteNames.mode = (NoteNames.mode + 1) % 3 },
        contentAlignment = Alignment.Center,
    ) { Text(listOf(if (com.amq.bulbulwords.data.I18n.english) "Do" else "دو", "C", "∅")[NoteNames.mode], fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color(0xFF3B2F63)) }
}

/** Measures emoji/labels once and reuses them while drawing. */
class TextCache(private val m: TextMeasurer) {
    private val map = HashMap<String, TextLayoutResult>()
    fun get(text: String, size: Int, color: Color = Color.Unspecified, bold: Boolean = false): TextLayoutResult {
        val s = com.amq.bulbulwords.data.I18n.tr(text)
        return map.getOrPut("$s|$size|${color.value}|$bold") { m.measure(s, TextStyle(fontSize = size.sp, color = color, fontWeight = if (bold) FontWeight.Black else null)) }
    }
}

fun DrawScope.drawCentered(l: TextLayoutResult, c: Offset) = drawText(l, topLeft = Offset(c.x - l.size.width / 2f, c.y - l.size.height / 2f))

/**
 * A multi-touch playing surface. [rects] lays out the keys for the current size (later rects win when they
 * overlap, so put black keys last). Every finger plays the key it presses, and with [glide] sliding onto another
 * key plays that one too (strums, glissandos). [draw] paints key i; [glow] is 1 right after a hit and fades to 0.
 */
@Composable
fun KeysSurface(
    count: Int,
    rects: (Size) -> List<Rect>,
    modifier: Modifier = Modifier,
    glide: Boolean = true,
    hitTest: ((Offset, Size, List<Rect>) -> Int?)? = null,
    onHit: (Int) -> Unit,
    draw: DrawScope.(i: Int, r: Rect, glow: Float, t: Float, tc: TextCache) -> Unit,
) {
    val hits = remember(count) { LongArray(count) }
    val t = rememberClock()
    val measurer = rememberTextMeasurer()
    val tc = remember(measurer) { TextCache(measurer) }
    var layout by remember { mutableStateOf<List<Rect>>(emptyList()) }
    var sz by remember { mutableStateOf(Size.Zero) }
    Canvas(
        modifier.pointerInput(count) {
            awaitPointerEventScope {
                val on = HashMap<PointerId, Int>()
                while (true) {
                    val ev = awaitPointerEvent()
                    for (c in ev.changes) {
                        if (!c.pressed) { on.remove(c.id); continue }
                        val idx = hitTest?.invoke(c.position, sz, layout) ?: layout.indexOfLast { it.contains(c.position) }.takeIf { it >= 0 }
                        val prev = on[c.id]
                        val isNew = !c.previousPressed
                        if (idx != null && (isNew || (glide && idx != prev))) {
                            hits[idx] = System.nanoTime(); onHit(idx)
                        }
                        if (idx != null) on[c.id] = idx else on.remove(c.id)
                        c.consume()
                    }
                }
            }
        }
    ) {
        if (size != sz) { sz = size; layout = rects(size) }
        val now = System.nanoTime()
        t.let { }
        layout.forEachIndexed { i, r ->
            val g = (1f - (now - hits[i]) / 450_000_000f).coerceIn(0f, 1f)
            draw(i, r, g, t, tc)
        }
    }
}
