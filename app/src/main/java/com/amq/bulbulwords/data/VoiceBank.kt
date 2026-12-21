package com.amq.bulbulwords.data

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import java.io.File
import java.util.zip.CRC32

/**
 * Recorded voices that replace text-to-speech.
 *
 * Every spoken text has a fixed file name: `<lang>_<crc32 of the normalized text>`, for example
 * `ar_1a2b3c4d.mp3`. Put the recording in `app/src/main/assets/voice/` with that name and the app plays it
 * instead of the robot voice. The full list of texts and their file names is `voice/VOICES.csv` in the repo.
 *
 * A sentence with no recording of its own is built from pieces that have one (fewest pieces win), so
 * "اضرب الأسد" plays `اضرب` then `الأسد`. If any piece is missing, the whole sentence falls back to TTS.
 */
object VoiceBank {
    private const val DIR = "voice"
    private val EXT = listOf("mp3", "ogg", "m4a", "wav")
    private var files: Map<String, String> = emptyMap() // key -> asset path
    private val heard = HashSet<String>()
    private var heardFile: File? = null

    fun init(context: Context) {
        files = try {
            context.assets.list(DIR).orEmpty().mapNotNull { n ->
                val dot = n.lastIndexOf('.')
                if (dot > 0 && n.substring(dot + 1).lowercase() in EXT) n.substring(0, dot) to "$DIR/$n" else null
            }.toMap()
        } catch (_: Exception) { emptyMap() }
        // Debug builds only; release builds keep no log.
        val debug = context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
        heardFile = if (debug) File(context.filesDir, "voice_heard.tsv") else null
        try { heardFile?.takeIf { it.exists() }?.forEachLine { heard.add(it.substringBefore("\t")) } } catch (_: Exception) {}
    }

    /** Same rule as tools/voice/build_catalog.js: letters, marks and digits only, single spaces, lowercase. */
    fun normalize(text: String): String =
        text.replace(Regex("\\s+"), " ").replace(Regex("[^\\p{L}\\p{M}\\p{N} ]"), " ")
            .replace(Regex(" +"), " ").trim().lowercase()

    fun key(text: String, lang: Lang): String {
        val crc = CRC32(); crc.update(normalize(text).toByteArray(Charsets.UTF_8))
        return "${tag(lang)}_" + String.format("%08x", crc.value)
    }

    private fun tag(lang: Lang) = if (lang == Lang.EN) "en" else "ar"

    /** Asset paths to play in order, or null when the text is not fully recorded. */
    fun plan(text: String, lang: Lang): List<String>? {
        if (files.isEmpty()) return null
        files[key(text, lang)]?.let { return listOf(it) }
        val tokens = normalize(text).split(' ').filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null
        val n = tokens.size
        // best[i] = fewest pieces covering tokens[0 until i]
        val best = IntArray(n + 1) { Int.MAX_VALUE }; best[0] = 0
        val from = IntArray(n + 1); val path = arrayOfNulls<String>(n + 1)
        for (i in 1..n) for (j in 0 until i) {
            if (best[j] == Int.MAX_VALUE || best[j] + 1 >= best[i]) continue
            val p = files[key(tokens.subList(j, i).joinToString(" "), lang)] ?: continue
            best[i] = best[j] + 1; from[i] = j; path[i] = p
        }
        if (best[n] == Int.MAX_VALUE) return null
        val out = ArrayList<String>(); var i = n
        while (i > 0) { out.add(path[i]!!); i = from[i] }
        return out.reversed()
    }

    /** Keeps a list of everything the app actually said (files/voice_heard.tsv), to catch any text not in the catalog. */
    fun noteHeard(text: String, lang: Lang, recorded: Boolean) {
        if (heardFile == null) return
        val k = key(text, lang)
        if (!heard.add(k)) return
        try { heardFile?.appendText("$k\t${tag(lang)}\t${if (recorded) "recorded" else "tts"}\t${text.replace('\t', ' ').replace('\n', ' ')}\n") } catch (_: Exception) {}
    }

    // ── Playback ──
    private var player: MediaPlayer? = null
    private val queue = ArrayDeque<Pair<String, Boolean>>()
    private var ctx: Context? = null

    fun play(context: Context, paths: List<String>, append: Boolean, slow: Boolean) {
        ctx = context.applicationContext
        if (!append) stop()
        paths.forEach { queue.addLast(it to slow) }
        if (player == null) next()
    }

    private fun next() {
        val c = ctx ?: return
        val (p, slow) = queue.removeFirstOrNull() ?: return
        try {
            c.assets.openFd(p).use { fd ->
                val mp = MediaPlayer()
                mp.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                mp.prepare()
                if (slow) try { mp.playbackParams = PlaybackParams().setSpeed(0.7f) } catch (_: Exception) {}
                mp.setOnCompletionListener { it.release(); if (player === it) player = null; next() }
                player = mp
                mp.start()
            }
        } catch (_: Exception) { player = null; next() }
    }

    fun stop() {
        queue.clear()
        player?.let { try { it.stop() } catch (_: Exception) {}; it.release() }
        player = null
    }
}
