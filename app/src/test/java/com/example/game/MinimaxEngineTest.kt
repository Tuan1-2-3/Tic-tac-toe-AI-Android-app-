package com.example.game

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MinimaxEngineTest {

  @Test
  fun optimalAi_neverLoses_whenPlayingSecondAsO() {
    val start = MinimaxEngine.emptyBoard()
    assertNeverLoses(board = start, currentTurn = Player.X, aiPlayer = Player.O)
  }

  @Test
  fun optimalAi_neverLoses_whenPlayingFirstAsX() {
    val start = MinimaxEngine.emptyBoard()
    assertNeverLoses(board = start, currentTurn = Player.X, aiPlayer = Player.X)
  }

  @Test
  fun evaluateOutcome_detectsAllEightWinningLinesForXAndO() {
    for (line in MinimaxEngine.WIN_LINES) {
      val xBoard = MinimaxEngine.emptyBoard().toMutableList().apply { line.forEach { this[it] = Player.X } }
      val (xOutcome, xWinLine) = MinimaxEngine.evaluateOutcome(xBoard)
      assertEquals("Line $line should win for X", GameOutcome.WIN_X, xOutcome)
      assertEquals(line, xWinLine)

      val oBoard = MinimaxEngine.emptyBoard().toMutableList().apply { line.forEach { this[it] = Player.O } }
      val (oOutcome, oWinLine) = MinimaxEngine.evaluateOutcome(oBoard)
      assertEquals("Line $line should win for O", GameOutcome.WIN_O, oOutcome)
      assertEquals(line, oWinLine)
    }
  }

  @Test
  fun evaluateOutcome_detectsDrawAndPlayingStates() {
    val drawBoard = MinimaxEngine.deserializeBoard("XOXOOXXXO")
    val (drawOutcome, drawLine) = MinimaxEngine.evaluateOutcome(drawBoard)
    assertEquals(GameOutcome.DRAW, drawOutcome)
    assertNull(drawLine)

    val playingBoard = MinimaxEngine.deserializeBoard("X.O..X...")
    val (playingOutcome, playingLine) = MinimaxEngine.evaluateOutcome(playingBoard)
    assertEquals(GameOutcome.PLAYING, playingOutcome)
    assertNull(playingLine)
  }

  @Test
  fun evaluateAllMoves_returnsEmptyForFinishedOrFullBoards() {
    assertTrue(MinimaxEngine.evaluateAllMoves(MinimaxEngine.deserializeBoard("XXXOO...."), Player.X).isEmpty())
    assertTrue(MinimaxEngine.evaluateAllMoves(MinimaxEngine.deserializeBoard("XOXOOXXXO"), Player.O).isEmpty())
  }

  @Test
  fun evaluateAllMoves_identifiesImmediateWinWithHighestScore() {
    val board = MinimaxEngine.deserializeBoard("XX.OO....")
    val evals = MinimaxEngine.evaluateAllMoves(board, Player.X)
    val winMove = evals[2]
    assertNotNull(winMove)
    assertEquals(ProjectedResult.WIN, winMove!!.result)
    assertEquals(9, winMove.score)
  }

  @Test
  fun evaluateAllMoves_flagsLosingMovesWhenOpponentHasFork() {
    // O occupies opposite corners? Simulate a forced loss position where X must lose if not blocking
    val board = MinimaxEngine.deserializeBoard("OO.X.X...")
    // Wait, X can win at 4? No, X at 3,5. Move 4 wins immediately for X (3,4,5)
    val evals = MinimaxEngine.evaluateAllMoves(board, Player.X)
    assertEquals(ProjectedResult.WIN, evals[4]?.result)
    // Leaving O's row 0 open allows O to win next turn
    assertEquals(ProjectedResult.LOSE, evals[6]?.result)
  }

  @Test
  fun chooseAiDecision_reportsWinNowAndRealNodeMetrics() {
    val board = MinimaxEngine.deserializeBoard("XX.OO....")
    val decision = MinimaxEngine.chooseAiDecision(board, Player.X, AiDifficulty.OPTIMAL, Random(1))
    assertEquals(2, decision.cellIndex)
    assertEquals(InsightReason.WIN_NOW, decision.insight.reason)
    assertTrue("Expected positive nodesEvaluated", decision.insight.nodesEvaluated > 0)
    assertTrue("Expected positive elapsedMs", decision.insight.elapsedMs >= 1L)
    assertEquals(1, decision.insight.row)
    assertEquals(3, decision.insight.col)
  }

  @Test
  fun chooseAiDecision_prefersWinningOverBlocking() {
    // X can win at 2; O can win at 5 -> X MUST pick 2 (WIN_NOW)
    val board = MinimaxEngine.deserializeBoard("XX.OO....")
    val optimal = MinimaxEngine.chooseAiDecision(board, Player.X, AiDifficulty.OPTIMAL, Random(42))
    val medium = MinimaxEngine.chooseAiDecision(board, Player.X, AiDifficulty.MEDIUM, Random(42))
    assertEquals(2, optimal.cellIndex)
    assertEquals(InsightReason.WIN_NOW, optimal.insight.reason)
    assertEquals(2, medium.cellIndex)
    assertEquals(InsightReason.WIN_NOW, medium.insight.reason)
  }

  @Test
  fun chooseAiDecision_blocksImmediateOpponentThreat() {
    val board = MinimaxEngine.deserializeBoard("OO..X....")
    val decision = MinimaxEngine.chooseAiDecision(board, Player.X, AiDifficulty.OPTIMAL, Random(7))
    assertEquals(2, decision.cellIndex)
    assertEquals(InsightReason.BLOCK_WIN, decision.insight.reason)
  }

  @Test
  fun chooseAiDecision_allDifficultiesAlwaysPickValidEmptyCell() {
    val samples =
      listOf(
        ".........",
        "X........",
        "X...O....",
        "XOX.O...X",
        "XOXOOX.X.",
      )
    val rng = Random(12345)
    for (diff in AiDifficulty.entries) {
      for (raw in samples) {
        val board = MinimaxEngine.deserializeBoard(raw)
        val avail = MinimaxEngine.availableMoves(board)
        repeat(15) {
          val decision = MinimaxEngine.chooseAiDecision(board, Player.O, diff, rng)
          assertTrue(
            "Difficulty $diff chose invalid cell ${decision.cellIndex} on $raw",
            decision.cellIndex in avail,
          )
          assertTrue(decision.insight.row in 1..3)
          assertTrue(decision.insight.col in 1..3)
          assertTrue(decision.insight.nodesEvaluated >= 1)
          assertTrue(decision.insight.elapsedMs >= 1L)
        }
      }
    }
  }

  @Test(expected = IllegalArgumentException::class)
  fun chooseAiDecision_throwsOnFullBoard() {
    MinimaxEngine.chooseAiDecision(
      board = MinimaxEngine.deserializeBoard("XOXOOXXXO"),
      aiPlayer = Player.X,
      difficulty = AiDifficulty.OPTIMAL,
    )
  }

  @Test
  fun chooseAiDecision_optimalOpeningIsCenterOrCorner() {
    val empty = MinimaxEngine.emptyBoard()
    val validOpenings = setOf(0, 2, 4, 6, 8)
    val rng = Random(99)
    repeat(20) {
      val d = MinimaxEngine.chooseAiDecision(empty, Player.X, AiDifficulty.OPTIMAL, rng)
      assertTrue("Opening ${d.cellIndex} should be center or corner", d.cellIndex in validOpenings)
      val expectedReason = if (d.cellIndex == 4) InsightReason.TAKE_CENTER else InsightReason.TAKE_CORNER
      assertEquals(expectedReason, d.insight.reason)
    }
  }

  @Test
  fun serializeAndDeserialize_roundTripsAndHandlesMalformedStrings() {
    val board = listOf(Player.X, null, Player.O, null, Player.X, null, null, Player.O, null)
    val serialized = MinimaxEngine.serializeBoard(board)
    assertEquals("X.O.X..O.", serialized)
    assertEquals(board, MinimaxEngine.deserializeBoard(serialized))

    // Too short -> pads with nulls
    val shortBoard = MinimaxEngine.deserializeBoard("XO")
    assertEquals(9, shortBoard.size)
    assertEquals(Player.X, shortBoard[0])
    assertEquals(Player.O, shortBoard[1])
    assertTrue(shortBoard.drop(2).all { it == null })

    // Invalid chars -> treated as empty
    val noisyBoard = MinimaxEngine.deserializeBoard("X?O!Z#12.")
    assertEquals(Player.X, noisyBoard[0])
    assertNull(noisyBoard[1])
    assertEquals(Player.O, noisyBoard[2])
    assertTrue(noisyBoard.drop(3).all { it == null })
  }

  private fun assertNeverLoses(
    board: List<Player?>,
    currentTurn: Player,
    aiPlayer: Player,
  ) {
    val (outcome, _) = MinimaxEngine.evaluateOutcome(board)
    if (outcome.isFinished) {
      val aiLost =
        (aiPlayer == Player.X && outcome == GameOutcome.WIN_O) ||
          (aiPlayer == Player.O && outcome == GameOutcome.WIN_X)
      assertTrue(
        "Optimal AI ($aiPlayer) lost on board ${MinimaxEngine.serializeBoard(board)}",
        !aiLost,
      )
      return
    }

    if (currentTurn == aiPlayer) {
      val move = MinimaxEngine.chooseOptimalMove(board, aiPlayer, Random(0))
      val next = board.toMutableList().apply { this[move] = aiPlayer }
      assertNeverLoses(next, currentTurn.opponent(), aiPlayer)
    } else {
      for (move in MinimaxEngine.availableMoves(board)) {
        val next = board.toMutableList().apply { this[move] = currentTurn }
        assertNeverLoses(next, currentTurn.opponent(), aiPlayer)
      }
    }
  }
}
