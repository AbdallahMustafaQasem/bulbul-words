package com.amq.bulbulwords.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import java.time.LocalDate

/** A world the train travels through, unlocked by learning words. */
class Station(val id: Int, val name: String, val emoji: String, val needWords: Int, val sky: List<Color>, val ground: Color, val props: List<String>)

enum class ItemKind { COLOR, MODEL, DECO, WHISTLE, NEST }

/** Something the child can earn with stars: train paint, train shape, decorations, whistle sounds, nest furniture. */
class ShopItem(val id: String, val kind: ItemKind, val emoji: String, val name: String, val cost: Int, val color: Color = Color.Unspecified, val fx: Fx? = null)

class Reward(val emoji: String, val text: String)

/** Companion characters the child can pick to cheer in games. */
class Companion(val emoji: String, val name: String, val cheer: String)

val COMPANIONS = listOf(
    Companion("🐦", "بلبل", "تغريد! أحسنت!"),
    Companion("🐱", "قطقوطة", "مياو! رائع!"),
    Companion("🐻", "دبدوب", "أنت بطل!"),
    Companion("🐰", "أرنوب", "قفزة رائعة!"),
    Companion("🐸", "ضفدوع", "نقيق! ممتاز!"),
    Companion("🐘", "فيلو", "شاطر جدًا!"),
    Companion("🐧", "بطريق", "برافو!"),
    Companion("🤖", "روبو", "بيب بوب! صحيح!"),
)

/**
 * Child engagement state: Bulbul's growth, the train journey, earned items, surprises and sun stamps.
 * Everything is earned by learning, stored on the device, and never pressures the child.
 */
object Engage {
    private lateinit var p: SharedPreferences
    var version by mutableIntStateOf(0)
        private set

    fun init(c: Context) { p = c.getSharedPreferences("engage", Context.MODE_PRIVATE) }
    private fun bump() { version++ }

    val STATIONS = listOf(
        Station(0, "القرية", "🏡", 0, listOf(Color(0xFF8FD3FF), Color(0xFFD7F0FF)), Color(0xFF7BC96F), listOf("🌳", "🏠", "🌷", "🌲", "🏡", "🌻")),
        Station(1, "المزرعة", "🐄", 15, listOf(Color(0xFF9BE0FF), Color(0xFFFFF3C4)), Color(0xFF9BD770), listOf("🐄", "🐑", "🌾", "🐔", "🚜", "🐖")),
        Station(2, "البحر", "🌊", 35, listOf(Color(0xFF6EC6FF), Color(0xFFCFF4FF)), Color(0xFF3FA9F5), listOf("🐬", "⛵", "🐳", "🏝️", "🐠", "🦀")),
        Station(3, "الغابة", "🌴", 60, listOf(Color(0xFF7FD6A8), Color(0xFFE2FFD9)), Color(0xFF3E9C4B), listOf("🌴", "🐒", "🦜", "🌳", "🐘", "🦒")),
        Station(4, "الصحراء", "🏜️", 90, listOf(Color(0xFFFFC27A), Color(0xFFFFEBC4)), Color(0xFFE9C46A), listOf("🐪", "🌵", "🌴", "🏜️", "🦂", "⛺")),
        Station(5, "المدينة", "🏙️", 120, listOf(Color(0xFF9FB8FF), Color(0xFFE6ECFF)), Color(0xFF9AA5B1), listOf("🏢", "🚦", "🏬", "🚕", "🏫", "🏥")),
        Station(6, "الجبال الثلجية", "🏔️", 160, listOf(Color(0xFFB8D8FF), Color(0xFFF4FAFF)), Color(0xFFEFF6FF), listOf("🏔️", "🐻‍❄️", "⛄", "🌲", "🐧", "❄️")),
        Station(7, "الفضاء", "🚀", 200, listOf(Color(0xFF1B1446), Color(0xFF3B2A7A)), Color(0xFF6C5CE7), listOf("🪐", "🌟", "🛸", "🌙", "☄️", "👽")),
    )

