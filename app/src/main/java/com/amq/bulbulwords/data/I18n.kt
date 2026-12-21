package com.amq.bulbulwords.data

import android.content.Context

/**
 * The app's texts are written in Arabic in the code; this turns them into English when [Settings.lang] is English.
 * Every [com.amq.bulbulwords.ui.Text] and every spoken text goes through [tr], so the home screen switch changes
 * the whole app. The texts live in assets/i18n/en.tsv; the same rules are in tools/voice/i18n.js.
 */
object I18n {
    private val exact = HashMap<String, String>()
    private class Template(val rx: Regex, val en: String, val size: Int)
    private var templates: List<Template> = emptyList()
    private val words by lazy { HashMap<String, String>().apply { WordRepo.everything.forEach { putIfAbsent(it.ar, it.en); putIfAbsent(bare(it.ar), it.en) } } }
    private val cache = java.util.concurrent.ConcurrentHashMap<String, String>()

    private val ARABIC = Regex("[\u0621-\u064A\u0671-\u06D3]")
    private val SLOT = Regex("\\{(l|=)?(\\d)\\}")
    private val AFTER_THE = Regex("\\bthe (\\w+ )?$", RegexOption.IGNORE_CASE)
    private val SENTENCE = Regex("(?<=[!؟.،:]) ")

    val english: Boolean get() = Settings.lang == Lang.EN
    fun hasArabic(s: String) = ARABIC.containsMatchIn(s)

    fun init(context: Context) {
        val list = ArrayList<Template>()
        context.assets.open("i18n/en.tsv").bufferedReader().forEachLine { line ->
            val tab = line.indexOf('\t')
            if (tab <= 0 || line[0] == '#') return@forEachLine
            val ar = line.substring(0, tab); val en = line.substring(tab + 1).trim()
            if ("{}" in ar) {
                val parts = ar.split("{}")
                list.add(Template(Regex(parts.joinToString("(.+?)") { Regex.escape(it) }), en, parts.sumOf { it.length }))
            } else exact[ar] = en
        }
        templates = list.sortedByDescending { it.size } // the most specific template wins
    }

    /** [s] in the current language. Texts without a translation come back unchanged. */
    fun tr(s: String): String {
        if (!english || !hasArabic(s)) return s
        cache[s]?.let { return it }
        val out = find(s) ?: s
        if (out == s) android.util.Log.w("I18n", "No English for: $s")
        if (cache.size > 3000) cache.clear()
        cache[s] = out
        return out
    }

    private fun find(s: String): String? {
        exact[s]?.let { return it }
        // Emoji, numbers and spaces around the text stay as they are.
        // The bare text on its own beats a sentence pattern ("أطعم بلبل 🐦" is a title, not "أطعم بلبل {}").
        val first = s.indexOfFirst { it.isLetter() }; val last = s.indexOfLast { it.isLetter() }
        if (first >= 0) exact[s.substring(first, last + 1)]?.let { return s.substring(0, first) + it + s.substring(last + 1).replace('؟', '?').replace('،', ',') }
        whole(s)?.let { return it }
        // First keep the closing mark ("أحسنت!"), then try without it ("صباح الخير" + "!").
        val a = s.indexOfFirst { it.isLetter() }
        for (marks in listOf("!؟.،…:)", "")) {
            val b = s.indexOfLast { it.isLetter() || it in '\u064B'..'\u0655' || it in marks }
            if (a < 0 || b < a || (a == 0 && b == s.lastIndex)) continue
            whole(s.substring(a, b + 1))?.let { return s.substring(0, a) + it + s.substring(b + 1).replace('؟', '?').replace('،', ',') }
        }
        val parts = s.split(SENTENCE)
        if (parts.size < 2) return null
        return parts.map { if (hasArabic(it)) find(it) ?: return null else it }.joinToString(" ")
    }

    private fun whole(s: String): String? {
        exact[s]?.let { return it }
        for (t in templates) t.rx.matchEntire(s)?.let { m -> return fill(t.en, m.groupValues) }
        words[s]?.let { return it }
        return bare(s).let { exact[it] ?: words[it] }
    }

    /** Without "the" on any word: undoes arDef. */
    private fun bare(s: String) = s.split(' ').joinToString(" ") { it.removePrefix("ال") }

    private fun fill(en: String, args: List<String>): String {
        val out = StringBuilder(); var at = 0
        for (m in SLOT.findAll(en)) {
            out.append(en, at, m.range.first); at = m.range.last + 1
            val raw = args[m.groupValues[2].toInt()]
            if (m.groupValues[1] == "=") { out.append(raw); continue }
            var v = if (hasArabic(raw)) find(raw) ?: raw else raw
            if (m.groupValues[1] == "l" && v.length > 1 && !v[1].isUpperCase()) v = v.replaceFirstChar { it.lowercaseChar() }
            if (AFTER_THE.containsMatchIn(out)) v = v.removePrefix("the ").removePrefix("The ")
            out.append(v)
        }
        return out.append(en, at, en.length).toString()
    }
}
