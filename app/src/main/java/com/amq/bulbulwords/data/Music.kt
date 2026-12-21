package com.amq.bulbulwords.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * A tiny real-time software synthesizer. One streaming [AudioTrack] mixes any number of voices, so many keys can
 * sound together (multi-touch instruments) with low latency. Every sound is generated in code: no audio files.
 */
object Synth {
    const val RATE = 22050
    private class Voice(val data: FloatArray, val gain: Float, var pos: Int = 0)

    private val voices = ArrayList<Voice>()
    private val lock = Any()
    @Volatile private var running = false
    @Volatile private var idleSince = 0L
    private var thread: Thread? = null

    /** Master gain for instruments and effects (0..1). */
    @Volatile var master = 0.9f

    /** False while the app is in the background: every sound (synth, music, speech, recordings) stays silent. */
    @Volatile var foreground = true

    fun play(data: FloatArray, gain: Float = 1f) {
        if (!foreground) return
        synchronized(lock) {
            if (voices.size > 24) voices.removeAt(0)
            voices.add(Voice(data, gain))
        }
        ensureRunning()
    }

    @Synchronized private fun ensureRunning() {
        idleSince = 0L
        if (running) return
        running = true
        thread = Thread({ loop() }, "synth").apply { priority = Thread.MAX_PRIORITY; start() }
    }

    /** Stops the audio device (app went to the background). It restarts by itself on the next sound. */
    fun shutdown() { running = false; synchronized(lock) { voices.clear() } }

    private fun loop() {
        val min = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val b = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
            )
            .setAudioFormat(
                AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
            )
            .setBufferSizeInBytes(maxOf(min, 2048))
            .setTransferMode(AudioTrack.MODE_STREAM)
        if (Build.VERSION.SDK_INT >= 26) b.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
        val track = try { b.build() } catch (_: Exception) { running = false; return }
        track.play()
        val n = 256
        val mix = FloatArray(n)
        val out = ShortArray(n)
        try {
            while (running) {
                java.util.Arrays.fill(mix, 0f)
                var any = false
                synchronized(lock) {
                    val it = voices.iterator()
                    while (it.hasNext()) {
                        val v = it.next()
                        val len = minOf(n, v.data.size - v.pos)
                        for (i in 0 until len) mix[i] += v.data[v.pos + i] * v.gain
                        v.pos += len
                        if (v.pos >= v.data.size) it.remove()
                        any = true
                    }
                }
                val m = master
                for (i in 0 until n) {
                    // soft clip keeps loud chords from crackling
                    val x = mix[i] * m
                    val y = if (x > 1f) 1f else if (x < -1f) -1f else x - x * x * x / 3f * 0.35f
                    out[i] = (y * 32000).toInt().toShort()
                }
                track.write(out, 0, n)
                if (!any) {
                    val now = System.currentTimeMillis()
                    if (idleSince == 0L) idleSince = now
                    else if (now - idleSince > 4000) break
                } else idleSince = 0L
            }
        } catch (_: Exception) {
        } finally {
            try { track.stop() } catch (_: Exception) {}
            track.release()
            synchronized(this) { running = false }
        }
    }
}

/** Instruments with a pitch. */
enum class Inst { PIANO, XYLO, BELL, MUSICBOX, GUITAR, HARP, FLUTE, PANFLUTE, SAX, HARMONICA, ACCORDION, BOTTLE, MEOW, FROG, ORGAN, BASS, MARIMBA }

/** Un-pitched percussion and sound effects. */
enum class Fx {
    KICK, SNARE, HIHAT, CYMBAL, COWBELL, TRIANGLE, BONGO_HI, BONGO_LO, CLAP, TOM_HI, TOM_LO, SHAKER, WOODBLOCK, TAMBOURINE,
    WHISTLE, TOOT, CHUGGA, LASER, BOING, JUMP, SLIDE_DOWN, SLIDE_UP, POP, THUNDER, DRIP, BUBBLES, SIREN, ROBOT, DOORBELL,
    HORN, PLANE, PHONE, TICK, MAGIC, COIN, ZAP, ROCKET, CUCKOO, DRUMROLL, APPLAUSE, SHUTTER, SPLASH, WIND, SNORE, KISS,
    SPRING, SWOOSH, CHEER, BURP, YAWN, HICCUP, TADA, WRONG_SOFT, STAR,
}

/** Generates (and caches) the sample data for every sound. */
object Sounds {
    private const val R = Synth.RATE
    private val cache = HashMap<String, FloatArray>()

    fun freq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    /** C major scale from middle C, as MIDI numbers: C D E F G A B C D E. */
    val SCALE = intArrayOf(60, 62, 64, 65, 67, 69, 71, 72, 74, 76, 77, 79)

