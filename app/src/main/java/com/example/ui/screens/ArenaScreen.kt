package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MatchRecord
import com.example.firebase.OnlineUiState
import com.example.game.AiDifficulty
import com.example.game.AppLanguage
import com.example.game.GameOutcome
import com.example.game.PlayCategory
import com.example.game.Player
import com.example.game.StatsSnapshot
import com.example.game.TrendPoint
import com.example.i18n.AppStrings
import com.example.ui.components.OriginalWebLinkChip
import com.example.ui.components.RecessedTicTacToeBoard
import com.example.ui.components.SettingsIconButton
import com.example.ui.components.SymbolTurnBadge
import com.example.ui.components.TrendLineChartCard
import com.example.ui.theme.GameTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.BoardShakeEvent
import com.example.viewmodel.BoardUiState

/**
 * Faithful Playing Arena matching:
 * - Desktop / Tablet 2-column split (r1-playing-desktop, r1-midgame-hints, r9-replay-ocean-desktop, r5-chart-dark)
 * - Phone single-column scroll layout (r1-mobile_c3a0889a.png)
 */
@Composable
fun ArenaScreen(
  boardState: BoardUiState,
  stats: StatsSnapshot,
  onlineState: OnlineUiState,
  trendPoints: List<TrendPoint>,
  trendMatches: List<MatchRecord>,
  chartFilter: AiDifficulty?,
  recentMatches: List<MatchRecord>,
  currentLanguage: AppLanguage,
  strings: AppStrings,
  isWideLayout: Boolean,
  onBackToMenu: () -> Unit,
  onOpenSettings: () -> Unit,
  onToggleHints: () -> Unit,
  onNewGame: () -> Unit,
  onCellClick: (Int) -> Unit,
  boardShakeEvent: BoardShakeEvent?,
  onInvalidBoardTouch: () -> Unit,
  onBoardShakeConsumed: () -> Unit,
  onSelectCategory: (PlayCategory) -> Unit,
  onSelectDifficulty: (AiDifficulty) -> Unit,
  onSelectSymbol: (Player) -> Unit,
  onSelectChartFilter: (AiDifficulty?) -> Unit,
  onChartPointClick: (Int) -> Unit,
  onOpenReplay: (MatchRecord, List<MatchRecord>) -> Unit,
  onClearAllStats: () -> Unit,
  onViewResult: () -> Unit,
  onSignInGoogle: () -> Unit,
  onSignOut: () -> Unit,
  onSyncNow: () -> Unit,
  onQuickMatch: () -> Unit,
  onCreatePrivateRoom: () -> Unit,
  onCreatePublicRoom: () -> Unit,
  onJoinByCode: (String) -> Unit,
  onLeaveOnlineRoom: () -> Unit,
  onViewOnlineResult: () -> Unit,
  onClearOnlineError: () -> Unit,
  modifier: Modifier = Modifier,
  onNewOnlineRoom: () -> Unit = {},
) {
  val colors = GameTheme.colors
  var showClearDialog by remember { mutableStateOf(false) }

  if (showClearDialog) {
    AlertDialog(
      onDismissRequest = { showClearDialog = false },
      containerColor = colors.surface,
      title = { Text(strings.clearDialogTitle, color = colors.textPrimary) },
      text = { Text(strings.clearDialogBody, color = colors.textSecondary) },
      confirmButton = {
        TextButton(
          onClick = {
            showClearDialog = false
            onClearAllStats()
          },
          modifier = Modifier.testTag("confirm_clear_stats"),
        ) {
          Text(strings.confirm, color = colors.loseColor)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearDialog = false }) {
          Text(strings.cancel, color = colors.textSecondary)
        }
      },
    )
  }

  Column(modifier = modifier.fillMaxSize().background(colors.background)) {
    // Top bar
    if (isWideLayout) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          BackToMenuButton(strings = strings, onClick = onBackToMenu)
          Text(
            text = strings.headerTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (!boardState.playCategory.isOnline) {
            HintsToggleButton(
              active = boardState.showHints,
              strings = strings,
              showKeyHint = true,
              onClick = onToggleHints,
            )
            NewGameTopButton(strings = strings, showKeyHint = true, onClick = onNewGame)
          }
          SettingsIconButton(strings = strings, onClick = onOpenSettings)
        }
      }
    } else {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          BackToMenuButton(strings = strings, onClick = onBackToMenu)
          Spacer(modifier = Modifier.width(8.dp))
          SettingsIconButton(strings = strings, onClick = onOpenSettings)
        }
        if (!boardState.playCategory.isOnline) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            HintsToggleButton(
              active = boardState.showHints,
              strings = strings,
              showKeyHint = false,
              onClick = onToggleHints,
            )
            NewGameTopButton(
              strings = strings,
              showKeyHint = false,
              onClick = onNewGame,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    HorizontalDivider(color = colors.border)

    // Main Arena Body
    if (isWideLayout) {
      Row(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .testTag("arena_scroll_container")
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top,
      ) {
        // Left: Online Content OR Turn header + Board + AI Tactical Insight
        Column(
          modifier = Modifier.weight(1f).widthIn(max = 460.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (boardState.playCategory.isOnline) {
            OnlineModeContent(
              onlineState = onlineState,
              strings = strings,
              shakeEvent = boardShakeEvent,
              onSignInGoogle = onSignInGoogle,
              onSignOut = onSignOut,
              onSyncNow = onSyncNow,
              onQuickMatch = onQuickMatch,
              onCreatePrivateRoom = onCreatePrivateRoom,
              onCreatePublicRoom = onCreatePublicRoom,
              onJoinByCode = onJoinByCode,
              onCellClick = onCellClick,
              onInvalidTouch = onInvalidBoardTouch,
              onShakeConsumed = onBoardShakeConsumed,
              onLeaveRoom = onLeaveOnlineRoom,
              onViewResult = onViewOnlineResult,
              onClearError = onClearOnlineError,
              onNewRoom = onNewOnlineRoom,
            )
          } else {
            TurnStatusHeader(
              boardState = boardState,
              strings = strings,
              onViewResult = onViewResult,
            )
            RecessedTicTacToeBoard(
              board = boardState.board,
              winningLine = boardState.winningLine,
              lastPlacedIndex = boardState.lastPlacedIndex,
              showHints = boardState.showHints,
              cellEvaluations = boardState.cellEvaluations,
              enabled = boardState.isHumanTurn,
              strings = strings,
              onCellClick = onCellClick,
              shakeEvent = boardShakeEvent,
              onInvalidTouch = onInvalidBoardTouch,
              onShakeConsumed = onBoardShakeConsumed,
            )
            AiInsightCard(
              boardState = boardState,
              currentLanguage = currentLanguage,
              strings = strings,
            )
          }
        }

        // Right: Unified Control & Stats Card
        RightControlAndStatsCard(
          boardState = boardState,
          stats = stats,
          onlineState = onlineState,
          trendPoints = trendPoints,
          trendMatches = trendMatches,
          chartFilter = chartFilter,
          recentMatches = recentMatches,
          strings = strings,
          onSelectCategory = onSelectCategory,
          onSelectDifficulty = onSelectDifficulty,
          onSelectSymbol = onSelectSymbol,
          onSelectChartFilter = onSelectChartFilter,
          onChartPointClick = onChartPointClick,
          onOpenReplay = onOpenReplay,
          onRequestClearStats = { showClearDialog = true },
          onOpenSettings = onOpenSettings,
          modifier = Modifier.weight(0.95f).widthIn(min = 330.dp, max = 440.dp),
        )
      }

      // Desktop Footer
      HorizontalDivider(color = colors.border)
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = strings.footerDesktopHint,
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OriginalWebLinkChip(label = strings.webLinkShort)
          if (boardState.playCategory.isVsAi) {
            Text(
              text = strings.versusSummary(boardState.humanSymbol.symbol, boardState.aiSymbol.symbol),
              style = MaterialTheme.typography.bodySmall,
              color = colors.textSecondary,
            )
          }
        }
      }
    } else {
      Column(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (boardState.playCategory.isOnline) {
          OnlineModeContent(
            onlineState = onlineState,
            strings = strings,
            shakeEvent = boardShakeEvent,
            onSignInGoogle = onSignInGoogle,
            onSignOut = onSignOut,
            onSyncNow = onSyncNow,
            onQuickMatch = onQuickMatch,
            onCreatePrivateRoom = onCreatePrivateRoom,
            onCreatePublicRoom = onCreatePublicRoom,
            onJoinByCode = onJoinByCode,
            onCellClick = onCellClick,
            onInvalidTouch = onInvalidBoardTouch,
            onShakeConsumed = onBoardShakeConsumed,
            onLeaveRoom = onLeaveOnlineRoom,
            onViewResult = onViewOnlineResult,
            onClearError = onClearOnlineError,
            onNewRoom = onNewOnlineRoom,
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
          )
        } else {
          TurnStatusHeader(
            boardState = boardState,
            strings = strings,
            onViewResult = onViewResult,
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
          )
          RecessedTicTacToeBoard(
            board = boardState.board,
            winningLine = boardState.winningLine,
            lastPlacedIndex = boardState.lastPlacedIndex,
            showHints = boardState.showHints,
            cellEvaluations = boardState.cellEvaluations,
            enabled = boardState.isHumanTurn,
            strings = strings,
            onCellClick = onCellClick,
            shakeEvent = boardShakeEvent,
            onInvalidTouch = onInvalidBoardTouch,
            onShakeConsumed = onBoardShakeConsumed,
            modifier = Modifier.widthIn(max = 440.dp),
          )
          AiInsightCard(
            boardState = boardState,
            currentLanguage = currentLanguage,
            strings = strings,
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
          )
        }
        RightControlAndStatsCard(
          boardState = boardState,
          stats = stats,
          onlineState = onlineState,
          trendPoints = trendPoints,
          trendMatches = trendMatches,
          chartFilter = chartFilter,
          recentMatches = recentMatches,
          strings = strings,
          onSelectCategory = onSelectCategory,
          onSelectDifficulty = onSelectDifficulty,
          onSelectSymbol = onSelectSymbol,
          onSelectChartFilter = onSelectChartFilter,
          onChartPointClick = onChartPointClick,
          onOpenReplay = onOpenReplay,
          onRequestClearStats = { showClearDialog = true },
          onOpenSettings = onOpenSettings,
          modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
        )
        OriginalWebLinkChip(label = strings.webLinkLabel)
        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }
}

