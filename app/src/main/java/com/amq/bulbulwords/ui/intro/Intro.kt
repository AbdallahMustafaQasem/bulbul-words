package com.amq.bulbulwords.ui.intro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import com.amq.bulbulwords.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.Fx
import com.amq.bulbulwords.data.Settings
import com.amq.bulbulwords.data.Sounds
import com.amq.bulbulwords.data.Seasons
import com.amq.bulbulwords.ui.motion.Bulbul
import com.amq.bulbulwords.ui.motion.Mood
import com.amq.bulbulwords.ui.motion.bouncyClick
import com.amq.bulbulwords.ui.motion.floating
import com.amq.bulbulwords.ui.motion.popIn
import com.amq.bulbulwords.ui.motion.rememberClock
import com.amq.bulbulwords.ui.train.Locomotive
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A short train intro shown once per launch. Tap to skip. */
@Composable
fun IntroSplash(onDone: () -> Unit) {
    val x = remember { Animatable(if (com.amq.bulbulwords.data.I18n.english) -0.75f else 1.05f) }
    val clock = rememberClock()
    LaunchedEffect(Unit) {
        if (Settings.calm) { delay(600); onDone(); return@LaunchedEffect }
        Sounds.playFx(Fx.TOOT, 0.7f)
        launch { delay(400); Sounds.playFx(Fx.CHUGGA, 0.5f) }
        x.animateTo(if (com.amq.bulbulwords.data.I18n.english) 1.05f else -0.75f, tween(2300, easing = LinearEasing))
        onDone()
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF6EC6FF), Color(0xFFBDE7FF), Color(0xFFFFF3D6)))).bouncyClick(sound = false) { onDone() }) {
        Text("☁️", fontSize = 70.sp, modifier = Modifier.offset(30.dp, 90.dp).floating(10f, 3000))
        Text("☁️", fontSize = 50.sp, modifier = Modifier.align(Alignment.TopEnd).offset((-30).dp, 160.dp).floating(8f, 2600, 300))
        Column(Modifier.fillMaxWidth().align(Alignment.Center).offset(y = (-90).dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Bulbul(150.dp, Mood.WAVE, 2, Modifier.popIn())
            Spacer(Modifier.height(10.dp))
            Text("بلبل الكلمات", Modifier.popIn(250), fontSize = 46.sp, fontWeight = FontWeight.Black, color = Color.White,
                style = TextStyle(shadow = Shadow(Color(0xFF1565C0), blurRadius = 16f)))
        }
        BoxWithConstraints(Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(bottom = 90.dp)) {
            Box(Modifier.fillMaxWidth().height(10.dp).align(Alignment.BottomCenter).background(Color(0xFF8D6E63)))
            // Enters from the right and leaves on the left (right-to-left, like Arabic); the other way in English.
            Box(Modifier.align(androidx.compose.ui.AbsoluteAlignment.BottomLeft).graphicsLayer { translationX = x.value * constraints.maxWidth }) {
                Locomotive(150.dp, clock, Seasons.current(), {}, Mood.HAPPY)
            }
        }
    }
}