    fun note(inst: Inst, midi: Int): FloatArray = synchronized(cache) {
        cache.getOrPut("${inst.name}$midi") { makeNote(inst, freq(midi)) }
    }

    fun fx(f: Fx): FloatArray = synchronized(cache) { cache.getOrPut(f.name) { makeFx(f) } }

    fun playNote(inst: Inst, midi: Int, gain: Float = 0.8f) = Synth.play(note(inst, midi), gain)
    fun playFx(f: Fx, gain: Float = 0.8f) = Synth.play(fx(f), gain)

    /** Warm up the cache off the main thread so the first tap has no delay. */
    fun preload(inst: Inst) = Thread { SCALE.forEach { note(inst, it) } }.start()

    private fun buf(sec: Double) = FloatArray((R * sec).toInt())
    private fun t(i: Int) = i.toDouble() / R

    private fun adsr(i: Int, n: Int, a: Double, d: Double, s: Double, rel: Double): Double {
        val x = t(i); val end = n.toDouble() / R
        val v = when {
            x < a -> x / a
            x < a + d -> 1 - (1 - s) * (x - a) / d
            else -> s
        }
        val left = end - x
        return if (left < rel) v * (left / rel) else v
    }

    private fun makeNote(inst: Inst, f: Double): FloatArray = when (inst) {
        Inst.PIANO -> buf(1.4).also { b ->
            for (i in b.indices) {
                val x = t(i); val e = exp(-x * 3.2) * minOf(1.0, x * 400)
                b[i] = (e * (sin(2 * PI * f * x) * 0.6 + sin(4 * PI * f * x) * 0.25 * exp(-x * 4) +
                    sin(6 * PI * f * x) * 0.1 * exp(-x * 6) + sin(8 * PI * f * x) * 0.05 * exp(-x * 8))).toFloat()
            }
        }
        Inst.XYLO, Inst.MARIMBA -> buf(0.9).also { b ->
            val k = if (inst == Inst.XYLO) 9.0 else 6.0
            for (i in b.indices) {
                val x = t(i); val e = exp(-x * k) * minOf(1.0, x * 800)
                b[i] = (e * (sin(2 * PI * f * x) * 0.75 + sin(2 * PI * f * 4.0 * x) * 0.2 * exp(-x * 25) +
                    sin(2 * PI * f * 10.0 * x) * 0.05 * exp(-x * 60))).toFloat()
            }
        }
        Inst.BELL -> buf(2.0).also { b ->
            for (i in b.indices) {
                val x = t(i); val e = exp(-x * 2.0) * minOf(1.0, x * 600)
                b[i] = (e * (sin(2 * PI * f * x) * 0.5 + sin(2 * PI * f * 2.76 * x) * 0.25 * exp(-x * 2) +
                    sin(2 * PI * f * 5.4 * x) * 0.15 * exp(-x * 4) + sin(2 * PI * f * 8.93 * x) * 0.08 * exp(-x * 7))).toFloat()
            }
        }
        Inst.MUSICBOX -> buf(1.2).also { b ->
            for (i in b.indices) {
                val x = t(i); val e = exp(-x * 4.5) * minOf(1.0, x * 900)
                b[i] = (e * (sin(4 * PI * f * x) * 0.6 + sin(2 * PI * f * 8 * x) * 0.15 * exp(-x * 10))).toFloat()
            }
        }
        Inst.GUITAR, Inst.HARP, Inst.BASS -> karplus(
            if (inst == Inst.BASS) f / 2 else f,
            if (inst == Inst.HARP) 2.2 else if (inst == Inst.BASS) 1.2 else 1.6,
            if (inst == Inst.HARP) 0.998 else 0.996,
        )
        Inst.FLUTE, Inst.PANFLUTE -> buf(0.9).also { b ->
            val rnd = Random(f.toInt())
            for (i in b.indices) {
                val x = t(i); val e = adsr(i, b.size, 0.06, 0.1, 0.8, 0.2)
                val vib = 1 + 0.006 * sin(2 * PI * 5.5 * x)
                val breath = (rnd.nextDouble() * 2 - 1) * (if (inst == Inst.PANFLUTE) 0.18 else 0.08)
                b[i] = (e * (sin(2 * PI * f * vib * x) * 0.7 + sin(4 * PI * f * x) * 0.12 + breath * 0.5)).toFloat() * 0.8f
            }
        }
        Inst.SAX -> buf(0.9).also { b ->
            for (i in b.indices) {
                val x = t(i); val e = adsr(i, b.size, 0.04, 0.12, 0.75, 0.2)
                val vib = 1 + 0.01 * sin(2 * PI * 5.0 * x) * minOf(1.0, x * 3)
                var v = 0.0
                for (h in 1..7) v += sin(2 * PI * f * vib * h * x) / h * (if (h % 2 == 0) 0.6 else 1.0)
                b[i] = (e * v * 0.38).toFloat()
            }
        }
        Inst.HARMONICA, Inst.ACCORDION -> buf(0.9).also { b ->
            for (i in b.indices) {
                val x = t(i); val e = adsr(i, b.size, 0.05, 0.1, 0.8, 0.18)
                val det = if (inst == Inst.ACCORDION) 1.006 else 1.003
                var v = 0.0
                for (h in 1..5) v += (sin(2 * PI * f * h * x) + sin(2 * PI * f * det * h * x)) / (h * 1.5)
                b[i] = (e * v * 0.28).toFloat()
            }
        }
        Inst.ORGAN -> buf(0.8).also { b ->
            for (i in b.indices) {
                val x = t(i); val e = adsr(i, b.size, 0.02, 0.05, 0.9, 0.12)
                b[i] = (e * (sin(2 * PI * f * x) * 0.5 + sin(4 * PI * f * x) * 0.3 + sin(8 * PI * f * x) * 0.15)).toFloat()
            }
        }
        Inst.BOTTLE -> buf(1.0).also { b ->
            val rnd = Random(3)
            for (i in b.indices) {
                val x = t(i); val e = exp(-x * 4) * minOf(1.0, x * 60)
                b[i] = (e * (sin(2 * PI * f * x) * 0.8 + (rnd.nextDouble() - 0.5) * 0.05 * exp(-x * 20))).toFloat()
            }
        }
        Inst.MEOW -> buf(0.55).also { b ->
            var ph = 0.0
            for (i in b.indices) {
                val x = t(i) / 0.55
                val ff = f * (1.0 + 0.35 * sin(PI * x)) // rises then falls: "mi-aaa-w"
                ph += 2 * PI * ff / R
                val e = sin(PI * x).pow(0.6)
                val formant = 1 + 0.6 * sin(PI * x * 2)
                b[i] = (e * (sin(ph) * 0.6 + sin(ph * 2) * 0.3 * formant + sin(ph * 3) * 0.12)).toFloat() * 0.8f
            }
        }
        Inst.FROG -> buf(0.45).also { b ->
            var ph = 0.0
            for (i in b.indices) {
                val x = t(i)
                val pulse = if (((x * 28).toInt() % 2) == 0) 1.0 else 0.35 // "rib-bit" pulses
                val ff = f * 0.5 * (1 + 0.15 * sin(2 * PI * 3 * x))
                ph += 2 * PI * ff / R
                val e = minOf(1.0, x * 40) * maxOf(0.0, 1 - x / 0.45)
                b[i] = (e * pulse * (if (sin(ph) > 0) 0.5 else -0.5) * 0.7 + e * sin(ph * 2) * 0.2).toFloat()
            }
        }
    }

