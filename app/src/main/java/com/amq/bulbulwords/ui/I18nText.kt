package com.amq.bulbulwords.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import com.amq.bulbulwords.data.I18n

/** The app's Text: shows [text] in the chosen language and turns the back / previous / next arrows to match. */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    style: TextStyle = LocalTextStyle.current,
) {
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val shown = when {
        ltr && I18n.english && text == "➡️" -> "⬅️"
        ltr && I18n.english && text == "⬅️" -> "➡️"
        else -> I18n.tr(text)
    }
    val m = if (ltr && text == "➜") modifier.graphicsLayer { scaleX = -1f } else modifier
    androidx.compose.material3.Text(
        shown, m, color = color, fontSize = fontSize, fontWeight = fontWeight, textAlign = textAlign,
        lineHeight = lineHeight, overflow = overflow, softWrap = softWrap, maxLines = maxLines, style = style,
    )
}