    val SHOP = listOf(
        ShopItem("c_red", ItemKind.COLOR, "🔴", "أحمر", 0, Color(0xFFE63946)),
        ShopItem("c_blue", ItemKind.COLOR, "🔵", "أزرق", 3, Color(0xFF1E88E5)),
        ShopItem("c_green", ItemKind.COLOR, "🟢", "أخضر", 3, Color(0xFF2EAD5B)),
        ShopItem("c_yellow", ItemKind.COLOR, "🟡", "أصفر", 3, Color(0xFFFFB703)),
        ShopItem("c_purple", ItemKind.COLOR, "🟣", "بنفسجي", 5, Color(0xFF8E44AD)),
        ShopItem("c_orange", ItemKind.COLOR, "🟠", "برتقالي", 5, Color(0xFFFF7F11)),
        ShopItem("c_rainbow", ItemKind.COLOR, "🌈", "قوس قزح", 15, Color(0xFFFF4FA3)),
        ShopItem("m_steam", ItemKind.MODEL, "🚂", "قاطرة بخارية", 0),
        ShopItem("m_fast", ItemKind.MODEL, "🚄", "قطار سريع", 10),
        ShopItem("m_candy", ItemKind.MODEL, "🍭", "قطار الحلوى", 12),
        ShopItem("m_space", ItemKind.MODEL, "🚀", "قطار الفضاء", 20),
        ShopItem("d_stars", ItemKind.DECO, "⭐", "نجوم", 4),
        ShopItem("d_hearts", ItemKind.DECO, "❤️", "قلوب", 4),
        ShopItem("d_flowers", ItemKind.DECO, "🌸", "أزهار", 4),
        ShopItem("d_flags", ItemKind.DECO, "🚩", "أعلام", 6),
        ShopItem("d_lights", ItemKind.DECO, "💡", "أضواء", 8),
        ShopItem("w_classic", ItemKind.WHISTLE, "📯", "صفارة", 0, fx = Fx.WHISTLE),
        ShopItem("w_toot", ItemKind.WHISTLE, "🎺", "توت توت", 3, fx = Fx.TOOT),
        ShopItem("w_horn", ItemKind.WHISTLE, "📢", "بوق", 3, fx = Fx.HORN),
        ShopItem("w_cuckoo", ItemKind.WHISTLE, "🐦", "كوكو", 5, fx = Fx.CUCKOO),
        ShopItem("n_bed", ItemKind.NEST, "🛏️", "سرير", 3),
        ShopItem("n_lamp", ItemKind.NEST, "🪔", "مصباح", 3),
        ShopItem("n_plant", ItemKind.NEST, "🪴", "نبتة", 2),
        ShopItem("n_ball", ItemKind.NEST, "⚽", "كرة", 2),
        ShopItem("n_teddy", ItemKind.NEST, "🧸", "دبدوب", 4),
        ShopItem("n_frame", ItemKind.NEST, "🖼️", "لوحة", 4),
        ShopItem("n_books", ItemKind.NEST, "📚", "كتب", 3),
        ShopItem("n_guitar", ItemKind.NEST, "🎸", "جيتار", 6),
        ShopItem("n_rocket", ItemKind.NEST, "🚀", "صاروخ لعبة", 6),
        ShopItem("n_balloon", ItemKind.NEST, "🎈", "بالون", 2),
    )

    // ── Bulbul's growth ──
    fun learnedCount() = Progress.learned().size
    /** 0 chick 🐣, 1 young 🐥, 2 bird 🐦, 3 rainbow 🦜 (one stage every 25 words). */
    fun bulbulStage() = (learnedCount() / 25).coerceIn(0, 3)
    val STAGE_EMOJI = listOf("🐣", "🐥", "🐦", "🦜")

    // ── Journey ──
    fun unlockedStations() = STATIONS.count { learnedCount() >= it.needWords }
    var currentStation: Int
        get() = p.getInt("station", 0).coerceIn(0, unlockedStations() - 1)
        set(v) { p.edit().putInt("station", v).apply(); bump() }
    /** Highest station the child has already been congratulated for. */
    var celebratedStation: Int
        get() = p.getInt("celeb", 0)
        set(v) { p.edit().putInt("celeb", v).apply() }
    fun station() = STATIONS[currentStation]

    // ── Stars wallet ──
    fun spent() = p.getInt("spent", 0)
    fun wallet() = (Progress.stars() - spent()).coerceAtLeast(0)
    fun owned(): Set<String> = (p.getStringSet("owned", emptySet()) ?: emptySet()) + SHOP.filter { it.cost == 0 }.map { it.id }
    fun buy(item: ShopItem): Boolean {
        if (item.id in owned()) return true
        if (wallet() < item.cost) return false
        p.edit().putInt("spent", spent() + item.cost).putStringSet("owned", owned() + item.id).apply()
        bump(); return true
    }
    fun grant(id: String) { p.edit().putStringSet("owned", owned() + id).apply(); bump() }

    fun selected(kind: ItemKind): String = p.getString("sel_${kind.name}", null) ?: SHOP.first { it.kind == kind && it.cost == 0 }.id
    fun select(item: ShopItem) { p.edit().putString("sel_${item.kind.name}", item.id).apply(); bump() }
    fun trainColor(): Color = SHOP.first { it.id == selected(ItemKind.COLOR) }.color
    fun trainModel(): String = selected(ItemKind.MODEL)
    fun whistle(): Fx = SHOP.firstOrNull { it.id == selected(ItemKind.WHISTLE) }?.fx ?: Fx.WHISTLE
    fun decos(): Set<String> = p.getStringSet("decos", emptySet()) ?: emptySet()
    fun toggleDeco(id: String) { val s = decos().toMutableSet(); if (!s.remove(id)) s.add(id); p.edit().putStringSet("decos", s).apply(); bump() }
    fun nestItems(): Set<String> = owned().filter { it.startsWith("n_") }.toSet()

