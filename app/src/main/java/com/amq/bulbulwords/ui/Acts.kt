package com.amq.bulbulwords.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.amq.bulbulwords.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.Speaker
import com.amq.bulbulwords.games.Ink
import com.amq.bulbulwords.ui.motion.bouncyClick
import com.amq.bulbulwords.ui.motion.floating
import com.amq.bulbulwords.ui.motion.popIn

/** A free-play activity (instrument, sound board, drawing tool, nest...). No score, no rounds. */
class ActDef(
    val id: String,
    val title: String,
    val emoji: String,
    val color: Color,
    val content: @Composable (ActCtx) -> Unit,
)

class ActCtx(val speaker: Speaker, val accent: Color, val onBack: () -> Unit, val open: (ActDef) -> Unit = {})

/** A full-screen frame for activities: big back button, title, optional actions, and a soft coloured background. */
@Composable
fun ActFrame(
    ctx: ActCtx,
    title: String,
    bg: Brush = Brush.verticalGradient(listOf(ctx.accent.copy(alpha = 0.28f), Color(0xFFFFF8EC))),
    actions: @Composable RowScope.() -> Unit = {},
    titleColor: Color = Ink,
    content: @Composable BoxScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(bg)) {
        TopBar(title, ctx.accent, ctx.onBack, titleColor, actions)
        Box(Modifier.weight(1f).fillMaxWidth(), content = content)
    }
}

@Composable
fun TopBar(title: String, accent: Color, onBack: () -> Unit, titleColor: Color = Ink, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(accent).bouncyClick(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) { Text("➜", fontSize = 26.sp, color = Color.White, fontWeight = FontWeight.Black) }
        Spacer(Modifier.width(10.dp))
        Text(title, Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.Black, color = titleColor, maxLines = 1)
        actions()
    }
}

/** One big picture card in a menu. */
class MenuItem(val emoji: String, val title: String, val color: Color, val badge: String? = null, val onClick: () -> Unit)

/** Big picture cards, no reading needed. Optional section headers via [sections]. */
@Composable
fun PictureMenu(sections: List<Pair<String?, List<MenuItem>>>, minTile: Int = 150, modifier: Modifier = Modifier) {
    val w = LocalConfiguration.current.screenWidthDp - 24
    val cols = (w / minTile).coerceIn(2, 6)
    LazyVerticalGrid(
        GridCells.Fixed(cols),
        modifier.fillMaxSize().padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        sections.forEach { (header, items) ->
            if (header != null) item(span = { GridItemSpan(maxLineSpan) }) {
                Text(header, Modifier.padding(top = 8.dp), fontSize = 21.sp, fontWeight = FontWeight.Black, color = Ink)
            }
            itemsIndexed(items) { i, m -> MenuCard(m, i) }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun MenuCard(m: MenuItem, index: Int = 0, height: Int = 150) {
    Box(
        Modifier.fillMaxWidth().height(height.dp).popIn(index * 35).clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(m.color, m.color.copy(alpha = 0.62f))))
            .bouncyClick(onClick = m.onClick),
    ) {
        // soft bubble decoration
        Box(Modifier.size(90.dp).align(Alignment.TopStart).padding(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.15f)))
        Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(m.emoji, fontSize = (height * 0.34f).sp, modifier = Modifier.floating(4f, 2000 + (index % 5) * 230, index * 40))
            Text(m.title, fontSize = 17.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 19.sp)
        }
        if (m.badge != null) Text(
            m.badge, Modifier.align(Alignment.TopEnd).padding(8.dp).clip(RoundedCornerShape(50)).background(Color.White).padding(horizontal = 7.dp, vertical = 2.dp),
            fontSize = 11.sp, fontWeight = FontWeight.Black, color = Ink,
        )
    }
}