@Composable
private fun BackToMenuButton(strings: AppStrings, onClick: () -> Unit) {
  val colors = GameTheme.colors
  OutlinedButton(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, colors.border),
    modifier = Modifier.height(40.dp).testTag("back_to_menu_button"),
  ) {
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
      contentDescription = null,
      tint = colors.textPrimary,
      modifier = Modifier.size(16.dp),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = strings.backToMenu,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
      color = colors.textPrimary,
      maxLines = 1,
    )
  }
}

@Composable
private fun HintsToggleButton(
  active: Boolean,
  strings: AppStrings,
  showKeyHint: Boolean,
  onClick: () -> Unit,
) {
  val colors = GameTheme.colors
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (active) colors.winSoft else colors.surface,
    border = BorderStroke(1.dp, if (active) colors.winBorder else colors.border),
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .height(40.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(role = Role.Switch, onClick = onClick)
        .testTag("hints_toggle_button"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = if (active) Icons.Rounded.Lightbulb else Icons.Outlined.Lightbulb,
        contentDescription = null,
        tint = if (active) colors.winColor else colors.textPrimary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = if (showKeyHint) "${strings.hintsButton} [H]" else strings.hintsButton,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = if (active) colors.winColor else colors.textPrimary,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun NewGameTopButton(
  strings: AppStrings,
  showKeyHint: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  Button(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = colors.primaryButton,
        contentColor = colors.onPrimaryButton,
      ),
    modifier = modifier.height(40.dp).testTag("new_game_button"),
  ) {
    Icon(
      imageVector = Icons.Rounded.Refresh,
      contentDescription = null,
      modifier = Modifier.size(16.dp),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = if (showKeyHint) "${strings.newGameButton} [R]" else strings.newGameButton,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
      maxLines = 1,
    )
  }
}

@Composable
private fun TurnStatusHeader(
  boardState: BoardUiState,
  strings: AppStrings,
  onViewResult: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  val winner =
    when (boardState.outcome) {
      GameOutcome.WIN_X -> Player.X
      GameOutcome.WIN_O -> Player.O
      else -> null
    }

  val badgePlayer =
    when (boardState.outcome) {
      GameOutcome.DRAW -> null
      GameOutcome.WIN_X -> Player.X
      GameOutcome.WIN_O -> Player.O
      GameOutcome.PLAYING -> boardState.currentTurn
    }

  val (headline, headlineColor) =
    when {
      boardState.outcome == GameOutcome.DRAW -> strings.outcomeDrawTitle to colors.textPrimary
      boardState.outcome.isFinished && !boardState.playCategory.isVsAi -> {
        val sym = winner?.symbol ?: 'X'
        strings.outcomePlayerWinTitle(sym) to (if (winner == Player.X) colors.xColor else colors.oColor)
      }
      boardState.outcome.isFinished && winner == boardState.humanSymbol ->
        strings.outcomeYouWinTitle to colors.winColor
      boardState.outcome.isFinished -> strings.outcomeAiWinTitle to colors.oColor
      !boardState.playCategory.isVsAi ->
        strings.turnPlayer(boardState.currentTurn.symbol) to colors.textPrimary
      boardState.isAiThinking -> strings.turnAi(boardState.aiSymbol.symbol) to colors.textPrimary
      else -> strings.turnYour(boardState.currentTurn.symbol) to colors.textPrimary
    }

  val sub =
    when (boardState.playCategory) {
      PlayCategory.TWO_PLAYER ->
        "${strings.modeTwoPlayers} · ${strings.moveProgress(boardState.moveCount)}"
      PlayCategory.ONLINE ->
        "${strings.modeOnline} · ${strings.moveProgress(boardState.moveCount)}"
      PlayCategory.VS_AI ->
        "${strings.difficultyFullLabel(boardState.difficulty)} · ${strings.moveProgress(boardState.moveCount)}"
    }

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      SymbolTurnBadge(player = badgePlayer)
      Spacer(modifier = Modifier.width(12.dp))
      Column {
        Text(
          text = headline,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = headlineColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = sub,
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary,
          maxLines = 1,
        )
      }
    }

    if (boardState.outcome.isFinished) {
      Spacer(modifier = Modifier.width(8.dp))
      OutlinedButton(
        onClick = onViewResult,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.height(38.dp).testTag("view_result_button"),
      ) {
        Text(
          text = strings.viewResultButton,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          color = colors.textPrimary,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun AiInsightCard(
  boardState: BoardUiState,
  currentLanguage: AppLanguage,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  val insight = boardState.aiInsight
  val rightMetric: String? =
    when {
      !boardState.playCategory.isVsAi -> null
      insight.nodesEvaluated > 0 ->
        strings.insightNodesMs(
          strings.formatNodes(insight.nodesEvaluated, currentLanguage),
          insight.elapsedMs,
        )
      else -> strings.insightReadyStatus
    }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Outlined.Psychology,
            contentDescription = null,
            tint = colors.oColor,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.insightTitle,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
          )
        }
        if (rightMetric != null) {
          Text(
            text = rightMetric,
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
              ),
            color = colors.textSecondary,
            maxLines = 1,
            modifier = Modifier.testTag("insight_right_status"),
          )
        }
      }
      Spacer(modifier = Modifier.height(5.dp))
      Text(
        text = strings.insightText(insight, boardState.playCategory == PlayCategory.TWO_PLAYER),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary,
      )
    }
  }
}

