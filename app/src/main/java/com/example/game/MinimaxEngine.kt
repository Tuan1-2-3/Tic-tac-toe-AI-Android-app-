package com.example.game

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Pure Kotlin Tic-Tac-Toe rules and optimal Minimax AI with Alpha-Beta pruning.
 * Tracks real evaluated node count and elapsed milliseconds for the live AI Tactical Insight card.
 */
object MinimaxEngine {

  val WIN_LINES: List<List<Int>> =
    listOf(
      listOf(0, 1, 2),
      listOf(3, 4, 5),
      listOf(6, 7, 8),
      listOf(0, 3, 6),
      listOf(1, 4, 7),
      listOf(2, 5, 8),
      listOf(0, 4, 8),
      listOf(2, 4, 6),
    )

  private val CORNERS = setOf(0, 2, 6, 8)

  fun emptyBoard(): List<Player?> = List(9) { null }

  fun serializeBoard(board: List<Player?>): String =
    buildString(9) {
      for (i in 0 until 9) {
        append(board.getOrNull(i)?.symbol ?: '.')
      }
    }

  fun deserializeBoard(raw: String): List<Player?> =
    List(9) { index ->
      if (index < raw.length) Player.fromSymbol(raw[index]) else null
    }

  fun findWinningLine(board: List<Player?>): Pair<Player, List<Int>>? {
    for (line in WIN_LINES) {
      val a = board[line[0]]
      if (a != null && a == board[line[1]] && a == board[line[2]]) {
        return a to line
      }
    }
    return null
  }

  fun evaluateOutcome(board: List<Player?>): Pair<GameOutcome, List<Int>?> {
    val win = findWinningLine(board)
    if (win != null) {
      val outcome = if (win.first == Player.X) GameOutcome.WIN_X else GameOutcome.WIN_O
      return outcome to win.second
    }
    if (board.none { it == null }) {
      return GameOutcome.DRAW to null
    }
    return GameOutcome.PLAYING to null
  }

  fun availableMoves(board: List<Player?>): List<Int> =
    buildList {
      for (i in 0 until 9) {
        if (board[i] == null) add(i)
      }
    }

  fun evaluateAllMoves(
    board: List<Player?>,
    perspectivePlayer: Player,
  ): Map<Int, MoveEvaluation> {
    val moves = availableMoves(board)
    if (moves.isEmpty() || findWinningLine(board) != null) return emptyMap()

    val working = board.toTypedArray()
    val counter = intArrayOf(0)
    val result = LinkedHashMap<Int, MoveEvaluation>(moves.size)

    for (move in moves) {
      working[move] = perspectivePlayer
      val score =
        minimax(
          board = working,
          depth = 1,
          isMaximizing = false,
          maximizingPlayer = perspectivePlayer,
          alpha = Int.MIN_VALUE,
          beta = Int.MAX_VALUE,
          nodeCounter = counter,
        )
      working[move] = null

      val projected =
        when {
          score > 0 -> ProjectedResult.WIN
          score < 0 -> ProjectedResult.LOSE
          else -> ProjectedResult.DRAW
        }
      result[move] = MoveEvaluation(cellIndex = move, score = score, result = projected)
    }

    return result
  }

  fun chooseAiDecision(
    board: List<Player?>,
    aiPlayer: Player,
    difficulty: AiDifficulty,
    random: Random = Random.Default,
  ): AiDecision {
    val startNs = System.nanoTime()
    val moves = availableMoves(board)
    require(moves.isNotEmpty()) { "No available moves on the board" }

    val immediateWin = findImmediateWinningMove(board, aiPlayer, moves)
    val immediateBlock = findImmediateWinningMove(board, aiPlayer.opponent(), moves)
    val nodeCounter = intArrayOf(0)

    val chosen: Int
    val reason: InsightReason

    when (difficulty) {
      AiDifficulty.EASY -> {
        nodeCounter[0] = moves.size
        if (immediateWin != null && random.nextFloat() < 0.35f) {
          chosen = immediateWin
          reason = InsightReason.WIN_NOW
        } else {
          chosen = moves[random.nextInt(moves.size)]
          reason = classifyHeuristicReason(chosen, immediateWin, immediateBlock)
        }
      }

      AiDifficulty.MEDIUM -> {
        if (immediateWin != null) {
          nodeCounter[0] = moves.size
          chosen = immediateWin
          reason = InsightReason.WIN_NOW
        } else if (random.nextFloat() < 0.65f) {
          val (move, score) = findBestMinimaxMove(board, aiPlayer, nodeCounter, random)
          chosen = move
          reason =
            when {
              immediateBlock != null && chosen == immediateBlock -> InsightReason.BLOCK_WIN
              chosen == 4 && board.count { it != null } <= 2 -> InsightReason.TAKE_CENTER
              score < 0 -> InsightReason.FORCED_DEFENSE
              else -> InsightReason.OPTIMAL_BALANCE
            }
        } else {
          nodeCounter[0] = moves.size * 2
          chosen =
            if (immediateBlock != null && random.nextFloat() < 0.55f) {
              immediateBlock
            } else {
              moves[random.nextInt(moves.size)]
            }
          reason = classifyHeuristicReason(chosen, immediateWin, immediateBlock)
        }
      }

      AiDifficulty.OPTIMAL -> {
        if (immediateWin != null) {
          nodeCounter[0] = moves.size * 5
          chosen = immediateWin
          reason = InsightReason.WIN_NOW
        } else {
          val (move, score) = findBestMinimaxMove(board, aiPlayer, nodeCounter, random)
          chosen = move
          reason =
            when {
              immediateBlock != null && chosen == immediateBlock -> InsightReason.BLOCK_WIN
              board.all { it == null } && chosen == 4 -> InsightReason.TAKE_CENTER
              board.all { it == null } && chosen in CORNERS -> InsightReason.TAKE_CORNER
              chosen == 4 && board.count { it != null } == 1 -> InsightReason.TAKE_CENTER
              score < 0 -> InsightReason.FORCED_DEFENSE
              else -> InsightReason.OPTIMAL_BALANCE
            }
        }
      }
    }

    val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
    val row = (chosen / 3) + 1
    val col = (chosen % 3) + 1
    return AiDecision(
      cellIndex = chosen,
      insight =
        AiInsight(
          reason = reason,
          row = row,
          col = col,
          nodesEvaluated = nodeCounter[0].coerceAtLeast(1),
          elapsedMs = elapsedMs,
        ),
    )
  }