    private fun karplus(f: Double, sec: Double, decay: Double): FloatArray {
        val b = buf(sec)
        val period = maxOf(2, (R / f).toInt())
        val rnd = Random(f.toInt())
        val ring = DoubleArray(period) { rnd.nextDouble() * 2 - 1 }
        var idx = 0
        for (i in b.indices) {
            val nx = (idx + 1) % period
            val v = ring[idx]
            ring[idx] = (ring[idx] + ring[nx]) * 0.5 * decay
            idx = nx
            b[i] = (v * 0.7 * minOf(1.0, (b.size - i) / 800.0)).toFloat()
        }
        return b
    }

    private fun sweep(sec: Double, f0: Double, f1: Double, vol: Double = 0.6, square: Boolean = false, exp2: Boolean = true): FloatArray {
        val b = buf(sec); var ph = 0.0
        for (i in b.indices) {
            val x = i.toDouble() / b.size
            val ff = if (exp2) f0 * (f1 / f0).pow(x) else f0 + (f1 - f0) * x
            ph += 2 * PI * ff / R
            val e = minOf(1.0, i / 200.0) * minOf(1.0, (b.size - i) / 600.0)
            val s = sin(ph)
            b[i] = (e * vol * (if (square) (if (s > 0) 0.6 else -0.6) else s)).toFloat()
        }
        return b
    }

    private fun noise(sec: Double, decay: Double, vol: Double = 0.6, lp: Double = 1.0, seed: Int = 1): FloatArray {
        val b = buf(sec); val rnd = Random(seed); var y = 0.0
        for (i in b.indices) {
            val x = t(i)
            y += lp * ((rnd.nextDouble() * 2 - 1) - y)
            b[i] = (y * vol * exp(-x * decay) * minOf(1.0, i / 30.0)).toFloat()
        }
        return b
    }