@Composable
private fun RightControlAndStatsCard(
  boardState: BoardUiState,
  stats: StatsSnapshot,
  onlineState: OnlineUiState,
  trendPoints: List<TrendPoint>,
  trendMatches: List<MatchRecord>,
  chartFilter: AiDifficulty?,
  recentMatches: List<MatchRecord>,
  strings: AppStrings,
  onSelectCategory: (PlayCategory) -> Unit,
  onSelectDifficulty: (AiDifficulty) -> Unit,
  onSelectSymbol: (Player) -> Unit,
  onSelectChartFilter: (AiDifficulty?) -> Unit,
  onChartPointClick: (Int) -> Unit,
  onOpenReplay: (MatchRecord, List<MatchRecord>) -> Unit,
  onRequestClearStats: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(22.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
    shadowElevation = if (colors.isDark) 0.dp else 1.dp,
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Play Mode
      Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.pickPlayMode,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
          )
          if (boardState.playCategory.isOnline) {
            Text(
              text = strings.onlineLabelRight,
              style = MaterialTheme.typography.bodySmall,
              color = colors.textSecondary,
            )
          }
        }
        PlayModeSegmentedBar(
          selected = boardState.playCategory,
          strings = strings,
          onSelect = onSelectCategory,
        )
      }

      // Online Account & Record Card (matches web screenshot with Settings button)
      if (boardState.playCategory.isOnline) {
        val onlineUser = onlineState.user
        val syncSubtitle =
          when (onlineState.syncStatus) {
            com.example.firebase.CloudSyncStatus.SYNCING -> strings.onlineSyncSyncing
            com.example.firebase.CloudSyncStatus.SYNCED -> strings.onlineSyncFirestoreSynced
            com.example.firebase.CloudSyncStatus.ERROR -> strings.onlineSyncError
            com.example.firebase.CloudSyncStatus.IDLE -> strings.onlineSyncFirestoreSynced
          }
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("arena_online_account_card"),
          shape = RoundedCornerShape(16.dp),
          color = colors.surfaceSubtle,
          border = BorderStroke(1.dp, colors.border),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Public,
                contentDescription = null,
                tint = colors.winColor,
                modifier = Modifier.padding(top = 2.dp).size(18.dp),
              )
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = onlineUser?.displayName ?: strings.settingsNotSignedIn,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = colors.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (onlineUser != null) {
                  Text(
                    text = syncSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color =
                      if (onlineState.syncStatus == com.example.firebase.CloudSyncStatus.ERROR)
                        colors.loseColor
                      else colors.textSecondary,
                  )
                }
              }
            }

            if (onlineUser != null) {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = strings.onlineRecordTitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondary,
                  )
                  Text(
                    text =
                      strings.statsRecordCompact(
                        onlineState.profile.onlineWins,
                        onlineState.profile.onlineDraws,
                        onlineState.profile.onlineLosses,
                      ),
                    style =
                      MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                      ),
                    color = colors.textPrimary,
                  )
                }
              }
            }

            OutlinedButton(
              onClick = onOpenSettings,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, colors.border),
              modifier =
                Modifier.fillMaxWidth().height(48.dp).testTag("arena_online_settings_button"),
            ) {
              Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
              )
            }
          }
        }
      }

      // Difficulty & Symbol Pickers (when AI / Tournament)
      if (boardState.playCategory.isVsAi) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = strings.pickDifficulty,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = colors.textPrimary,
            )
            Text(
              text = strings.difficultyFullLabel(boardState.difficulty),
              style = MaterialTheme.typography.bodySmall,
              color = colors.textSecondary,
            )
          }
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = colors.surfaceMuted,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(3.dp),
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              AiDifficulty.entries.forEach { diff ->
                val isSelected = diff == boardState.difficulty
                Surface(
                  shape = RoundedCornerShape(9.dp),
                  color = if (isSelected) colors.surface else Color.Transparent,
                  modifier =
                    Modifier.weight(1f)
                      .minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(9.dp))
                      .semantics { selected = isSelected }
                      .clickable(role = Role.RadioButton) { onSelectDifficulty(diff) }
                      .testTag("arena_diff_${diff.name.lowercase()}"),
                ) {
                  Box(
                    modifier = Modifier.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = strings.difficultyLabel(diff),
                      style =
                        MaterialTheme.typography.labelMedium.copy(
                          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                      color = if (isSelected) colors.textPrimary else colors.textSecondary,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = strings.pickSymbolTitle,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = colors.textPrimary,
            )
            Text(
              text =
                if (boardState.humanSymbol == Player.X) strings.youGoFirst else strings.aiGoFirst,
              style = MaterialTheme.typography.bodySmall,
              color = colors.textSecondary,
            )
          }
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = colors.surfaceMuted,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(3.dp),
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Player.entries.forEach { sym ->
                val isSelected = sym == boardState.humanSymbol
                val textColor =
                  if (isSelected) {
                    if (sym == Player.X) colors.xColor else colors.oColor
                  } else colors.textSecondary
                Surface(
                  shape = RoundedCornerShape(9.dp),
                  color = if (isSelected) colors.surface else Color.Transparent,
                  modifier =
                    Modifier.weight(1f)
                      .minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(9.dp))
                      .semantics { selected = isSelected }
                      .clickable(role = Role.RadioButton) { onSelectSymbol(sym) }
                      .testTag("arena_symbol_${sym.symbol.lowercase()}"),
                ) {
                  Box(
                    modifier = Modifier.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text =
                        if (sym == Player.X) strings.symbolXCompact else strings.symbolOCompact,
                      style =
                        MaterialTheme.typography.labelMedium.copy(
                          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                      color = textColor,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }
        }
      }

      HorizontalDivider(color = colors.border)

      // Statistics Card Section
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.BarChart,
              contentDescription = null,
              tint = colors.textPrimary,
              modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = strings.statsTitle,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = colors.textPrimary,
            )
          }
          Text(
            text = strings.statsTotalGames(stats.aiMatches),
            style =
              MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = colors.textSecondary,
          )
        }

        // 3 Stat Tiles
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MiniStatTile(
            label = if (boardState.playCategory.isVsAi) strings.statsYouWon else strings.statsP1Won,
            value = if (boardState.playCategory.isVsAi) stats.humanWins else stats.xWins,
            valueColor = colors.winColor,
            modifier = Modifier.weight(1f),
          )
          MiniStatTile(
            label = strings.statsDraws,
            value = stats.draws,
            valueColor = colors.textPrimary,
            modifier = Modifier.weight(1f),
          )
          MiniStatTile(
            label = if (boardState.playCategory.isVsAi) strings.statsAiWon else strings.statsP2Won,
            value = if (boardState.playCategory.isVsAi) stats.aiWins else stats.oWins,
            valueColor = colors.oColor,
            modifier = Modifier.weight(1f),
          )
        }

        // Rates & Streaks 2-col table
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatLineItem(
              label = strings.statsWinRate,
              value = "${stats.winRatePercent}%",
            )
            HorizontalDivider(color = colors.border)
            StatLineItem(
              label = strings.statsWinStreak,
              value = "${stats.currentWinStreak} ${strings.statsBestPrefix(stats.bestWinStreak)}",
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatLineItem(
              label = strings.statsUnbeatenRate,
              value = "${stats.unbeatenRatePercent}%",
            )
            HorizontalDivider(color = colors.border)
            StatLineItem(
              label = strings.statsUnbeatenStreak,
              value =
                "${stats.currentUnbeatenStreak} ${strings.statsBestPrefix(stats.bestUnbeatenStreak)}",
            )
          }
        }

        // By AI Difficulty breakdown
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
          Text(
            text = strings.statsByDifficulty,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = colors.textSecondary,
          )
          AiDifficulty.entries.forEach { diff ->
            val rec = stats.forDifficulty(diff)
            val isBold = diff == boardState.difficulty
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = strings.difficultyFullLabel(diff),
                style =
                  MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                  ),
                color = if (isBold) colors.textPrimary else colors.textSecondary,
              )
              Text(
                text =
                  if (rec.total == 0) strings.statsNotPlayed
                  else strings.statsRecordCompact(rec.wins, rec.draws, rec.losses),
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (rec.total > 0) FontWeight.Bold else FontWeight.Normal,
                  ),
                color = if (rec.total > 0) colors.textPrimary else colors.textSecondary,
              )
            }
          }
        }
      }

      // Trend Chart (with interactive #1..#10 replay points)
      if (stats.aiMatches > 0) {
        HorizontalDivider(color = colors.border)
        TrendLineChartCard(
          points = trendPoints,
          activeFilter = chartFilter,
          strings = strings,
          onSelectFilter = onSelectChartFilter,
          onPointClick = onChartPointClick,
        )
      }

      HorizontalDivider(color = colors.border)

      // Recent History section synced to the 10 games on the chart (newest first)
      val displayQueue = if (trendMatches.isNotEmpty()) trendMatches else recentMatches.take(10).asReversed()
      val chartIndexById =
        trendMatches.mapIndexed { index, m -> m.id to (index + 1) }.toMap()

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = strings.historyTitle,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
          )
          if (recentMatches.isNotEmpty()) {
            Row(
              modifier =
                Modifier.clip(RoundedCornerShape(8.dp))
                  .clickable(onClick = onRequestClearStats)
                  .padding(horizontal = 6.dp, vertical = 4.dp)
                  .testTag("clear_stats_button"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = strings.historyClearStats,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
              )
            }
          }
        }

        if (displayQueue.isEmpty()) {
          Text(
            text = strings.historyEmpty,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
          )
        } else {
          Text(
            text = strings.historyTapToReplay,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
          )
          displayQueue.asReversed().forEach { record ->
            RecentHistoryRow(
              record = record,
              chartNumber = chartIndexById[record.id],
              strings = strings,
              onClick = { onOpenReplay(record, displayQueue) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MiniStatTile(
  label: String,
  value: Int,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = colors.surfaceSubtle,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value.toString(),
        style =
          MaterialTheme.typography.titleLarge.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
          ),
        color = valueColor,
      )
    }
  }
}

