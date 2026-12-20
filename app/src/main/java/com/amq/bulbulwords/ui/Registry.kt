package com.amq.bulbulwords.ui

/**
 * Registries of every activity and game, grouped by wagon. Each list is filled by its phase's file:
 * music (instruments, song modes, sound boards), drawing tools, and the new game groups.
 */
val INSTRUMENTS: List<ActDef> by lazy { com.amq.bulbulwords.ui.music.instrumentActs() }
val SONG_MODES: List<ActDef> by lazy { com.amq.bulbulwords.ui.music.songActs() }
val SOUND_BOARDS: List<ActDef> by lazy { com.amq.bulbulwords.ui.music.soundActs() }
val DRAW_ACTS: List<ActDef> by lazy { com.amq.bulbulwords.ui.draw.drawActs() }

val FUN_GAMES: List<GameDef> by lazy { com.amq.bulbulwords.games.funGames() }
val LEARN_GAMES: List<GameDef> by lazy { com.amq.bulbulwords.games.learnGames() }
val PUZZLE_GAMES: List<GameDef> by lazy { com.amq.bulbulwords.games.puzzleGames() }
val SEASON_GAMES: List<GameDef> get() = com.amq.bulbulwords.games.seasonGames()
