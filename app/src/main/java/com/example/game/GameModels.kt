package com.example.game

enum class Player(val symbol: Char) {
  X('X'),
  O('O');

  fun opponent(): Player = if (this == X) O else X

  companion object {
    fun fromSymbol(c: Char): Player? =
      when (c) {
        'X' -> X
        'O' -> O
        else -> null
      }
  }
}

enum class PlayCategory {
  VS_AI,
  ONLINE,
  TWO_PLAYER;

  val isVsAi: Boolean
    get() = this == VS_AI

  val isOnline: Boolean
    get() = this == ONLINE
}

enum class AiDifficulty {
  EASY,
  MEDIUM,
  OPTIMAL,
}

enum class ThemeMode {
  LIGHT,
  DARK,
  SYSTEM,
}

enum class ColorPalette {
  DEFAULT,
  OCEAN,
  FOREST,
  LAVENDER,
  SUNSET,
  DYNAMIC,
}

enum class AppLanguage(val code: String) {
  VI("VI"),
  EN("EN"),
}

enum class ActiveScreen {
  TITLE,
  PLAYING,
  SETTINGS,
}

enum class GameOutcome {
  PLAYING,
  WIN_X,
  WIN_O,
  DRAW;

  val isFinished: Boolean
    get() = this != PLAYING
}

enum class ProjectedResult {
  WIN,
  DRAW,
  LOSE,
}

enum class InsightReason {
  READY,
  WIN_NOW,
  BLOCK_WIN,
  TAKE_CENTER,
  TAKE_CORNER,
  OPTIMAL_BALANCE,
  FORCED_DEFENSE,
  OPPORTUNISTIC,
  TWO_PLAYER_TURN,
}

data class AiInsight(
  val reason: InsightReason = InsightReason.READY,
  val row: Int = 0,
  val col: Int = 0,
  val nodesEvaluated: Int = 0,
  val elapsedMs: Long = 0L,
)

data class AiDecision(
  val cellIndex: Int,
  val insight: AiInsight,
)

data class MoveEvaluation(
  val cellIndex: Int,
  val score: Int,
  val result: ProjectedResult,
)

data class GameSettings(
  val language: AppLanguage = AppLanguage.VI,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val colorPalette: ColorPalette = ColorPalette.DEFAULT,
  val playCategory: PlayCategory = PlayCategory.VS_AI,
  val difficulty: AiDifficulty = AiDifficulty.OPTIMAL,
  val humanSymbol: Player = Player.X,
  val showHints: Boolean = false,
  val soundEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
)

data class DifficultyRecord(
  val wins: Int = 0,
  val draws: Int = 0,
  val losses: Int = 0,
) {
  val total: Int
    get() = wins + draws + losses
}

data class TrendPoint(
  val matchNumber: Int,
  val matchId: Long = 0L,
  val result: ProjectedResult = ProjectedResult.DRAW,
  val cumulativeWins: Int,
  val cumulativeDraws: Int,
  val cumulativeLosses: Int,
)

data class StatsSnapshot(
  val totalMatches: Int = 0,
  val aiMatches: Int = 0,
  val humanWins: Int = 0,
  val draws: Int = 0,
  val aiWins: Int = 0,
  val xWins: Int = 0,
  val oWins: Int = 0,
  val twoPlayerXWins: Int = 0,
  val twoPlayerDraws: Int = 0,
  val twoPlayerOWins: Int = 0,
  val onlineWins: Int = 0,
  val onlineDraws: Int = 0,
  val onlineLosses: Int = 0,
  val winRatePercent: Int = 0,
  val unbeatenRatePercent: Int = 0,
  val currentWinStreak: Int = 0,
  val bestWinStreak: Int = 0,
  val currentUnbeatenStreak: Int = 0,
  val bestUnbeatenStreak: Int = 0,
  val easyStats: DifficultyRecord = DifficultyRecord(),
  val mediumStats: DifficultyRecord = DifficultyRecord(),
  val optimalStats: DifficultyRecord = DifficultyRecord(),
) {
  fun forDifficulty(difficulty: AiDifficulty): DifficultyRecord =
    when (difficulty) {
      AiDifficulty.EASY -> easyStats
      AiDifficulty.MEDIUM -> mediumStats
      AiDifficulty.OPTIMAL -> optimalStats
    }
}

const val ORIGINAL_WEB_URL = "https://tic-tac-toe-ai-2.ai.studio/"
