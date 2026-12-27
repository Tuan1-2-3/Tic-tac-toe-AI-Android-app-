package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.game.AiDifficulty
import com.example.game.GameOutcome
import com.example.game.PlayCategory
import com.example.game.Player

@Entity(tableName = "match_history")
data class MatchRecord(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val categoryName: String = PlayCategory.VS_AI.name,
  val difficultyName: String = AiDifficulty.OPTIMAL.name,
  val humanSymbol: String,
  val firstPlayer: String,
  val outcomeName: String,
  val moveCount: Int,
  val durationSeconds: Int = 0,
  val boardSnapshot: String,
  val winningLine: String?,
  val playedAtMillis: Long = System.currentTimeMillis(),
) {
  val category: PlayCategory
    get() = runCatching { PlayCategory.valueOf(categoryName) }.getOrDefault(PlayCategory.VS_AI)

  val difficulty: AiDifficulty
    get() = runCatching { AiDifficulty.valueOf(difficultyName) }.getOrDefault(AiDifficulty.OPTIMAL)

  val outcome: GameOutcome
    get() = runCatching { GameOutcome.valueOf(outcomeName) }.getOrDefault(GameOutcome.DRAW)

  val humanPlayer: Player
    get() = Player.fromSymbol(humanSymbol.firstOrNull() ?: 'X') ?: Player.X

  val winningIndices: List<Int>?
    get() = winningLine?.split(',')?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 3 }
}