    private fun tones(vararg n: Pair<Double, Double>, inst: Inst = Inst.XYLO): FloatArray {
        val total = n.sumOf { it.second }
        val b = buf(total + 0.6)
        var off = 0
        for ((f, d) in n) {
            if (f > 0) {
                val s = makeNote(inst, f)
                for (i in s.indices) if (off + i < b.size) b[off + i] += s[i] * 0.7f
            }
            off += (d * R).toInt()
        }
        return b
    }

    private fun mixOf(vararg parts: FloatArray): FloatArray {
        val b = FloatArray(parts.maxOf { it.size })
        for (p in parts) for (i in p.indices) b[i] += p[i]
        return b
    }

    private fun makeFx(f: Fx): FloatArray = when (f) {
        Fx.KICK -> buf(0.45).also { b ->
            var ph = 0.0
            for (i in b.indices) { val x = t(i); ph += 2 * PI * (50 + 120 * exp(-x * 30)) / R; b[i] = (sin(ph) * exp(-x * 7) * 0.95).toFloat() }
        }
        Fx.SNARE -> mixOf(noise(0.25, 16.0, 0.55, 0.8), sweep(0.12, 220.0, 180.0, 0.3))
        Fx.HIHAT -> noise(0.09, 45.0, 0.35, 1.0, 7).also { hp(it) }
        Fx.CYMBAL -> noise(1.3, 2.6, 0.4, 1.0, 9).also { hp(it) }
        Fx.TAMBOURINE -> mixOf(noise(0.3, 10.0, 0.3, 1.0, 11).also { hp(it) }, noise(0.3, 14.0, 0.2, 1.0, 12).also { hp(it) })
        Fx.SHAKER -> noise(0.16, 18.0, 0.3, 0.9, 13).also { hp(it) }
        Fx.COWBELL -> buf(0.5).also { b ->
            for (i in b.indices) { val x = t(i); val e = exp(-x * 9); b[i] = (e * ((if (sin(2 * PI * 560 * x) > 0) 0.3 else -0.3) + (if (sin(2 * PI * 845 * x) > 0) 0.25 else -0.25))).toFloat() }
        }
        Fx.TRIANGLE -> buf(1.6).also { b ->
            for (i in b.indices) { val x = t(i); val e = exp(-x * 2.2); b[i] = (e * (sin(2 * PI * 2600 * x) * 0.3 + sin(2 * PI * 4100 * x) * 0.15)).toFloat() }
        }
        Fx.BONGO_HI, Fx.BONGO_LO, Fx.TOM_HI, Fx.TOM_LO -> buf(0.4).also { b ->
            val base = when (f) { Fx.BONGO_HI -> 420.0; Fx.BONGO_LO -> 300.0; Fx.TOM_HI -> 200.0; else -> 130.0 }
            var ph = 0.0
            for (i in b.indices) { val x = t(i); ph += 2 * PI * base * (1 + 0.5 * exp(-x * 40)) / R; b[i] = (sin(ph) * exp(-x * 11) * 0.85).toFloat() }
        }
        Fx.CLAP -> mixOf(noise(0.2, 25.0, 0.5, 0.7, 21), noise(0.2, 25.0, 0.4, 0.7, 22).let { shift(it, 0.012) }, noise(0.25, 18.0, 0.4, 0.7, 23).let { shift(it, 0.024) })
        Fx.WOODBLOCK -> buf(0.15).also { b -> for (i in b.indices) { val x = t(i); b[i] = (sin(2 * PI * 1100 * x) * exp(-x * 45) * 0.8).toFloat() } }
        Fx.WHISTLE -> buf(1.3).also { b ->
            val rnd = Random(4)
            for (i in b.indices) {
                val x = t(i); val e = adsr(i, b.size, 0.08, 0.1, 0.9, 0.3)
                val v = sin(2 * PI * 587 * x) * 0.35 + sin(2 * PI * 740 * x) * 0.3 + sin(2 * PI * 880 * x) * 0.25 + (rnd.nextDouble() - 0.5) * 0.12
                b[i] = (e * v).toFloat()
            }
        }
        Fx.TOOT -> tones(523.0 to 0.12, 0.0 to 0.06, 659.0 to 0.25, inst = Inst.SAX)
        Fx.CHUGGA -> mixOf(noise(0.12, 25.0, 0.35, 0.5, 31), shift(noise(0.12, 25.0, 0.25, 0.5, 32), 0.2))
        Fx.LASER -> sweep(0.35, 1800.0, 180.0, 0.45, square = true)
        Fx.BOING -> buf(0.6).also { b ->
            var ph = 0.0
            for (i in b.indices) { val x = t(i); ph += 2 * PI * (220 + 140 * sin(2 * PI * 9 * x) * exp(-x * 3)) / R; b[i] = (sin(ph) * exp(-x * 4) * 0.7).toFloat() }
        }
        Fx.JUMP -> sweep(0.22, 300.0, 900.0, 0.5, square = true)
        Fx.SLIDE_DOWN -> sweep(0.6, 1200.0, 200.0, 0.5)
        Fx.SLIDE_UP -> sweep(0.6, 200.0, 1200.0, 0.5)
        Fx.POP -> mixOf(sweep(0.08, 900.0, 300.0, 0.6), noise(0.05, 60.0, 0.3))
        Fx.THUNDER -> noise(2.2, 1.4, 0.9, 0.04, 41)
        Fx.DRIP -> sweep(0.12, 700.0, 1600.0, 0.6)
        Fx.BUBBLES -> {
            val b = buf(1.0)
            val rnd = Random(51)
            repeat(7) { k -> val s = sweep(0.08, 400.0 + rnd.nextInt(600), 1400.0 + rnd.nextInt(800), 0.4); val o = (k * 0.12 * R).toInt(); for (i in s.indices) if (o + i < b.size) b[o + i] += s[i] }
            b
        }
        Fx.SIREN -> buf(1.6).also { b ->
            var ph = 0.0
            for (i in b.indices) { val x = t(i); ph += 2 * PI * (if ((x * 2.5).toInt() % 2 == 0) 700.0 else 950.0) / R; b[i] = (sin(ph) * 0.45 * minOf(1.0, (b.size - i) / 800.0)).toFloat() }
        }
        Fx.ROBOT -> buf(0.9).also { b ->
            var ph = 0.0
            for (i in b.indices) { val x = t(i); val step = listOf(220.0, 330.0, 260.0, 440.0)[(x * 6).toInt() % 4]; ph += 2 * PI * step / R; b[i] = ((if (sin(ph) > 0) 0.35 else -0.35) * (0.6 + 0.4 * sin(2 * PI * 30 * x)) * minOf(1.0, (b.size - i) / 600.0)).toFloat() }
        }
        Fx.DOORBELL -> tones(659.0 to 0.45, 523.0 to 0.6, inst = Inst.BELL)
        Fx.HORN -> buf(0.6).also { b ->
            for (i in b.indices) { val x = t(i); val e = adsr(i, b.size, 0.02, 0.05, 0.9, 0.08); var v = 0.0; for (h in 1..6) v += sin(2 * PI * 330 * h * x) / h + sin(2 * PI * 415 * h * x) / h; b[i] = (e * v * 0.22).toFloat() }
        }
        Fx.PLANE -> mixOf(noise(1.8, 0.3, 0.35, 0.08, 61), sweep(1.8, 180.0, 260.0, 0.15))
        Fx.PHONE -> buf(1.2).also { b ->
            for (i in b.indices) { val x = t(i); val on = ((x * 20).toInt() % 2 == 0) && x % 0.6 < 0.4; b[i] = (if (on) (sin(2 * PI * 1000 * x) * 0.3 + sin(2 * PI * 1300 * x) * 0.2) else 0.0).toFloat() }
        }
        Fx.TICK -> mixOf(buf(0.06).also { b -> for (i in b.indices) b[i] = (sin(2 * PI * 2000 * t(i)) * exp(-t(i) * 80) * 0.6).toFloat() })
        Fx.MAGIC -> tones(784.0 to 0.06, 988.0 to 0.06, 1175.0 to 0.06, 1568.0 to 0.06, 1976.0 to 0.2, inst = Inst.BELL)
        Fx.COIN -> tones(988.0 to 0.08, 1319.0 to 0.3, inst = Inst.MUSICBOX)
        Fx.ZAP -> sweep(0.25, 2500.0, 60.0, 0.5, square = true)
        Fx.ROCKET -> mixOf(noise(1.5, 0.6, 0.5, 0.15, 71), sweep(1.5, 100.0, 600.0, 0.2))
        Fx.CUCKOO -> tones(659.0 to 0.3, 523.0 to 0.5, 0.0 to 0.2, 659.0 to 0.3, 523.0 to 0.5, inst = Inst.FLUTE)
        Fx.DRUMROLL -> buf(1.2).also { b ->
            val s = makeFx(Fx.SNARE)
            var o = 0; var k = 0
            while (o < b.size) { val g = 0.3 + 0.6 * o / b.size; for (i in s.indices) if (o + i < b.size) b[o + i] += s[i] * g.toFloat() * 0.6f; o += (R * 0.045).toInt(); k++ }
        }
        Fx.APPLAUSE -> buf(1.8).also { b ->
            val rnd = Random(81)
            repeat(70) { val c = noise(0.05, 60.0, 0.25, 0.7, rnd.nextInt()); val o = rnd.nextInt(b.size - c.size); for (i in c.indices) b[o + i] += c[i] }
            for (i in b.indices) b[i] *= minOf(1.0, (b.size - i) / 9000.0).toFloat()
        }
        Fx.SHUTTER -> mixOf(noise(0.05, 50.0, 0.5, 0.9, 91), shift(noise(0.08, 40.0, 0.4, 0.6, 92), 0.08))
        Fx.SPLASH -> noise(0.8, 4.0, 0.6, 0.35, 101)
        Fx.WIND -> buf(2.0).also { b -> val n = noise(2.0, 0.0, 0.5, 0.03, 111); for (i in b.indices) b[i] = (n[i] * (0.5 + 0.5 * sin(PI * t(i) / 2.0))).toFloat() }
        Fx.SNORE -> mixOf(noise(1.0, 0.0, 0.3, 0.05, 121).also { for (i in it.indices) it[i] *= sin(PI * t(i)).toFloat() }, sweep(1.0, 90.0, 70.0, 0.25, square = true).also { for (i in it.indices) it[i] *= sin(PI * t(i)).toFloat() })
        Fx.KISS -> mixOf(sweep(0.1, 1200.0, 2400.0, 0.4), noise(0.04, 80.0, 0.3))
        Fx.SPRING -> buf(0.7).also { b -> var ph = 0.0; for (i in b.indices) { val x = t(i); ph += 2 * PI * (400 + 300 * sin(2 * PI * 14 * x)) / R; b[i] = (sin(ph) * exp(-x * 4) * 0.5).toFloat() } }
        Fx.SWOOSH -> noise(0.35, 0.0, 0.5, 0.2, 131).also { for (i in it.indices) it[i] *= sin(PI * i / it.size).toFloat() }
        Fx.CHEER -> mixOf(makeFx(Fx.APPLAUSE), tones(523.0 to 0.12, 659.0 to 0.12, 784.0 to 0.12, 1047.0 to 0.4, inst = Inst.XYLO))
        Fx.BURP -> sweep(0.45, 110.0, 80.0, 0.5, square = true)
        Fx.YAWN -> sweep(1.2, 500.0, 220.0, 0.35).also { for (i in it.indices) it[i] *= sin(PI * i / it.size).toFloat() }
        Fx.HICCUP -> sweep(0.12, 400.0, 1100.0, 0.5)
        Fx.TADA -> tones(523.0 to 0.1, 659.0 to 0.1, 784.0 to 0.1, 1047.0 to 0.6, inst = Inst.SAX)
        Fx.WRONG_SOFT -> tones(392.0 to 0.12, 330.0 to 0.25, inst = Inst.MARIMBA)
        Fx.STAR -> tones(1319.0 to 0.05, 1568.0 to 0.05, 2093.0 to 0.25, inst = Inst.BELL)
    }

