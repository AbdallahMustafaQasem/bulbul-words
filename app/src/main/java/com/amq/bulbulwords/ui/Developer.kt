package com.amq.bulbulwords.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amq.bulbulwords.data.DevApp
import com.amq.bulbulwords.data.IconLoader
import com.amq.bulbulwords.data.Lang
import com.amq.bulbulwords.data.MoreApps
import com.amq.bulbulwords.data.Settings
import com.amq.bulbulwords.data.Sfx
import com.amq.bulbulwords.games.Ink

private const val DEV_NAME = "Syntax Error"

internal fun openStore(ctx: Context, pkg: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        try {
            ctx.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (_: Exception) { }
    }
}

private fun openStore(ctx: Context, app: DevApp) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(app.marketUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(app.storeUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) { }
    }
}

/**
 * Developer info: rate this app, and the developer's other apps loaded live from the apps API
 * (cached for offline). Shown inside the parent area only.
 */
@Composable
fun DeveloperScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val en = Settings.lang == Lang.EN
    androidx.activity.compose.BackHandler(onBack = onBack)
    var apps by remember { mutableStateOf(MoreApps.cached(ctx)) }
    var loading by remember { mutableStateOf(apps == null) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(reload) {
        failed = false
        runCatching { MoreApps.refresh(ctx) }
            .onSuccess { apps = it }
            .onFailure { if (apps == null) failed = true }
        loading = false
    }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF4361EE)).clickable { Sfx.tap(); onBack() },
                contentAlignment = Alignment.Center,
            ) { Text("➜", fontSize = 22.sp, color = Color.White) }
            Spacer(Modifier.width(12.dp))
            Text(if (en) "About the developer" else "عن المطوّر", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Ink)
        }

        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).padding(16.dp)) {
            Text(DEV_NAME, fontSize = 22.sp, fontWeight = FontWeight.Black, color = Ink)
            Spacer(Modifier.height(4.dp))
            Text(
                if (en) "Thanks for using Bulbul Words. If it helps your child, a rating helps other parents find it."
                else "شكراً لاستخدامك بلبل الكلمات. إذا أفاد طفلك فتقييمك يساعد أهالي آخرين على العثور عليه.",
                color = Ink.copy(alpha = 0.75f), fontSize = 14.sp,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (en) "⭐ Rate this app" else "⭐ قيّم التطبيق",
                    Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFFB703)).clickable { Sfx.tap(); openStore(ctx, ctx.packageName) }
                        .padding(horizontal = 18.dp, vertical = 11.dp),
                    color = Ink, fontWeight = FontWeight.Black, fontSize = 15.sp,
                )
            }
        }

        Text(if (en) "More apps by the developer" else "المزيد من تطبيقات المطوّر", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Ink)

        val live = apps.orEmpty().filter { it.live }
        val soon = apps.orEmpty().filter { !it.live }
        when {
            loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF4361EE))
            }
            failed -> Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (en) "Couldn't load the apps. Check your internet connection." else "تعذّر تحميل التطبيقات. تحقّق من اتصال الإنترنت.",
                    color = Ink.copy(alpha = 0.75f), fontSize = 14.sp, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    if (en) "Retry" else "إعادة المحاولة",
                    Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF4361EE)).clickable { Sfx.tap(); loading = true; reload++ }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                )
            }
            else -> {
                live.forEach { app -> DevAppCard(app, en) { Sfx.tap(); openStore(ctx, app) } }
                if (soon.isNotEmpty()) {
                    Text(if (en) "Coming soon" else "قريبًا", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Ink)
                    soon.forEach { app -> DevAppCard(app, en, onClick = null) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** A developer app in the parent area's card style; dimmed and not tappable while it is not on the store yet. */
@Composable
private fun DevAppCard(app: DevApp, en: Boolean, onClick: (() -> Unit)?) {
    val ctx = LocalContext.current
    val icon by produceState<Bitmap?>(null, app.icon) { value = IconLoader.load(ctx, app.icon) }
    Row(
        Modifier.fillMaxWidth().alpha(if (onClick == null) 0.6f else 1f).clip(RoundedCornerShape(22.dp)).background(Color.White)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x14000000)),
            contentAlignment = Alignment.Center,
        ) { icon?.let { Image(it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize()) } }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(app.name, fontSize = 17.sp, fontWeight = FontWeight.Black, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (app.description.isNotEmpty()) {
                Spacer(Modifier.height(3.dp))
                Text(app.description, fontSize = 13.sp, color = Ink.copy(alpha = 0.75f))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    onClick == null -> if (en) "Coming soon" else "قريبًا"
                    en -> "View on Google Play"
                    else -> "عرض في Google Play"
                },
                color = if (onClick == null) Ink.copy(alpha = 0.6f) else Color(0xFF4361EE), fontSize = 13.sp, fontWeight = FontWeight.Bold,
            )
        }
    }
}
