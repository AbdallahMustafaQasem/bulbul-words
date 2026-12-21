package com.amq.bulbulwords

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.amq.bulbulwords.data.Progress
import com.amq.bulbulwords.data.Settings
import com.amq.bulbulwords.data.Speaker
import com.amq.bulbulwords.ui.App

class MainActivity : ComponentActivity() {
    private lateinit var speaker: Speaker

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Phones stay portrait; tablets (smallest width >= 600dp) rotate freely.
        requestedOrientation = if (resources.configuration.smallestScreenWidthDp < 600)
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        Settings.init(applicationContext)
        Progress.init(applicationContext)
        com.amq.bulbulwords.data.Engage.init(applicationContext)
        com.amq.bulbulwords.data.ParentLock.init(applicationContext)
        com.amq.bulbulwords.data.I18n.init(applicationContext)
        speaker = Speaker(applicationContext)
        com.amq.bulbulwords.data.Ads.init(applicationContext)
        setContent {
            val dir = if (com.amq.bulbulwords.data.I18n.english) LayoutDirection.Ltr else LayoutDirection.Rtl
            CompositionLocalProvider(LocalLayoutDirection provides dir) { App(speaker) }
        }
    }

    override fun onStart() {
        super.onStart()
        com.amq.bulbulwords.data.Synth.foreground = true
        com.amq.bulbulwords.data.Music.resume()
        com.amq.bulbulwords.data.Ads.onAppForegrounded(this)
    }

    override fun onStop() {
        com.amq.bulbulwords.data.Ads.onAppBackgrounded()
        // Silence everything in the background; the home loop comes back in onStart.
        com.amq.bulbulwords.data.Synth.foreground = false
        com.amq.bulbulwords.data.Music.pause()
        com.amq.bulbulwords.data.Synth.shutdown()
        if (::speaker.isInitialized) speaker.stop()
        super.onStop()
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }
}