    private fun hp(b: FloatArray) { var prev = 0f; var y = 0f; for (i in b.indices) { y = 0.85f * (y + b[i] - prev); prev = b[i]; b[i] = y } }
    private fun shift(b: FloatArray, sec: Double): FloatArray { val o = (sec * R).toInt(); return FloatArray(b.size + o).also { System.arraycopy(b, 0, it, o, b.size) } }
}

/** A melody: MIDI notes (0 = rest) with lengths in beats. */
class Song(
    val id: String,
    val title: String,
    val emoji: String,
    val bpm: Int,
    val notes: List<Pair<Int, Double>>,
    val inst: Inst = Inst.PIANO,
)

/** Background music: loops a song with a soft beat underneath. Respects [Settings.musicOn]. */
object Music {
    @Volatile private var gen = 0
    @Volatile var ducked = false
    @Volatile var current: String? = null
        private set

    private var paused: Triple<Song, Boolean, Float>? = null
    private var looping: Triple<Song, Boolean, Float>? = null

    /** App went to the background: stop the loop but remember it. */
    fun pause() { val l = looping; stop(); paused = l }
    /** App came back: start the remembered loop again. */
    fun resume() { val p = paused ?: return; paused = null; playLoop(p.first, p.second, p.third) }

    fun playLoop(song: Song, beat: Boolean = true, gain: Float = 0.32f) {
        if (current == song.id) return
        stop()
        if (!Synth.foreground) { paused = Triple(song, beat, gain); return }
        looping = Triple(song, beat, gain)
        if (!Settings.musicOn || Settings.calm) return
        val my = ++gen
        current = song.id
        Thread {
            try {
                val beatMs = 60000.0 / song.bpm
                while (gen == my) {
                    var beatPos = 0.0
                    for ((n, len) in song.notes) {
                        if (gen != my) return@Thread
                        val g = if (ducked) gain * 0.3f else gain
                        if (n > 0) Synth.play(Sounds.note(song.inst, n), g)
                        if (beat) {
                            // a gentle kick on every beat and a hi-hat on the off-beat
                            var b = beatPos
                            val end = beatPos + len
                            var waited = 0.0
                            while (b < end - 1e-6) {
                                val nextBeat = Math.floor(b * 2 + 1e-6) / 2 + 0.5
                                val stepEnd = minOf(nextBeat, end)
                                if (abs(b - Math.round(b)) < 1e-6) Synth.play(Sounds.fx(Fx.KICK), g * 0.6f)
                                else if (abs(b * 2 - Math.round(b * 2)) < 1e-6) Synth.play(Sounds.fx(Fx.HIHAT), g * 0.5f)
                                val ms = ((stepEnd - b) * beatMs).toLong()
                                Thread.sleep(ms); waited += stepEnd - b
                                b = stepEnd
                                if (gen != my) return@Thread
                            }
                        } else Thread.sleep((len * beatMs).toLong())
                        beatPos += len
                    }
                }
            } catch (_: InterruptedException) {}
        }.apply { isDaemon = true; start() }
    }