@Composable
private fun StatLineItem(label: String, value: String) {
  val colors = GameTheme.colors
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = colors.textSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = value,
      style =
        MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 11.sp,
        ),
      color = colors.textPrimary,
      maxLines = 1,
    )
  }
}

@Composable
private fun RecentHistoryRow(
  record: MatchRecord,
  chartNumber: Int?,
  strings: AppStrings,
  onClick: () -> Unit,
) {
  val colors = GameTheme.colors
  val (label, labelColor) =
    when {
      record.outcome == GameOutcome.DRAW -> strings.drawShort to colors.drawColor
      record.category == PlayCategory.ONLINE -> {
        val iWon =
          (record.outcome == GameOutcome.WIN_X && record.humanPlayer == Player.X) ||
            (record.outcome == GameOutcome.WIN_O && record.humanPlayer == Player.O)
        if (iWon) strings.winShort to colors.winColor else strings.lossShort to colors.loseColor
      }
      !record.category.isVsAi -> {
        val sym = if (record.outcome == GameOutcome.WIN_X) 'X' else 'O'
        sym.toString() to (if (sym == 'X') colors.xColor else colors.oColor)
      }
      (record.outcome == GameOutcome.WIN_X && record.humanPlayer == Player.X) ||
        (record.outcome == GameOutcome.WIN_O && record.humanPlayer == Player.O) ->
        strings.winShort to colors.winColor
      else -> strings.lossShort to colors.loseColor
    }

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .clickable(role = Role.Button, onClick = onClick)
        .testTag("history_replay_row_${record.id}"),
    shape = RoundedCornerShape(10.dp),
    color = colors.surfaceSubtle,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        if (chartNumber != null) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = colors.surfaceMuted,
            border = BorderStroke(1.dp, colors.border),
          ) {
            Text(
              text = "#$chartNumber",
              style =
                MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp,
                ),
              color = colors.textPrimary,
              modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = labelColor,
          maxLines = 1,
        )
        Text(
          text =
            when (record.category) {
              PlayCategory.VS_AI ->
                " · ${strings.difficultyLabel(record.difficulty)} · ${strings.historySymbolPrefix(record.humanPlayer.symbol)}"
              PlayCategory.ONLINE ->
                " · ${strings.modeOnline} · ${strings.historySymbolPrefix(record.humanPlayer.symbol)}"
              PlayCategory.TWO_PLAYER ->
                " · ${strings.modeTwoPlayers}"
            },
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Text(
          text = "${strings.historyMovesCount(record.moveCount)} · ${record.durationSeconds}s",
          style =
            MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.sp,
            ),
          color = colors.textSecondary,
          maxLines = 1,
        )
        Icon(
          imageVector = Icons.Outlined.Visibility,
          contentDescription = null,
          tint = colors.textSecondary,
          modifier = Modifier.size(14.dp),
        )
      }
    }
  }
}