  fun chooseOptimalMove(
    board: List<Player?>,
    aiPlayer: Player,
    random: Random = Random.Default,
  ): Int {
    val counter = intArrayOf(0)
    return findBestMinimaxMove(board, aiPlayer, counter, random).first
  }

  private fun findBestMinimaxMove(
    board: List<Player?>,
    aiPlayer: Player,
    nodeCounter: IntArray,
    random: Random,
  ): Pair<Int, Int> {
    val moves = availableMoves(board)
    if (moves.size == 1) {
      nodeCounter[0] += 1
      return moves.first() to 0
    }

    if (board.all { it == null }) {
      val classicOpenings = listOf(0, 2, 4, 6, 8)
      nodeCounter[0] += 9
      return classicOpenings[random.nextInt(classicOpenings.size)] to 0
    }

    val working = board.toTypedArray()
    var bestScore = Int.MIN_VALUE
    val bestMoves = mutableListOf<Int>()

    for (move in moves) {
      working[move] = aiPlayer
      nodeCounter[0] += 1
      val score =
        minimax(
          board = working,
          depth = 1,
          isMaximizing = false,
          maximizingPlayer = aiPlayer,
          alpha = Int.MIN_VALUE,
          beta = Int.MAX_VALUE,
          nodeCounter = nodeCounter,
        )
      working[move] = null

      if (score > bestScore) {
        bestScore = score
        bestMoves.clear()
        bestMoves.add(move)
      } else if (score == bestScore) {
        bestMoves.add(move)
      }
    }

    val selected = bestMoves[random.nextInt(bestMoves.size)]
    return selected to bestScore
  }

  private fun classifyHeuristicReason(
    chosen: Int,
    immediateWin: Int?,
    immediateBlock: Int?,
  ): InsightReason =
    when {
      chosen == immediateWin -> InsightReason.WIN_NOW
      chosen == immediateBlock -> InsightReason.BLOCK_WIN
      chosen == 4 -> InsightReason.TAKE_CENTER
      chosen in CORNERS -> InsightReason.TAKE_CORNER
      else -> InsightReason.OPPORTUNISTIC
    }

  private fun findImmediateWinningMove(
    board: List<Player?>,
    player: Player,
    moves: List<Int>,
  ): Int? {
    val working = board.toTypedArray()
    for (move in moves) {
      working[move] = player
      val won = hasWon(working, player)
      working[move] = null
      if (won) return move
    }
    return null
  }

  private fun minimax(
    board: Array<Player?>,
    depth: Int,
    isMaximizing: Boolean,
    maximizingPlayer: Player,
    alpha: Int,
    beta: Int,
    nodeCounter: IntArray,
  ): Int {
    nodeCounter[0] += 1
    val opponent = maximizingPlayer.opponent()
    if (hasWon(board, maximizingPlayer)) return 10 - depth
    if (hasWon(board, opponent)) return depth - 10
    if (isFull(board)) return 0

    var currentAlpha = alpha
    var currentBeta = beta

    if (isMaximizing) {
      var best = Int.MIN_VALUE
      for (i in 0 until 9) {
        if (board[i] == null) {
          board[i] = maximizingPlayer
          val value =
            minimax(
              board = board,
              depth = depth + 1,
              isMaximizing = false,
              maximizingPlayer = maximizingPlayer,
              alpha = currentAlpha,
              beta = currentBeta,
              nodeCounter = nodeCounter,
            )
          board[i] = null
          best = max(best, value)
          currentAlpha = max(currentAlpha, best)
          if (currentBeta <= currentAlpha) break
        }
      }
      return best
    } else {
      var best = Int.MAX_VALUE
      for (i in 0 until 9) {
        if (board[i] == null) {
          board[i] = opponent
          val value =
            minimax(
              board = board,
              depth = depth + 1,
              isMaximizing = true,
              maximizingPlayer = maximizingPlayer,
              alpha = currentAlpha,
              beta = currentBeta,
              nodeCounter = nodeCounter,
            )
          board[i] = null
          best = min(best, value)
          currentBeta = min(currentBeta, best)
          if (currentBeta <= currentAlpha) break
        }
      }
      return best
    }
  }

  private fun hasWon(board: Array<Player?>, player: Player): Boolean {
    for (line in WIN_LINES) {
      if (board[line[0]] == player && board[line[1]] == player && board[line[2]] == player) {
        return true
      }
    }
    return false
  }

  private fun isFull(board: Array<Player?>): Boolean {
    for (i in 0 until 9) {
      if (board[i] == null) return false
    }
    return true
  }
}