    fun stop() { gen++; current = null; looping = null; paused = null }

    /** Plays a song once (instrument "listen" mode). [onNote] gets each note index as it sounds. */
    fun playOnce(song: Song, inst: Inst = song.inst, tempo: Float = 1f, onNote: (Int) -> Unit = {}, onDone: () -> Unit = {}): () -> Unit {
        stop()
        val my = ++gen
        Thread {
            try {
                val beatMs = 60000.0 / (song.bpm * tempo)
                song.notes.forEachIndexed { i, (n, len) ->
                    if (gen != my) return@Thread
                    if (n > 0) { Sounds.playNote(inst, n); onNote(i) }
                    Thread.sleep((len * beatMs).toLong())
                }
                if (gen == my) onDone()
            } catch (_: InterruptedException) {}
        }.apply { isDaemon = true; start() }
        return { if (gen == my) gen++ }
    }
}

/** Melodies: our own tunes plus traditional public-domain children's melodies (notes written by hand). */
object Songs {
    private fun s(vararg p: Pair<Int, Double>) = p.toList()
    private const val C = 60; private const val D = 62; private const val E = 64; private const val F = 65
    private const val G = 67; private const val A = 69; private const val B = 71; private const val C2 = 72
    private const val D2 = 74; private const val E2 = 76