    // ── Visits, sun stamps and the daily gift ──
    private fun today() = LocalDate.now().toString()
    fun visits(): Set<String> = p.getStringSet("visits", emptySet()) ?: emptySet()
    /** Days since the previous visit (0 = already here today or first time). */
    var daysAway = 0
        private set
    fun markVisit() {
        val v = visits()
        if (today() !in v) {
            val last = v.maxOrNull()
            daysAway = if (last == null) 0 else (LocalDate.parse(last).until(LocalDate.now()).days)
            p.edit().putStringSet("visits", (v + today()).toSortedSet().toList().takeLast(60).toSet()).apply()
            bump()
        }
    }
    /** Sun stamps for the current week (Saturday start), as booleans for 7 days. */
    fun weekStamps(): List<Boolean> {
        val now = LocalDate.now()
        val back = (now.dayOfWeek.value + 1) % 7 // Saturday = 0
        val start = now.minusDays(back.toLong())
        return (0 until 7).map { start.plusDays(it.toLong()).toString() in visits() }
    }
    fun weeklyGiftReady() = weekStamps().count { it } >= 7 && p.getString("weekGift", "") != weekKey()
    private fun weekKey() = LocalDate.now().let { it.minusDays(((it.dayOfWeek.value + 1) % 7).toLong()).toString() }
    fun openWeeklyGift(): Reward { p.edit().putString("weekGift", weekKey()).apply(); Progress.addStars(10); bump(); return Reward("🏆", "هدية الأسبوع: 10 نجوم!") }

    fun dailyGiftReady() = p.getString("gift", "") != today()
    fun openDailyGift(): Reward {
        p.edit().putString("gift", today()).apply()
        val r = randomReward()
        bump(); return r
    }

    /** A small random reward: stars or a free item the child does not have yet. */
    fun randomReward(): Reward {
        val free = SHOP.filter { it.id !in owned() && it.cost in 1..5 }
        return if (free.isNotEmpty() && kotlin.random.Random.nextInt(3) > 0) {
            val it = free.random(); grant(it.id); Reward(it.emoji, "حصلت على: ${it.name}")
        } else { val n = (2..4).random(); Progress.addStars(n); Reward("⭐", "حصلت على $n نجوم!") }
    }

    // ── Game counters for surprises ──
    fun gamesPlayed() = p.getInt("games", 0)
    fun onGameFinished() { p.edit().putInt("games", gamesPlayed() + 1).apply(); bump() }
    /** A balloon floats over the train after every 3 games, until popped. */
    fun balloonReady() = gamesPlayed() >= 3 && gamesPlayed() / 3 > p.getInt("balloons", 0)
    fun popBalloon(): Reward { p.edit().putInt("balloons", gamesPlayed() / 3).apply(); return randomReward() }
    /** A gift box after every 5 games. */
    fun giftBoxReady() = gamesPlayed() >= 5 && gamesPlayed() / 5 > p.getInt("boxes", 0)
    fun openGiftBox(): Reward { p.edit().putInt("boxes", gamesPlayed() / 5).apply(); return randomReward() }

    /** Today's mystery game (double stars). */
    fun mysteryGameIndex(count: Int) = (LocalDate.now().toEpochDay() % count).toInt()
    fun mysteryDone() = p.getString("mystery", "") == today()
    fun markMysteryDone() { p.edit().putString("mystery", today()).apply(); bump() }

    // ── Surprise passenger ──
    fun passengers(): Set<String> = p.getStringSet("pass", emptySet()) ?: emptySet()
    fun addPassenger(emoji: String) { p.edit().putStringSet("pass", passengers() + emoji).apply(); bump() }

    // ── Tutorials ──
    fun seenTutorial(id: String) = p.getBoolean("tut_$id", false)
    fun markTutorial(id: String) { p.edit().putBoolean("tut_$id", true).apply() }

    // ── Collections ──
    fun badges(): Set<String> = Category.values().filter { c -> WordRepo.of(c).all { Progress.isMastered(it.id) } }.map { it.id }.toSet()
    fun shiny(): Set<String> = p.getStringSet("shiny", emptySet()) ?: emptySet()
    fun maybeShiny(wordId: String): Boolean {
        if (kotlin.random.Random.nextInt(6) != 0) return false
        p.edit().putStringSet("shiny", shiny() + wordId).apply(); bump(); return true
    }
}
