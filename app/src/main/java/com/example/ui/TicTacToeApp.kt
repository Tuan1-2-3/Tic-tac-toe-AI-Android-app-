package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.feedback.HapticFeedbackPlayer
import com.example.game.ActiveScreen
import com.example.i18n.stringsFor
import com.example.ui.components.MatchReplayModal
import com.example.ui.components.MatchSummaryModal
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.OnlineSummaryModal
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.theme.GameTheme
import com.example.ui.theme.TicTacToeTheme
import com.example.viewmodel.GameViewModel

@Composable
fun TicTacToeApp(viewModel: GameViewModel) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val activeScreen by viewModel.activeScreen.collectAsStateWithLifecycle()
  val boardState by viewModel.boardState.collectAsStateWithLifecycle()
  val stats by viewModel.statsSnapshot.collectAsStateWithLifecycle()
  val onlineState by viewModel.onlineState.collectAsStateWithLifecycle()
  val trendPoints by viewModel.trendPoints.collectAsStateWithLifecycle()
  val trendMatches by viewModel.trendMatches.collectAsStateWithLifecycle()
  val chartFilter by viewModel.chartFilter.collectAsStateWithLifecycle()
  val allMatches by viewModel.allMatches.collectAsStateWithLifecycle()
  val showSummary by viewModel.showSummaryModal.collectAsStateWithLifecycle()
  val replayRecord by viewModel.replayRecord.collectAsStateWithLifecycle()
  val replayQueue by viewModel.replayQueue.collectAsStateWithLifecycle()
  val replayIndex by viewModel.replayIndex.collectAsStateWithLifecycle()
  val hapticEvent by viewModel.hapticEvent.collectAsStateWithLifecycle()
  val boardShakeEvent by viewModel.boardShakeEvent.collectAsStateWithLifecycle()

  val strings = stringsFor(settings.language)
  val view = LocalView.current
  val context = LocalContext.current
  val focusRequester = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    runCatching { focusRequester.requestFocus() }
  }

  // Trigger silent Google Sign-In ONLY when the user enters Online mode
  LaunchedEffect(activeScreen, boardState.playCategory) {
    if (activeScreen == ActiveScreen.PLAYING && boardState.playCategory.isOnline) {
      viewModel.attemptSilentOnlineSignIn(context)
    }
  }

  LaunchedEffect(hapticEvent?.id) {
    val event = hapticEvent ?: return@LaunchedEffect
    HapticFeedbackPlayer.perform(context = context, view = view, signal = event.signal)
    viewModel.consumeHapticEvent()
  }

  BackHandler(enabled = replayRecord != null) { viewModel.closeReplay() }
  BackHandler(enabled = replayRecord == null && onlineState.showOnlineSummary) {
    viewModel.dismissOnlineSummary()
  }
  BackHandler(enabled = replayRecord == null && !onlineState.showOnlineSummary && showSummary) {
    viewModel.dismissSummaryModal()
  }
  BackHandler(
    enabled =
      replayRecord == null &&
        !onlineState.showOnlineSummary &&
        !showSummary &&
        activeScreen == ActiveScreen.SETTINGS
  ) {
    viewModel.closeSettings()
  }
  BackHandler(
    enabled =
      replayRecord == null &&
        !onlineState.showOnlineSummary &&
        !showSummary &&
        activeScreen == ActiveScreen.PLAYING
  ) {
    viewModel.returnToTitle()
  }

  TicTacToeTheme(
    themeMode = settings.themeMode,
    colorPalette = settings.colorPalette,
  ) {
    val colors = GameTheme.colors
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .background(colors.background)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .focusRequester(focusRequester)
          .focusable()
          .onPreviewKeyEvent { keyEvent ->
            if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            if (replayRecord != null) {
              return@onPreviewKeyEvent when (keyEvent.key) {
                Key.DirectionLeft -> {
                  viewModel.replayPrevious()
                  true
                }
                Key.DirectionRight -> {
                  viewModel.replayNext()
                  true
                }
                Key.Escape -> {
                  viewModel.closeReplay()
                  true
                }
                else -> false
              }
            }
            if (activeScreen == ActiveScreen.SETTINGS) {
              when (keyEvent.key) {
                Key.Escape -> {
                  viewModel.closeSettings()
                  true
                }
                else -> false
              }
            } else if (activeScreen == ActiveScreen.TITLE) {
              when (keyEvent.key) {
                Key.Enter,
                Key.Spacebar -> {
                  viewModel.startMatchFromTitle()
                  true
                }
                Key.M -> {
                  viewModel.toggleSound()
                  true
                }
                else -> false
              }
            } else if (boardState.playCategory.isOnline) {
              val cellIndex =
                when (keyEvent.key) {
                  Key.One,
                  Key.NumPad1 -> 0
                  Key.Two,
                  Key.NumPad2 -> 1
                  Key.Three,
                  Key.NumPad3 -> 2
                  Key.Four,
                  Key.NumPad4 -> 3
                  Key.Five,
                  Key.NumPad5 -> 4
                  Key.Six,
                  Key.NumPad6 -> 5
                  Key.Seven,
                  Key.NumPad7 -> 6
                  Key.Eight,
                  Key.NumPad8 -> 7
                  Key.Nine,
                  Key.NumPad9 -> 8
                  else -> null
                }
              when {
                cellIndex != null && onlineState.activeRoom != null -> {
                  viewModel.onOnlineCellTapped(cellIndex)
                  true
                }
                keyEvent.key == Key.M -> {
                  viewModel.toggleSound()
                  true
                }
                else -> false
              }
            } else {
              val cellIndex =
                when (keyEvent.key) {
                  Key.One,
                  Key.NumPad1 -> 0
                  Key.Two,
                  Key.NumPad2 -> 1
                  Key.Three,
                  Key.NumPad3 -> 2
                  Key.Four,
                  Key.NumPad4 -> 3
                  Key.Five,
                  Key.NumPad5 -> 4
                  Key.Six,
                  Key.NumPad6 -> 5
                  Key.Seven,
                  Key.NumPad7 -> 6
                  Key.Eight,
                  Key.NumPad8 -> 7
                  Key.Nine,
                  Key.NumPad9 -> 8
                  else -> null
                }
              when {
                cellIndex != null -> {
                  viewModel.onCellTapped(cellIndex)
                  true
                }
                keyEvent.key == Key.H -> {
                  viewModel.toggleHints()
                  true
                }
                keyEvent.key == Key.M -> {
                  viewModel.toggleSound()
                  true
                }
                keyEvent.key == Key.R -> {
                  viewModel.startNewGame()
                  true
                }
                else -> false
              }
            }
          },
    ) {
      val isWideLayout = maxWidth >= 600.dp

      AnimatedContent(
        targetState = activeScreen,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "screenTransition",
      ) { screen ->
        when (screen) {
          ActiveScreen.TITLE ->
            TitleScreen(
              settings = settings,
              stats = stats,
              strings = strings,
              isWideLayout = isWideLayout,
              onSelectCategory = viewModel::selectPlayCategory,
              onSelectDifficulty = viewModel::selectDifficulty,
              onSelectSymbol = viewModel::selectHumanSymbol,
              onOpenSettings = viewModel::openSettings,
              onStartMatch = viewModel::startMatchFromTitle,
            )

          ActiveScreen.PLAYING ->
            ArenaScreen(
              boardState = boardState,
              stats = stats,
              onlineState = onlineState,
              trendPoints = trendPoints,
              trendMatches = trendMatches,
              chartFilter = chartFilter,
              recentMatches = allMatches,
              currentLanguage = settings.language,
              strings = strings,
              isWideLayout = isWideLayout,
              onBackToMenu = viewModel::returnToTitle,
              onOpenSettings = viewModel::openSettings,
              onToggleHints = viewModel::toggleHints,
              onNewGame = { viewModel.startNewGame() },
              onCellClick = viewModel::onCellTapped,
              boardShakeEvent = boardShakeEvent,
              onInvalidBoardTouch = viewModel::onInvalidBoardTouch,
              onBoardShakeConsumed = viewModel::consumeBoardShakeEvent,
              onSelectCategory = viewModel::selectPlayCategory,
              onSelectDifficulty = viewModel::selectDifficulty,
              onSelectSymbol = viewModel::selectHumanSymbol,
              onSelectChartFilter = viewModel::selectChartFilter,
              onChartPointClick = viewModel::openReplayAtChartIndex,
              onOpenReplay = { record, queue -> viewModel.openReplay(record, queue) },
              onClearAllStats = viewModel::clearAllStats,
              onViewResult = viewModel::reopenSummaryModal,
              onSignInGoogle = { viewModel.signInWithGoogle(context) },
              onSignOut = { viewModel.signOutOnline(context) },
              onSyncNow = viewModel::syncLocalAndCloudMatches,
              onQuickMatch = viewModel::startQuickMatch,
              onCreatePrivateRoom = viewModel::createPrivateRoom,
              onCreatePublicRoom = viewModel::createPublicRoom,
              onJoinByCode = viewModel::joinRoomByCode,
              onLeaveOnlineRoom = viewModel::leaveOnlineRoom,
              onViewOnlineResult = viewModel::reopenOnlineSummary,
              onClearOnlineError = viewModel::clearOnlineError,
              onNewOnlineRoom = {
                val keepPublic = onlineState.activeRoom?.publicRoom ?: true
                viewModel.createNewRoomFromFinished(keepPublic)
              },
            )

          ActiveScreen.SETTINGS ->
            SettingsScreen(
              settings = settings,
              onlineState = onlineState,
              strings = strings,
              isWideLayout = isWideLayout,
              onBack = viewModel::closeSettings,
              onSelectLanguage = viewModel::setLanguage,
              onSelectThemeMode = viewModel::setThemeMode,
              onSelectColorPalette = viewModel::setColorPalette,
              onToggleSound = viewModel::toggleSound,
              onToggleHaptics = viewModel::toggleHaptics,
              onSignInGoogle = { viewModel.signInWithGoogle(context) },
              onSignOut = { viewModel.signOutOnline(context) },
              onSyncNow = viewModel::syncLocalAndCloudMatches,
              onDeleteAccount = { viewModel.deleteAccount(context) },
              onDismissDeleteStatus = viewModel::clearDeleteAccountStatus,
            )
        }
      }

      if (showSummary && boardState.outcome.isFinished && !boardState.playCategory.isOnline) {
        MatchSummaryModal(
          boardState = boardState,
          stats = stats,
          strings = strings,
          onPlayAgain = { viewModel.startNewGame() },
          onSwapSymbol = viewModel::swapSidesAndStart,
          onInspectBoard = viewModel::dismissSummaryModal,
        )
      }

      val activeOnlineRoom = onlineState.activeRoom
      val myUid = onlineState.user?.uid
      if (
        onlineState.showMatchReadyModal &&
          activeOnlineRoom != null &&
          activeOnlineRoom.status == com.example.firebase.OnlineRoom.STATUS_PLAYING &&
          !activeOnlineRoom.guestUid.isNullOrBlank() &&
          myUid != null
      ) {
        com.example.ui.screens.OnlineMatchReadyModal(
          room = activeOnlineRoom,
          myUid = myUid,
          strings = strings,
          onPlayNow = viewModel::dismissMatchReady,
        )
      }

      if (onlineState.showOnlineSummary && activeOnlineRoom != null && activeOnlineRoom.isTerminal && myUid != null) {
        OnlineSummaryModal(
          room = activeOnlineRoom,
          myUid = myUid,
          durationSeconds = onlineState.lastMatchDurationSeconds,
          onlineWins = onlineState.profile.onlineWins.coerceAtLeast(stats.onlineWins),
          onlineDraws = onlineState.profile.onlineDraws.coerceAtLeast(stats.onlineDraws),
          onlineLosses = onlineState.profile.onlineLosses.coerceAtLeast(stats.onlineLosses),
          strings = strings,
          onNewRoom = { viewModel.createNewRoomFromFinished(activeOnlineRoom.publicRoom) },
          onBackToLobby = viewModel::leaveOnlineRoom,
          onInspectBoard = viewModel::dismissOnlineSummary,
        )
      }

      replayRecord?.let { record ->
        MatchReplayModal(
          record = record,
          currentIndex = replayIndex,
          totalCount = replayQueue.size,
          strings = strings,
          onPrev = viewModel::replayPrevious,
          onNext = viewModel::replayNext,
          onDismiss = viewModel::closeReplay,
        )
      }
    }
  }
}