    /** Bulbul's train tune (our own). */
    val TRAIN = Song("train", "لحن القطار", "🚂", 132, s(
        C to 0.5, E to 0.5, G to 0.5, E to 0.5, C to 0.5, E to 0.5, G to 1.0,
        A to 0.5, G to 0.5, F to 0.5, E to 0.5, D to 0.5, E to 0.5, C to 1.0,
        E to 0.5, G to 0.5, C2 to 0.5, G to 0.5, A to 0.5, G to 0.5, E to 1.0,
        F to 0.5, E to 0.5, D to 0.5, B - 12 to 0.5, C to 2.0,
    ), Inst.MUSICBOX)

    val HOME = Song("home", "لحن العش", "🪺", 92, s(
        E to 1.0, G to 1.0, A to 0.5, G to 0.5, E to 1.0, D to 1.0, E to 0.5, D to 0.5, C to 2.0,
        E to 1.0, G to 1.0, C2 to 1.0, B to 0.5, A to 0.5, G to 3.0, 0 to 1.0,
    ), Inst.MARIMBA)

    val PARTY = Song("party", "لحن الاحتفال", "🎉", 140, s(
        C to 0.5, C to 0.5, G to 0.5, G to 0.5, A to 0.5, C2 to 0.5, G to 1.0,
        F to 0.5, F to 0.5, E to 0.5, G to 0.5, D to 0.5, D to 0.5, C to 1.0,
    ), Inst.XYLO)

