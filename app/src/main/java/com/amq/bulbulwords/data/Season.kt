package com.amq.bulbulwords.data

import java.time.LocalDate

enum class Season(val emoji: String, val greeting: String) {
    NONE("", ""),
    RAMADAN("🌙", "رمضان كريم!"),
    EID("🎉", "عيد سعيد!"),
    WINTER("❄️", "الشتاء جميل!"),
    BIRTHDAY("🎂", "عيد ميلاد سعيد!"),
}

/** Picks a theme from the date, offline. Hijri dates come from the ICU Islamic calendar (API 24+). */
object Seasons {
    /** For testing from the parent area: forces a season. */
    var override: Season? = null

    fun current(today: LocalDate = LocalDate.now()): Season {
        override?.let { return it }
        val bd = Settings.birthday
        if (bd.length == 5 && today.toString().endsWith(bd)) return Season.BIRTHDAY
        try {
            val cal = android.icu.util.IslamicCalendar()
            cal.calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            val m = cal.get(android.icu.util.Calendar.MONTH) // 0-based: 8 = Ramadan, 9 = Shawwal, 11 = Dhu al-Hijjah
            val d = cal.get(android.icu.util.Calendar.DAY_OF_MONTH)
            if (m == 8) return Season.RAMADAN
            if ((m == 9 && d <= 3) || (m == 11 && d in 10..13)) return Season.EID
        } catch (_: Throwable) {}
        if (today.monthValue == 12 || today.monthValue <= 2) return Season.WINTER
        return Season.NONE
    }
}
