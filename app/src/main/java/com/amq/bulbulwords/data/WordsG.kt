package com.amq.bulbulwords.data

private fun w(id: String, emoji: String, ar: String, en: String, sound: String? = null) =
    Word(id = id, cat = Category.TOYS, emoji = emoji, ar = ar, en = en, sound = sound)

/** Toys: a new category, every toy with its own little sound. */
val WORDS_TOYS: List<Word> = listOf(
    w("to_doll", "🪆", "دمية", "Doll", "تك تك"),
    w("to_ball", "⚽", "كرة", "Ball", "بوم بوم"),
    w("to_blocks", "🧱", "مكعبات", "Blocks", "طق طق"),
    w("to_car", "🏎️", "سيارة لعبة", "Toy car", "فروووم"),
    w("to_kite", "🪁", "طائرة ورقية", "Kite", "ووووش"),
    w("to_teddy", "🧸", "دب", "Teddy bear", "أحبك"),
    w("to_robot", "🤖", "روبوت", "Robot", "بيب بوب"),
    w("to_train", "🚂", "قطار لعبة", "Toy train", "تشو تشو"),
    w("to_yoyo", "🪀", "يويو", "Yo-yo", "زززز"),
    w("to_puzzle", "🧩", "بازل", "Puzzle", "كليك"),
    w("to_drum", "🥁", "طبلة", "Drum", "دم دم"),
    w("to_balloon", "🎈", "بالون", "Balloon", "بوب"),
    w("to_dice", "🎲", "نرد", "Dice", "ترررر"),
    w("to_rocket", "🚀", "صاروخ", "Rocket", "ووووش"),
)