    val LIST = listOf(
        Song("twinkle", "النجمة الصغيرة", "⭐", 100, s(
            C to 1.0, C to 1.0, G to 1.0, G to 1.0, A to 1.0, A to 1.0, G to 2.0,
            F to 1.0, F to 1.0, E to 1.0, E to 1.0, D to 1.0, D to 1.0, C to 2.0,
            G to 1.0, G to 1.0, F to 1.0, F to 1.0, E to 1.0, E to 1.0, D to 2.0,
            G to 1.0, G to 1.0, F to 1.0, F to 1.0, E to 1.0, E to 1.0, D to 2.0,
            C to 1.0, C to 1.0, G to 1.0, G to 1.0, A to 1.0, A to 1.0, G to 2.0,
            F to 1.0, F to 1.0, E to 1.0, E to 1.0, D to 1.0, D to 1.0, C to 2.0,
        )),
        Song("lamb", "الخروف الصغير", "🐑", 110, s(
            E to 1.0, D to 1.0, C to 1.0, D to 1.0, E to 1.0, E to 1.0, E to 2.0,
            D to 1.0, D to 1.0, D to 2.0, E to 1.0, G to 1.0, G to 2.0,
            E to 1.0, D to 1.0, C to 1.0, D to 1.0, E to 1.0, E to 1.0, E to 1.0, E to 1.0,
            D to 1.0, D to 1.0, E to 1.0, D to 1.0, C to 4.0,
        )),
        Song("frere", "هل أنت نائم؟", "😴", 108, s(
            C to 1.0, D to 1.0, E to 1.0, C to 1.0, C to 1.0, D to 1.0, E to 1.0, C to 1.0,
            E to 1.0, F to 1.0, G to 2.0, E to 1.0, F to 1.0, G to 2.0,
            G to 0.5, A to 0.5, G to 0.5, F to 0.5, E to 1.0, C to 1.0, G to 0.5, A to 0.5, G to 0.5, F to 0.5, E to 1.0, C to 1.0,
            C to 1.0, G - 12 to 1.0, C to 2.0, C to 1.0, G - 12 to 1.0, C to 2.0,
        )),
        Song("ode", "نشيد الفرح", "🎶", 112, s(
            E to 1.0, E to 1.0, F to 1.0, G to 1.0, G to 1.0, F to 1.0, E to 1.0, D to 1.0,
            C to 1.0, C to 1.0, D to 1.0, E to 1.0, E to 1.5, D to 0.5, D to 2.0,
            E to 1.0, E to 1.0, F to 1.0, G to 1.0, G to 1.0, F to 1.0, E to 1.0, D to 1.0,
            C to 1.0, C to 1.0, D to 1.0, E to 1.0, D to 1.5, C to 0.5, C to 2.0,
        )),
        Song("bingo", "المزرعة", "🐄", 120, s(
            G to 1.0, G to 1.0, G to 1.0, D to 1.0, E to 1.0, E to 1.0, D to 2.0,
            B to 1.0, B to 1.0, A to 1.0, A to 1.0, G to 3.0, 0 to 1.0,
            D to 1.0, G to 1.0, G to 1.0, G to 1.0, D to 1.0, E to 1.0, E to 1.0, D to 2.0,
            B to 1.0, B to 1.0, A to 1.0, A to 1.0, G to 4.0,
        )),
        Song("london", "الجسر", "🌉", 116, s(
            G to 1.5, A to 0.5, G to 1.0, F to 1.0, E to 1.0, F to 1.0, G to 2.0,
            D to 1.0, E to 1.0, F to 2.0, E to 1.0, F to 1.0, G to 2.0,
            G to 1.5, A to 0.5, G to 1.0, F to 1.0, E to 1.0, F to 1.0, G to 2.0,
            D to 2.0, G to 2.0, E to 1.0, C to 3.0,
        )),
        Song("row", "القارب", "🚣", 100, s(
            C to 1.5, C to 1.5, C to 1.0, D to 0.5, E to 1.5, E to 1.0, D to 0.5, E to 1.0, F to 0.5, G to 3.0,
            C2 to 0.5, C2 to 0.5, C2 to 0.5, G to 0.5, G to 0.5, G to 0.5, E to 0.5, E to 0.5, E to 0.5, C to 0.5, C to 0.5, C to 0.5,
            G to 1.0, F to 0.5, E to 1.0, D to 0.5, C to 3.0,
        )),
        Song("lullaby", "نامي يا صغيرة", "🌙", 76, s(
            E to 1.0, E to 1.0, G to 3.0, E to 1.0, E to 1.0, G to 3.0,
            E to 1.0, G to 1.0, C2 to 2.0, B to 2.0, A to 2.0, A to 2.0, G to 2.0,
            D to 1.0, E to 1.0, F to 2.0, D to 2.0, D to 1.0, E to 1.0, F to 3.0,
            D to 1.0, F to 1.0, B to 1.0, A to 1.0, G to 2.0, B to 2.0, C2 to 4.0,
        ), Inst.MUSICBOX),
        TRAIN, PARTY,
    )

    val LULLABIES = listOf(LIST.first { it.id == "lullaby" }, LIST.first { it.id == "twinkle" }, HOME)
}
