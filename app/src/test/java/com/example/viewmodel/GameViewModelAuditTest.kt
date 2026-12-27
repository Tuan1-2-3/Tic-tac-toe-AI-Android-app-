package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.MatchRecord
import com.example.feedback.SoundEffectsPlayer
import com.example.game.ActiveScreen
import com.example.game.AiDifficulty
import com.example.game.AppLanguage
import com.example.game.ColorPalette
import com.example.game.GameOutcome
import com.example.game.PlayCategory
import com.example.game.Player
import com.example.game.ProjectedResult
import com.example.game.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import android.os.Looper

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameViewModelAuditTest {
  private lateinit var app: Application
  private lateinit var vm: GameViewModel

  @Before
  fun setUp() {
    app = ApplicationProvider.getApplicationContext()
    app.getSharedPreferences("tictactoe_ai_prefs_v2", Context.MODE_PRIVATE).edit().clear().commit()
    runBlocking { AppDatabase.getInstance(app).matchDao().clearAll() }
    vm = GameViewModel(app)
  }

  @After
  fun tearDown() {
    runBlocking { AppDatabase.getInstance(app).matchDao().clearAll() }
  }

  @Test
  fun toggleSound_persistsAndTogglesCleanly() {
    assertTrue(vm.settings.value.soundEnabled)
    vm.toggleSound()
    assertFalse(vm.settings.value.soundEnabled)
    vm.toggleSound()
    assertTrue(vm.settings.value.soundEnabled)
  }

  @Test
  fun soundEffectsPlayer_safeAfterRelease() {
    val player = SoundEffectsPlayer()
    player.release()
    // Calling release twice and triggering sounds after release must never throw
    player.release()
    player.playPlaceX()
    player.playWin()
    player.playDraw()
    player.playLose()
    player.playHint()
  }

  @Test
  fun onCellTapped_ignoresInvalidAndOccupiedCells() {
    vm.selectPlayCategory(PlayCategory.TWO_PLAYER)
    vm.startMatchFromTitle()

    vm.onCellTapped(-1)
    vm.onCellTapped(9)
    assertEquals(0, vm.boardState.value.moveCount)
    assertNull("Out-of-bounds programmatic index should be ignored silently", vm.hapticEvent.value)
    assertNull("Out-of-bounds programmatic index should not shake", vm.boardShakeEvent.value)

    // Valid tap must NOT vibrate or shake the board
    vm.onCellTapped(0)
    assertEquals(Player.X, vm.boardState.value.board[0])
    assertEquals(Player.O, vm.boardState.value.currentTurn)
    assertNull("Valid tap must not emit haptic vibration", vm.hapticEvent.value)
    assertNull("Valid tap must not shake the board", vm.boardShakeEvent.value)

    // Tapping same cell must be ignored and trigger reject haptic + board shake
    vm.onCellTapped(0)
    assertEquals(Player.X, vm.boardState.value.board[0])
    assertEquals(1, vm.boardState.value.moveCount)
    assertEquals(HapticSignal.TAP_REJECT, vm.hapticEvent.value?.signal)
    assertEquals(BoardShakeSignal.INVALID_TAP, vm.boardShakeEvent.value?.signal)
  }

  @Test
  fun invalidBoardTouchAndMatchWin_emitExpectedHapticsAndBoardShake() {
    vm.selectPlayCategory(PlayCategory.TWO_PLAYER)
    vm.startMatchFromTitle()

    vm.onInvalidBoardTouch()
    assertEquals(HapticSignal.TAP_REJECT, vm.hapticEvent.value?.signal)
    assertEquals(BoardShakeSignal.INVALID_TAP, vm.boardShakeEvent.value?.signal)

    vm.consumeHapticEvent()
    vm.consumeBoardShakeEvent()
    assertNull(vm.hapticEvent.value)
    assertNull(vm.boardShakeEvent.value)

    // X wins row 0: 0(X), 3(O), 1(X), 4(O), 2(X)
    vm.onCellTapped(0)
    vm.onCellTapped(3)
    vm.onCellTapped(1)
    vm.onCellTapped(4)
    vm.onCellTapped(2)
    assertEquals(GameOutcome.WIN_X, vm.boardState.value.outcome)

    // handleGameFinished waits 140ms so the winning line begins drawing before vibrating/shaking
    shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200L))
    assertEquals(HapticSignal.WIN, vm.hapticEvent.value?.signal)
    assertEquals(BoardShakeSignal.WIN, vm.boardShakeEvent.value?.signal)

    vm.consumeBoardShakeEvent()
    assertNull(vm.boardShakeEvent.value)

    // Verify Settings copy accurately reflects invalid moves, edge slips, and endings
    assertTrue(com.example.i18n.ViStrings.settingsHapticsDesc.contains("không hợp lệ"))
    assertTrue(com.example.i18n.ViStrings.settingsHapticsDesc.contains("lề"))
    assertTrue(com.example.i18n.EnStrings.settingsHapticsDesc.contains("invalid"))
    assertTrue(com.example.i18n.EnStrings.settingsHapticsDesc.contains("edge"))
  }

  @Test
  fun startNewGame_cancelsDelayedSummaryModalFromPreviousFinishedMatch() {
    vm.selectPlayCategory(PlayCategory.TWO_PLAYER)
    vm.startMatchFromTitle()

    // X wins row 0: 0(X), 3(O), 1(X), 4(O), 2(X)
    vm.onCellTapped(0)
    vm.onCellTapped(3)
    vm.onCellTapped(1)
    vm.onCellTapped(4)
    vm.onCellTapped(2)
    assertEquals(GameOutcome.WIN_X, vm.boardState.value.outcome)

    // Immediately start a new game before the 360ms summary delay fires
    vm.startNewGame()
    assertEquals(GameOutcome.PLAYING, vm.boardState.value.outcome)

    // Let main looper settle past 500ms
    Thread.sleep(500L)
    shadowOf(Looper.getMainLooper()).idle()
    assertFalse("Summary modal must NOT pop over the new game!", vm.showSummaryModal.value)
  }

  @Test
  fun returnToTitle_cancelsSummaryAndClearsReplayQueue() {
    val sample = sampleRecord(id = 1L, outcome = GameOutcome.WIN_X, time = 100L)
    vm.openReplay(sample, listOf(sample))
    assertNotNull(vm.replayRecord.value)
    assertEquals(0, vm.replayIndex.value)

    vm.returnToTitle()
    assertEquals(ActiveScreen.TITLE, vm.activeScreen.value)
    assertNull(vm.replayRecord.value)
    assertTrue(vm.replayQueue.value.isEmpty())
    assertEquals(-1, vm.replayIndex.value)
  }

  @Test
  fun clearAllStats_closesOpenReplayModalImmediately() {
    val r1 = sampleRecord(id = 1L, outcome = GameOutcome.WIN_X, time = 100L)
    val r2 = sampleRecord(id = 2L, outcome = GameOutcome.DRAW, time = 200L)
    vm.openReplay(r1, listOf(r1, r2))
    assertNotNull(vm.replayRecord.value)

    vm.clearAllStats()
    assertNull(vm.replayRecord.value)
    assertTrue(vm.replayQueue.value.isEmpty())
    assertEquals(-1, vm.replayIndex.value)
  }

  @Test
  fun trendWindow_capsAtTenAiGamesAndReplaysChronologicallyWithBounds() = runBlocking {
    val dao = AppDatabase.getInstance(app).matchDao()
    // Insert 12 AI matches (oldest id=1..newest id=12) + 2 Two-Player matches
    for (i in 1..12) {
      val outcome =
        when (i % 3) {
          1 -> GameOutcome.WIN_X
          2 -> GameOutcome.DRAW
          else -> GameOutcome.WIN_O
        }
      val diff =
        when {
          i <= 4 -> AiDifficulty.EASY
          i <= 8 -> AiDifficulty.MEDIUM
          else -> AiDifficulty.OPTIMAL
        }
      dao.insertMatch(sampleRecord(id = 0L, outcome = outcome, time = i * 1000L, difficulty = diff))
    }
    dao.insertMatch(
      sampleRecord(
        id = 0L,
        outcome = GameOutcome.WIN_X,
        time = 99_000L,
        category = PlayCategory.TWO_PLAYER,
      )
    )

    // Start collecting StateFlows (WhileSubscribed)
    val collector1 = launch(Dispatchers.Unconfined) { vm.allMatches.collect {} }
    val collector2 = launch(Dispatchers.Unconfined) { vm.trendMatches.collect {} }
    val collector3 = launch(Dispatchers.Unconfined) { vm.trendPoints.collect {} }
    val collector4 = launch(Dispatchers.Unconfined) { vm.statsSnapshot.collect {} }

    // Wait briefly for Room flow emission (idle main looper for Robolectric Dispatchers.Main)
    var waited = 0
    while (vm.allMatches.value.size < 13 && waited < 40) {
      shadowOf(Looper.getMainLooper()).idle()
      Thread.sleep(50L)
      waited++
    }
    shadowOf(Looper.getMainLooper()).idle()
    assertEquals(13, vm.allMatches.value.size)

    // Stats must ignore the 2-player game for AI totals and track 2-player separately
    val stats = vm.statsSnapshot.value
    assertEquals(13, stats.totalMatches)
    assertEquals(12, stats.aiMatches)
    assertEquals(4, stats.humanWins)
    assertEquals(4, stats.draws)
    assertEquals(4, stats.aiWins)
    assertEquals(1, stats.twoPlayerXWins)
    assertEquals(0, stats.twoPlayerDraws)
    assertEquals(0, stats.twoPlayerOWins)

    // Trend chart must contain exactly 10 AI games, oldest (#1 = t=3000) to newest (#10 = t=12000)
    val trendMatches = vm.trendMatches.value
    val trendPoints = vm.trendPoints.value
    assertEquals(10, trendMatches.size)
    assertEquals(10, trendPoints.size)
    assertEquals(3000L, trendMatches.first().playedAtMillis)
    assertEquals(12_000L, trendMatches.last().playedAtMillis)
    assertEquals(1, trendPoints.first().matchNumber)
    assertEquals(10, trendPoints.last().matchNumber)

    // Open replay at #1 (index 0), test prev clamping & next stepping
    vm.openReplayAtChartIndex(0)
    assertEquals(0, vm.replayIndex.value)
    vm.replayPrevious()
    assertEquals(0, vm.replayIndex.value)
    vm.replayNext()
    assertEquals(1, vm.replayIndex.value)
    assertEquals(trendMatches[1].id, vm.replayRecord.value?.id)

    // Jump to #10 (index 9), test next clamping
    vm.openReplayAtChartIndex(9)
    assertEquals(9, vm.replayIndex.value)
    vm.replayNext()
    assertEquals(9, vm.replayIndex.value)

    // Out-of-bounds index is ignored
    vm.openReplayAtChartIndex(99)
    assertEquals(9, vm.replayIndex.value)

    // Chart filter narrows to OPTIMAL only (4 matches: t=9000..12000)
    vm.selectChartFilter(AiDifficulty.OPTIMAL)
    Thread.sleep(80L)
    assertEquals(4, vm.trendMatches.value.size)
    assertTrue(vm.trendMatches.value.all { it.difficulty == AiDifficulty.OPTIMAL })
    // t=12000 is i=12 (12%3==0 -> WIN_O -> LOSE for human X)
    assertEquals(ProjectedResult.LOSE, vm.trendPoints.value.last().result)

    collector1.cancel()
    collector2.cancel()
    collector3.cancel()
    collector4.cancel()
  }

  @Test
  fun aiTurn_cancelledSafelyWhenStartingNewGameOrReturningToTitle() {
    vm.selectPlayCategory(PlayCategory.VS_AI)
    vm.selectDifficulty(AiDifficulty.OPTIMAL)
    vm.selectHumanSymbol(Player.X)
    vm.startMatchFromTitle()

    // Human plays center (4), triggering AI's 240ms delayed turn
    vm.onCellTapped(4)
    assertTrue(vm.boardState.value.isAiThinking)

    // Tapping another cell while AI is thinking must be rejected
    vm.onCellTapped(0)
    assertNull(vm.boardState.value.board[0])

    // Start new game before AI responds -> no ghost AI move may land on the fresh board
    vm.startNewGame()
    assertEquals(0, vm.boardState.value.moveCount)
    assertFalse(vm.boardState.value.isAiThinking)

    Thread.sleep(400L)
    shadowOf(Looper.getMainLooper()).idle()
    assertEquals("Ghost AI move landed after startNewGame!", 0, vm.boardState.value.moveCount)
  }

  @Test
  fun languageAndThemeAndSideSwitch_updateStateAccurately() {
    vm.setLanguage(AppLanguage.EN)
    assertEquals(AppLanguage.EN, vm.settings.value.language)
    vm.toggleLanguage()
    assertEquals(AppLanguage.VI, vm.settings.value.language)

    for (mode in ThemeMode.entries) {
      vm.setThemeMode(mode)
      assertEquals(mode, vm.settings.value.themeMode)
    }
    for (palette in ColorPalette.entries) {
      vm.setColorPalette(palette)
      assertEquals(palette, vm.settings.value.colorPalette)
    }

    vm.selectHumanSymbol(Player.X)
    vm.swapSidesAndStart()
    assertEquals(Player.O, vm.boardState.value.humanSymbol)
  }

  @Test
  fun toggleHaptics_persistsAndTogglesCleanly() {
    assertTrue(vm.settings.value.hapticsEnabled)
    vm.toggleHaptics()
    assertFalse(vm.settings.value.hapticsEnabled)
    vm.toggleHaptics()
    assertTrue(vm.settings.value.hapticsEnabled)
  }

  @Test
  fun openAndCloseSettings_preservesPreviousScreenAndBoardState() {
    assertEquals(ActiveScreen.TITLE, vm.activeScreen.value)
    vm.openSettings()
    assertEquals(ActiveScreen.SETTINGS, vm.activeScreen.value)
    vm.closeSettings()
    assertEquals(ActiveScreen.TITLE, vm.activeScreen.value)

    vm.selectPlayCategory(PlayCategory.TWO_PLAYER)
    vm.startMatchFromTitle()
    vm.onCellTapped(0)
    assertEquals(ActiveScreen.PLAYING, vm.activeScreen.value)
    assertEquals(1, vm.boardState.value.moveCount)

    vm.openSettings()
    // Repeated openSettings while already in SETTINGS must not overwrite previousScreen
    vm.openSettings()
    assertEquals(ActiveScreen.SETTINGS, vm.activeScreen.value)

    vm.closeSettings()
    assertEquals(ActiveScreen.PLAYING, vm.activeScreen.value)
    assertEquals(1, vm.boardState.value.moveCount)
    assertEquals(Player.X, vm.boardState.value.board[0])
  }

  @Test
  fun twoPlayerOpeningSymbol_setsFirstTurnToSelectedSymbol() {
    vm.selectPlayCategory(PlayCategory.TWO_PLAYER)
    vm.selectHumanSymbol(Player.O)
    vm.startMatchFromTitle()
    assertEquals(Player.O, vm.boardState.value.currentTurn)

    vm.selectHumanSymbol(Player.X)
    assertEquals(Player.X, vm.boardState.value.currentTurn)
  }

  private fun sampleRecord(
    id: Long,
    outcome: GameOutcome,
    time: Long,
    category: PlayCategory = PlayCategory.VS_AI,
    difficulty: AiDifficulty = AiDifficulty.OPTIMAL,
  ): MatchRecord =
    MatchRecord(
      id = id,
      categoryName = category.name,
      difficultyName = difficulty.name,
      humanSymbol = "X",
      firstPlayer = "X",
      outcomeName = outcome.name,
      moveCount = 5,
      durationSeconds = 8,
      boardSnapshot = "XXXOO....",
      winningLine = if (outcome == GameOutcome.DRAW) null else "0,1,2",
      playedAtMillis = time,
    )
}
