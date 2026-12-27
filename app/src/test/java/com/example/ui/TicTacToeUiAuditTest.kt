package com.example.ui

import android.app.Application
import android.content.Context
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.MatchRecord
import com.example.game.AiDifficulty
import com.example.game.ColorPalette
import com.example.game.GameOutcome
import com.example.game.PlayCategory
import com.example.game.ThemeMode
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class TicTacToeUiAuditTest {
  @get:Rule val composeRule = createComposeRule()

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
  fun settingsScreen_consolidatesControlsAndPreservesArenaBoardState() {
    vm.selectPlayCategory(PlayCategory.TWO_PLAYER)
    composeRule.setContent { TicTacToeApp(viewModel = vm) }
    composeRule.waitForIdle()

    // Title top bar keeps only Settings gear (no quick language pill or sound button)
    composeRule.onNodeWithTag("open_settings_button").assertIsDisplayed()
    composeRule.onNodeWithTag("language_toggle_pill").assertDoesNotExist()
    composeRule.onNodeWithTag("sound_toggle_button").assertDoesNotExist()

    // Open Settings from Title
    composeRule.onNodeWithTag("open_settings_button").performClick()
    composeRule.waitForIdle()

    // Verify signed-out Account sign-in button is present inside Settings
    composeRule.onNodeWithTag("settings_google_signin_button").performScrollTo().assertIsDisplayed()

    // Sound & Haptics switches inside Settings
    composeRule.onNodeWithTag("settings_sound_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertFalse("Sound should be muted after clicking Settings switch", vm.settings.value.soundEnabled)

    composeRule.onNodeWithTag("settings_haptics_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertFalse("Haptics should be disabled after clicking Settings switch", vm.settings.value.hapticsEnabled)

    // Switch language to EN using native button, verify EN strings & palettes
    composeRule.onNodeWithTag("settings_lang_en").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Material You Palette").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("System").performScrollTo().assertIsDisplayed()
    assertTrue(com.example.i18n.EnStrings.footerTitleHint.contains("M Mute"))
    assertTrue(com.example.i18n.ViStrings.footerTitleHint.contains("M Tắt/bật âm"))

    composeRule.onNodeWithTag("theme_mode_dark").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(ThemeMode.DARK, vm.settings.value.themeMode)

    composeRule.onNodeWithTag("theme_mode_light").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(ThemeMode.LIGHT, vm.settings.value.themeMode)

    for (palette in listOf(
      ColorPalette.FOREST,
      ColorPalette.LAVENDER,
      ColorPalette.SUNSET,
      ColorPalette.DYNAMIC,
      ColorPalette.OCEAN,
    )) {
      composeRule
        .onNodeWithTag("palette_option_${palette.name.lowercase()}")
        .performScrollTo()
        .performClick()
      composeRule.waitForIdle()
      assertEquals(palette, vm.settings.value.colorPalette)
    }

    // Back returns to TitleScreen
    composeRule.onNodeWithTag("settings_back_button").performClick()
    composeRule.waitForIdle()
    assertEquals(com.example.game.ActiveScreen.TITLE, vm.activeScreen.value)

    // Enter Arena, verify clean top bar and make a move
    composeRule.onNodeWithTag("start_match_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("open_settings_button").assertIsDisplayed()
    composeRule.onNodeWithTag("language_toggle_pill").assertDoesNotExist()
    composeRule.onNodeWithTag("sound_toggle_button").assertDoesNotExist()
    composeRule.onNodeWithTag("board_cell_4").performClick()
    composeRule.waitForIdle()
    assertEquals(1, vm.boardState.value.moveCount)
    assertFalse(vm.settings.value.soundEnabled)

    // Open Settings from Arena, re-enable sound, go back -> still in PLAYING with move preserved
    composeRule.onNodeWithTag("open_settings_button").performClick()
    composeRule.waitForIdle()
    assertEquals(com.example.game.ActiveScreen.SETTINGS, vm.activeScreen.value)
    composeRule.onNodeWithTag("settings_sound_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(vm.settings.value.soundEnabled)

    composeRule.onNodeWithTag("settings_back_button").performClick()
    composeRule.waitForIdle()
    assertEquals(com.example.game.ActiveScreen.PLAYING, vm.activeScreen.value)
    assertEquals(1, vm.boardState.value.moveCount)
  }

  @Test
  fun twoPlayerWin_showsSummaryModalAndViewResultAfterInspect() {
    vm.selectPlayCategory(PlayCategory.TWO_PLAYER)
    composeRule.setContent { TicTacToeApp(viewModel = vm) }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("start_match_button").performClick()
    composeRule.waitForIdle()

    // X wins top row: 0, 3, 1, 4, 2
    composeRule.onNodeWithTag("board_cell_0").performClick()
    composeRule.onNodeWithTag("board_cell_3").performClick()
    composeRule.onNodeWithTag("board_cell_1").performClick()
    composeRule.onNodeWithTag("board_cell_4").performClick()
    composeRule.onNodeWithTag("board_cell_2").performClick()

    composeRule.waitUntil(timeoutMillis = 3_000L) {
      org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      vm.showSummaryModal.value
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("match_summary_modal").assertIsDisplayed()
    composeRule.onNodeWithTag("modal_streak_tile", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("insight_right_status", useUnmergedTree = true).assertDoesNotExist()
    composeRule.waitUntil(timeoutMillis = 3_000L) {
      org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      vm.statsSnapshot.value.twoPlayerXWins == 1
    }
    composeRule.waitForIdle()
    composeRule
      .onNodeWithTag("modal_stats_summary_line", useUnmergedTree = true)
      .assertTextContains("X thắng 1 · Hòa 0 · O thắng 0")
    assertEquals(
      "X Wins 1 · Draws 0 · O Wins 0",
      com.example.i18n.EnStrings.twoPlayerSummaryLine(1, 0, 0),
    )

    composeRule.onNodeWithTag("modal_inspect_button").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("view_result_button").assertIsDisplayed()
    composeRule.onNodeWithTag("view_result_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("match_summary_modal").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w1024dp-h768dp-mdpi")
  fun tabletLayout_chartReplayChipsAndDialogKeyboardNavigationWork() {
    runBlocking {
      val dao = AppDatabase.getInstance(app).matchDao()
      repeat(10) { idx ->
        dao.insertMatch(
          MatchRecord(
            categoryName = PlayCategory.VS_AI.name,
            difficultyName = AiDifficulty.EASY.name,
            humanSymbol = "X",
            firstPlayer = "X",
            outcomeName = if (idx % 2 == 0) GameOutcome.WIN_X.name else GameOutcome.DRAW.name,
            moveCount = 5 + (idx % 4),
            durationSeconds = 7 + idx,
            boardSnapshot = if (idx % 2 == 0) "XXXOO...." else "XOXOOXXXO",
            winningLine = if (idx % 2 == 0) "0,1,2" else null,
            playedAtMillis = (idx + 1) * 10_000L,
          )
        )
      }
    }

    composeRule.setContent { TicTacToeApp(viewModel = vm) }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("start_match_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertEquals(com.example.game.ActiveScreen.PLAYING, vm.activeScreen.value)

    composeRule.waitUntil(timeoutMillis = 3_000L) {
      org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      vm.trendPoints.value.size == 10 &&
        composeRule
          .onAllNodes(androidx.compose.ui.test.hasTestTag("arena_scroll_container"))
          .fetchSemanticsNodes()
          .isNotEmpty()
    }
    composeRule.waitForIdle()

    // Scroll the outer Arena body vertically using unclipped positionInRoot + size
    val containerNode = composeRule.onNodeWithTag("arena_scroll_container").fetchSemanticsNode()
    val containerBottom = containerNode.positionInRoot.y + containerNode.size.height
    val chipNodeBefore = composeRule.onNodeWithTag("chart_replay_chip_1").fetchSemanticsNode()
    val chipBottomBefore = chipNodeBefore.positionInRoot.y + chipNodeBefore.size.height
    val scrollDeltaY = (chipBottomBefore - (containerBottom - 80f)).coerceAtLeast(0f)
    if (scrollDeltaY > 0f) {
      composeRule.onNodeWithTag("arena_scroll_container").performSemanticsAction(
        androidx.compose.ui.semantics.SemanticsActions.ScrollBy
      ) { action ->
        action(0f, scrollDeltaY)
      }
      composeRule.waitForIdle()
    }
    val chipAfter = composeRule.onNodeWithTag("chart_replay_chip_1").fetchSemanticsNode()
    val chipAfterBounds = chipAfter.boundsInRoot
    val containerAfter = composeRule.onNodeWithTag("arena_scroll_container").fetchSemanticsNode()
    assertTrue(
      "Chip #1 still out of viewport! container=${containerAfter.positionInRoot}..${containerAfter.size}, chipPos=${chipAfter.positionInRoot}, chipSize=${chipAfter.size}, chipBounds=$chipAfterBounds, delta=$scrollDeltaY",
      chipAfterBounds.height > 10f && chipAfterBounds.width > 10f,
    )
    composeRule.onNodeWithTag("chart_replay_chip_1").performScrollTo().performClick()
    org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    composeRule.waitForIdle()
    assertEquals(
      "Expected replayIndex=0 after tapping #1",
      0,
      vm.replayIndex.value,
    )
    composeRule.onNodeWithTag("match_replay_modal").assertIsDisplayed()
    composeRule.onNodeWithTag("replay_prev_button").assertIsNotEnabled()
    composeRule.onNodeWithTag("replay_next_button").assertIsEnabled()

    val prevBounds = composeRule.onNodeWithTag("replay_prev_button").fetchSemanticsNode().boundsInRoot
    val closeBounds = composeRule.onNodeWithTag("replay_close_button").fetchSemanticsNode().boundsInRoot
    val nextBounds = composeRule.onNodeWithTag("replay_next_button").fetchSemanticsNode().boundsInRoot
    val modalBounds = composeRule.onNodeWithTag("match_replay_modal").fetchSemanticsNode().boundsInRoot
    assertTrue(
      "Buttons overlapped or outside modal! modal=$modalBounds prev=$prevBounds close=$closeBounds next=$nextBounds",
      nextBounds.left >= closeBounds.right - 1f && nextBounds.right <= modalBounds.right + 1f,
    )

    // Click Next -> #2
    composeRule.onNodeWithTag("replay_next_button").performClick()
    composeRule.waitForIdle()
    assertEquals(
      "After clicking Next (modal=$modalBounds next=$nextBounds close=$closeBounds) replayIndex=${vm.replayIndex.value}",
      1,
      vm.replayIndex.value,
    )
    composeRule.onNodeWithTag("replay_prev_button").assertIsEnabled()

    // Hardware ArrowRight / ArrowLeft / Escape directly inside the Dialog
    composeRule.onNodeWithTag("match_replay_modal").performKeyInput { pressKey(Key.DirectionRight) }
    composeRule.waitForIdle()
    assertEquals(2, vm.replayIndex.value)

    composeRule.onNodeWithTag("match_replay_modal").performKeyInput { pressKey(Key.DirectionLeft) }
    composeRule.waitForIdle()
    assertEquals(1, vm.replayIndex.value)

    composeRule.onNodeWithTag("match_replay_modal").performKeyInput { pressKey(Key.Escape) }
    composeRule.waitForIdle()
    assertEquals(null, vm.replayRecord.value)

    // Jump to #10 via horizontal strip and verify Next is disabled
    composeRule.onNodeWithTag("chart_replay_chip_10").performScrollTo().assertIsDisplayed().performClick()
    org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    composeRule.waitForIdle()
    assertEquals(9, vm.replayIndex.value)
    composeRule.onNodeWithTag("replay_next_button").assertIsNotEnabled()
    composeRule.onNodeWithTag("replay_prev_button").assertIsEnabled()
  }

  @Test
  fun twoPlayerReplay_displaysTwoPlayerSubtitleInsteadOfDifficulty() {
    val twoPlayerRecord =
      MatchRecord(
        id = 77L,
        categoryName = PlayCategory.TWO_PLAYER.name,
        difficultyName = AiDifficulty.OPTIMAL.name,
        humanSymbol = "X",
        firstPlayer = "X",
        outcomeName = GameOutcome.WIN_O.name,
        moveCount = 6,
        durationSeconds = 11,
        boardSnapshot = "OOOXX.X..",
        winningLine = "0,1,2",
      )
    composeRule.setContent { TicTacToeApp(viewModel = vm) }
    composeRule.waitForIdle()
    vm.openReplay(twoPlayerRecord, listOf(twoPlayerRecord))
    org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("match_replay_modal").assertIsDisplayed()
    composeRule.onNodeWithText("· 2 Người", substring = true).assertIsDisplayed()
    composeRule.onNodeWithTag("replay_close_button").performClick()
    composeRule.waitForIdle()
    assertEquals(null, vm.replayRecord.value)
  }

  @Test
  @Config(sdk = [30], qualifiers = "w412dp-h915dp-xxhdpi")
  fun dynamicPalette_showsFallbackHintOnAndroid11AndBelow() {
    composeRule.setContent { TicTacToeApp(viewModel = vm) }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("open_settings_button").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("palette_option_dynamic").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertEquals(ColorPalette.DYNAMIC, vm.settings.value.colorPalette)
    composeRule.onNodeWithTag("dynamic_fallback_hint").performScrollTo().assertIsDisplayed()
  }

  @Test
  @Config(sdk = [31], qualifiers = "w412dp-h915dp-xxhdpi")
  fun dynamicPalette_enabledWithoutFallbackHintOnAndroid12() {
    composeRule.setContent { TicTacToeApp(viewModel = vm) }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("open_settings_button").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("palette_option_dynamic").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertEquals(ColorPalette.DYNAMIC, vm.settings.value.colorPalette)
    composeRule.onNodeWithTag("dynamic_fallback_hint").assertDoesNotExist()
  }

  @Test
  fun titleScreen_showsDynamicLogoAndModeInfoCards() {
    composeRule.setContent { TicTacToeApp(viewModel = vm) }
    composeRule.waitForIdle()

    // Dynamic multi-element logo is displayed; language pill stays exclusively in Settings
    composeRule.onNodeWithTag("brand_logo_card").assertIsDisplayed()
    composeRule.onNodeWithTag("language_toggle_pill").assertDoesNotExist()

    // Selecting Online displays the Online description card and switches CTA button
    composeRule.onNodeWithTag("category_online").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("online_mode_info_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("two_player_mode_info_card").assertDoesNotExist()
    composeRule
      .onNodeWithTag("start_match_button")
      .assertTextContains("Mở phòng Online")

    // Selecting 2 Players displays the 2-Player description card and restores Start Match CTA
    composeRule.onNodeWithTag("category_two_player").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("two_player_mode_info_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("online_mode_info_card").assertDoesNotExist()
    composeRule
      .onNodeWithTag("start_match_button")
      .assertTextContains("Bắt đầu ván đấu")

    // Selecting O as opening symbol starts the 2-Player match with O going first
    composeRule.onNodeWithTag("two_player_opening_symbol_o").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("start_match_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(com.example.game.Player.O, vm.boardState.value.currentTurn)
  }

  @Test
  fun onlineLobby_showsPublicAndPrivateRoomActionsAndLiveList() {
    val user = com.example.firebase.OnlineUser(uid = "me", displayName = "Tuấn Nguyễn")
    val publicRoom =
      com.example.firebase.OnlineRoom(
        id = "AB12CD",
        hostUid = "other",
        hostName = "Minh",
        publicRoom = true,
        status = com.example.firebase.OnlineRoom.STATUS_WAITING,
      )
    var createdPublic = false
    var createdPrivate = false
    var joinedRoomCode: String? = null

    composeRule.setContent {
      com.example.ui.theme.TicTacToeTheme(
        themeMode = ThemeMode.DARK,
        colorPalette = ColorPalette.LAVENDER,
      ) {
        com.example.ui.screens.OnlineModeContent(
          onlineState =
            com.example.firebase.OnlineUiState(
              user = user,
              publicWaitingRooms = listOf(publicRoom),
            ),
          strings = com.example.i18n.ViStrings,
          shakeEvent = null,
          onSignInGoogle = {},
          onSignOut = {},
          onSyncNow = {},
          onQuickMatch = {},
          onCreatePrivateRoom = { createdPrivate = true },
          onCreatePublicRoom = { createdPublic = true },
          onJoinByCode = { joinedRoomCode = it },
          onCellClick = {},
          onInvalidTouch = {},
          onShakeConsumed = {},
          onLeaveRoom = {},
          onViewResult = {},
          onClearError = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("online_quick_match_button").assertIsDisplayed()
    composeRule.onNodeWithTag("online_create_private_button").performClick()
    composeRule.onNodeWithTag("online_create_public_button").performClick()
    assertTrue(createdPrivate)
    assertTrue(createdPublic)

    composeRule.onNodeWithTag("online_public_rooms_count").assertTextContains("1")
    composeRule.onNodeWithTag("online_join_public_room_AB12CD").performClick()
    assertEquals("AB12CD", joinedRoomCode)
  }

  @Test
  fun arenaOnlineAccountCard_opensSettings() {
    composeRule.setContent { TicTacToeApp(viewModel = vm) }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("category_online").performScrollTo().performClick()
    composeRule.onNodeWithTag("start_match_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("arena_online_account_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("arena_online_settings_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(com.example.game.ActiveScreen.SETTINGS, vm.activeScreen.value)
  }

  @Test
  fun arenaBoard_occupiedTapTriggersRejectHapticAndShake() {
    vm.selectPlayCategory(PlayCategory.TWO_PLAYER)
    composeRule.setContent { TicTacToeApp(viewModel = vm) }
    composeRule.waitForIdle()

    val haptics = mutableListOf<com.example.viewmodel.HapticSignal>()
    val shakes = mutableListOf<com.example.viewmodel.BoardShakeSignal>()
    val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined)
    val j1 = scope.launch { vm.hapticEvent.collect { it?.let { e -> haptics.add(e.signal) } } }
    val j2 = scope.launch { vm.boardShakeEvent.collect { it?.let { e -> shakes.add(e.signal) } } }

    try {
      composeRule.onNodeWithTag("start_match_button").performScrollTo().performClick()
      composeRule.waitForIdle()

      composeRule.onNodeWithTag("board_margin_catcher").assertExists()

      // First tap on empty cell must NOT trigger haptic or shake
      composeRule.onNodeWithTag("board_cell_0").performClick()
      composeRule.waitForIdle()
      assertEquals(1, vm.boardState.value.moveCount)
      assertTrue("Valid tap must not emit haptic vibration", haptics.isEmpty())
      assertTrue("Valid tap must not shake the board", shakes.isEmpty())

      // Second tap on occupied cell must trigger TAP_REJECT haptic & INVALID_TAP shake
      composeRule.onNodeWithTag("board_cell_0").performClick()
      composeRule.waitForIdle()
      assertEquals(1, vm.boardState.value.moveCount)
      assertEquals(listOf(com.example.viewmodel.HapticSignal.TAP_REJECT), haptics)
      assertEquals(listOf(com.example.viewmodel.BoardShakeSignal.INVALID_TAP), shakes)
    } finally {
      j1.cancel()
      j2.cancel()
    }
  }

  @Test
  fun onlineMatchReadyModal_showsMatchupAndPlayNowDismisses() {
    val room =
      com.example.firebase.OnlineRoom(
        id = "AB12CD",
        hostUid = "host_1",
        hostName = "Minh Anh",
        guestUid = "guest_2",
        guestName = "Tuấn Bee",
        publicRoom = true,
        status = com.example.firebase.OnlineRoom.STATUS_PLAYING,
        moveCount = 0,
      )
    var playNowClicked = false

    composeRule.setContent {
      com.example.ui.theme.TicTacToeTheme(
        themeMode = ThemeMode.DARK,
        colorPalette = ColorPalette.FOREST,
      ) {
        com.example.ui.screens.OnlineMatchReadyModal(
          room = room,
          myUid = "host_1",
          strings = com.example.i18n.ViStrings,
          onPlayNow = { playNowClicked = true },
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("online_match_ready_modal").assertIsDisplayed()
    composeRule
      .onNodeWithTag("online_match_ready_room_badge", useUnmergedTree = true)
      .assertExists()
    composeRule.onNodeWithText("AB12CD", substring = true).assertIsDisplayed()
    composeRule.onNodeWithText(com.example.i18n.ViStrings.onlineRoomBadgePublic).assertIsDisplayed()
    composeRule.onNodeWithText(com.example.i18n.ViStrings.matchReadyTitle).assertIsDisplayed()
    composeRule.onNodeWithText("Minh Anh").assertIsDisplayed()
    composeRule.onNodeWithText("Tuấn Bee").assertIsDisplayed()
    composeRule
      .onNodeWithTag("online_match_ready_countdown", useUnmergedTree = true)
      .assertTextContains(com.example.i18n.ViStrings.matchReadyCountdown(3))

    composeRule.onNodeWithTag("online_match_ready_play_button").performClick()
    composeRule.waitForIdle()
    assertTrue(playNowClicked)
  }

  @Test
  fun onlineSummaryModal_drawShowsStatsRecordAndActionCallbacks() {
    val room =
      com.example.firebase.OnlineRoom(
        id = "Y6G45V",
        hostUid = "host_1",
        hostName = "Minh Anh",
        guestUid = "guest_2",
        guestName = "Tuấn Bee",
        publicRoom = false,
        status = com.example.firebase.OnlineRoom.STATUS_FINISHED,
        outcome = GameOutcome.DRAW.name,
        moveCount = 9,
      )
    var newRoomClicked = false
    var lobbyClicked = false
    var inspectClicked = false

    composeRule.setContent {
      com.example.ui.theme.TicTacToeTheme(
        themeMode = ThemeMode.DARK,
        colorPalette = ColorPalette.FOREST,
      ) {
        com.example.ui.screens.OnlineSummaryModal(
          room = room,
          myUid = "host_1",
          durationSeconds = 27,
          onlineWins = 0,
          onlineDraws = 2,
          onlineLosses = 1,
          strings = com.example.i18n.ViStrings,
          onNewRoom = { newRoomClicked = true },
          onBackToLobby = { lobbyClicked = true },
          onInspectBoard = { inspectClicked = true },
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("online_summary_modal").assertIsDisplayed()
    composeRule.onNodeWithText(com.example.i18n.ViStrings.onlineSummaryDrawTitle).assertIsDisplayed()
    composeRule
      .onNodeWithText(com.example.i18n.ViStrings.onlineSummaryDrawMovesBody("Tuấn Bee", 9))
      .assertIsDisplayed()
    composeRule
      .onNodeWithTag("online_summary_room_code_tile", useUnmergedTree = true)
      .assertExists()
    composeRule.onNodeWithText("Y6G45V").assertIsDisplayed()
    composeRule
      .onNodeWithTag("online_summary_record_line", useUnmergedTree = true)
      .assertExists()
    composeRule
      .onNodeWithText(com.example.i18n.ViStrings.onlineRecordValuesLine(0, 2, 1))
      .assertIsDisplayed()

    composeRule.onNodeWithTag("online_modal_new_room_button").performClick()
    composeRule.onNodeWithTag("online_modal_lobby_button").performClick()
    composeRule.onNodeWithTag("online_modal_inspect_button").performClick()
    assertTrue(newRoomClicked)
    assertTrue(lobbyClicked)
    assertTrue(inspectClicked)
  }

  @Test
  fun onlineLiveArena_finishedRoomShowsBottomControlBarAndReopensResult() {
    val user = com.example.firebase.OnlineUser(uid = "host_1", displayName = "Minh Anh")
    val room =
      com.example.firebase.OnlineRoom(
        id = "Z9K12P",
        hostUid = "host_1",
        hostName = "Minh Anh",
        guestUid = "guest_2",
        guestName = "Tuấn Bee",
        publicRoom = true,
        status = com.example.firebase.OnlineRoom.STATUS_FINISHED,
        outcome = GameOutcome.WIN_X.name,
        winnerUid = "host_1",
        moveCount = 5,
      )
    var viewResultClicked = false
    var newRoomClicked = false
    var leaveRoomClicked = false

    composeRule.setContent {
      com.example.ui.theme.TicTacToeTheme(
        themeMode = ThemeMode.DARK,
        colorPalette = ColorPalette.FOREST,
      ) {
        com.example.ui.screens.OnlineModeContent(
          onlineState =
            com.example.firebase.OnlineUiState(
              user = user,
              activeRoom = room,
              showOnlineSummary = false,
            ),
          strings = com.example.i18n.ViStrings,
          shakeEvent = null,
          onSignInGoogle = {},
          onSignOut = {},
          onSyncNow = {},
          onQuickMatch = {},
          onCreatePrivateRoom = {},
          onCreatePublicRoom = {},
          onJoinByCode = {},
          onCellClick = {},
          onInvalidTouch = {},
          onShakeConsumed = {},
          onLeaveRoom = { leaveRoomClicked = true },
          onViewResult = { viewResultClicked = true },
          onClearError = {},
          onNewRoom = { newRoomClicked = true },
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("online_bottom_controls_card").assertIsDisplayed()
    composeRule.onNodeWithText(com.example.i18n.ViStrings.onlinePlayingAsSymbol('X')).assertIsDisplayed()
    composeRule.onNodeWithTag("online_view_result_button").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("online_bar_new_room_button").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("online_leave_room_button").assertIsDisplayed().performClick()
    assertTrue(viewResultClicked)
    assertTrue(newRoomClicked)
    assertTrue(leaveRoomClicked)
  }
}
