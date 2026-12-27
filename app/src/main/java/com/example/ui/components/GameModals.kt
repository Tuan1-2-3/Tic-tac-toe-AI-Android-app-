package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.MatchRecord
import com.example.game.GameOutcome
import com.example.game.MinimaxEngine
import com.example.game.PlayCategory
import com.example.game.Player
import com.example.game.StatsSnapshot
import com.example.i18n.AppStrings
import com.example.ui.theme.GameTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.BoardUiState
import kotlin.random.Random

/**
 * Match Summary Modal matching r9-summary-modal-desktop & media_1795316644986:
 * - Celebratory confetti burst on player win
 * - Outcome icon tile + title + description
 * - 3 compact stat tiles: Moves, Time (seconds), Unbeaten/Tournament Streak
 * - Overall record line
 * - Primary Next Round button + Swap X/O + Inspect Board buttons
 */
@Composable
fun MatchSummaryModal(
  boardState: BoardUiState,
  stats: StatsSnapshot,
  strings: AppStrings,
  onPlayAgain: () -> Unit,
  onSwapSymbol: () -> Unit,
  onInspectBoard: () -> Unit,
) {
  val colors = GameTheme.colors
  val winner =
    when (boardState.outcome) {
      GameOutcome.WIN_X -> Player.X
      GameOutcome.WIN_O -> Player.O
      else -> null
    }
  val humanWon = boardState.playCategory.isVsAi && winner == boardState.humanSymbol
  val humanLost = boardState.playCategory.isVsAi && winner != null && winner != boardState.humanSymbol
  val isDraw = boardState.outcome == GameOutcome.DRAW
  val diffName = strings.difficultyFullLabel(boardState.difficulty)

  val (title, body, icon, accent, accentSoft) =
    when {
      isDraw ->
        ModalVisual(
          strings.outcomeDrawTitle,
          strings.outcomeDrawBody(diffName),
          Icons.Outlined.Handshake,
          colors.drawColor,
          colors.drawSoft,
        )
      !boardState.playCategory.isVsAi -> {
        val sym = winner?.symbol ?: 'X'
        val c = if (winner == Player.X) colors.xColor else colors.oColor
        val soft = if (winner == Player.X) colors.xSoft else colors.oSoft
        ModalVisual(
          strings.outcomePlayerWinTitle(sym),
          strings.outcomePlayerWinBody(sym, boardState.moveCount),
          Icons.Rounded.EmojiEvents,
          c,
          soft,
        )
      }
      humanWon ->
        ModalVisual(
          strings.outcomeYouWinTitle,
          strings.outcomeYouWinBody(strings.difficultyLabel(boardState.difficulty), boardState.moveCount),
          Icons.Rounded.EmojiEvents,
          colors.winColor,
          colors.winSoft,
        )
      else ->
        ModalVisual(
          strings.outcomeAiWinTitle,
          strings.outcomeAiWinBody(diffName),
          Icons.Outlined.Shield,
          colors.oColor,
          colors.oSoft,
        )
    }

  Dialog(
    onDismissRequest = onInspectBoard,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black.copy(alpha = 0.25f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onInspectBoard,
          ),
      contentAlignment = Alignment.Center,
    ) {
      if (humanWon || (!boardState.playCategory.isVsAi && winner != null)) {
        ConfettiBurstOverlay(modifier = Modifier.fillMaxSize())
      }

      Surface(
        modifier =
          Modifier.padding(20.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {},
            )
            .testTag("match_summary_modal"),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 8.dp,
      ) {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()).padding(22.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Row(verticalAlignment = Alignment.Top) {
            Surface(
              modifier = Modifier.size(48.dp),
              shape = RoundedCornerShape(14.dp),
              color = accentSoft,
              border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = icon,
                  contentDescription = null,
                  tint = accent,
                  modifier = Modifier.size(24.dp),
                )
              }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
                color = colors.textPrimary,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
              )
            }
          }

          val isVsAi = boardState.playCategory.isVsAi
          Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            SummaryStatTile(
              label = strings.modalMoves,
              value = boardState.moveCount.toString(),
              valueColor = colors.textPrimary,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            SummaryStatTile(
              label = strings.modalTime,
              value = "${boardState.lastDurationSeconds}s",
              valueColor = colors.textPrimary,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            if (isVsAi) {
              SummaryStatTile(
                label = strings.modalUnbeatenStreak,
                value = stats.currentUnbeatenStreak.toString(),
                valueColor = colors.winColor,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("modal_streak_tile"),
              )
            }
          }

          HorizontalDivider(color = colors.border)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                if (isVsAi) strings.statsSummaryLine(stats.humanWins, stats.draws, stats.aiWins)
                else
                  strings.twoPlayerSummaryLine(
                    stats.twoPlayerXWins,
                    stats.twoPlayerDraws,
                    stats.twoPlayerOWins,
                  ),
              style = MaterialTheme.typography.bodySmall,
              color = colors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f).testTag("modal_stats_summary_line"),
            )
          }

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = onPlayAgain,
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = colors.primaryButton,
                  contentColor = colors.onPrimaryButton,
                ),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("modal_play_again_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.modalPlayAgain,
                style = MaterialTheme.typography.labelLarge,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (boardState.playCategory.isVsAi) {
                OutlinedButton(
                  onClick = onSwapSymbol,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, colors.border),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("modal_swap_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(17.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = strings.modalSwapSymbol,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              OutlinedButton(
                onClick = onInspectBoard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.weight(1f).height(48.dp).testTag("modal_inspect_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Visibility,
                  contentDescription = null,
                  tint = colors.textPrimary,
                  modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = strings.modalInspectBoard,
                  color = colors.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}

private data class ModalVisual(
  val title: String,
  val body: String,
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
  val accent: Color,
  val accentSoft: Color,
)

@Composable
private fun SummaryStatTile(
  label: String,
  value: String,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = colors.surfaceSubtle,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Column(
      modifier = Modifier.fillMaxHeight().padding(horizontal = 10.dp, vertical = 11.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
        color = colors.textSecondary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = value,
        style =
          MaterialTheme.typography.titleLarge.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
          ),
        color = valueColor,
        maxLines = 1,
      )
    }
  }
}

/**
 * Match Replay Modal matching r9-replay-ocean-desktop_0a109a82.png.
 */
@Composable
fun MatchReplayModal(
  record: MatchRecord,
  currentIndex: Int,
  totalCount: Int,
  strings: AppStrings,
  onPrev: () -> Unit,
  onNext: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = GameTheme.colors
  val board = remember(record.boardSnapshot) { MinimaxEngine.deserializeBoard(record.boardSnapshot) }
  val (outcomeLabel, outcomeColor) =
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

  val hasQueue = totalCount > 1
  val canPrev = hasQueue && currentIndex > 0
  val canNext = hasQueue && currentIndex < totalCount - 1

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black.copy(alpha = 0.25f))
          .onPreviewKeyEvent { keyEvent ->
            if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (keyEvent.key) {
              Key.DirectionLeft -> {
                if (canPrev) onPrev()
                true
              }
              Key.DirectionRight -> {
                if (canNext) onNext()
                true
              }
              Key.Escape -> {
                onDismiss()
                true
              }
              else -> false
            }
          }
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onDismiss,
          ),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier =
          Modifier.padding(20.dp)
            .widthIn(max = 390.dp)
            .fillMaxWidth()
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {},
            )
            .testTag("match_replay_modal"),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 8.dp,
      ) {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = strings.replayTitle,
                  style = MaterialTheme.typography.titleLarge,
                  color = colors.textPrimary,
                )
                if (hasQueue && currentIndex >= 0) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.border),
                  ) {
                    Text(
                      text = "#${currentIndex + 1}/$totalCount",
                      style =
                        MaterialTheme.typography.labelSmall.copy(
                          fontFamily = JetBrainsMonoFontFamily,
                          fontWeight = FontWeight.Bold,
                        ),
                      color = colors.textPrimary,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }
              }
              Spacer(modifier = Modifier.height(3.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = outcomeLabel,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = outcomeColor,
                )
                Text(
                  text =
                    when (record.category) {
                      PlayCategory.VS_AI ->
                        " · ${strings.difficultyLabel(record.difficulty)} · ${strings.historySymbolPrefix(record.humanPlayer.symbol)} · ${strings.historyMovesCount(record.moveCount)} · ${record.durationSeconds}s"
                      PlayCategory.ONLINE ->
                        " · ${strings.modeOnline} · ${strings.historySymbolPrefix(record.humanPlayer.symbol)} · ${strings.historyMovesCount(record.moveCount)} · ${record.durationSeconds}s"
                      PlayCategory.TWO_PLAYER ->
                        " · ${strings.modeTwoPlayers} · ${strings.historyMovesCount(record.moveCount)} · ${record.durationSeconds}s"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.textSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            IconButton(onClick = onDismiss) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = strings.close,
                tint = colors.textSecondary,
              )
            }
          }

          RecessedTicTacToeBoard(
            board = board,
            winningLine = record.winningIndices,
            lastPlacedIndex = null,
            showHints = false,
            cellEvaluations = emptyMap(),
            enabled = false,
            strings = strings,
            onCellClick = {},
            compact = true,
          )

          if (hasQueue) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = onPrev,
                enabled = canPrev,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.border),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("replay_prev_button"),
              ) {
                Text(
                  text = "← ${strings.replayPrev}",
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = colors.primaryButton,
                    contentColor = colors.onPrimaryButton,
                  ),
                modifier = Modifier.weight(1f).height(48.dp).testTag("replay_close_button"),
              ) {
                Text(
                  text = strings.close,
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 1,
                )
              }
              OutlinedButton(
                onClick = onNext,
                enabled = canNext,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.border),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("replay_next_button"),
              ) {
                Text(
                  text = "${strings.replayNext} →",
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          } else {
            Button(
              onClick = onDismiss,
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = colors.primaryButton,
                  contentColor = colors.onPrimaryButton,
                ),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("replay_close_button"),
            ) {
              Text(text = strings.close, style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }
  }
}

@Composable
fun ConfettiBurstOverlay(modifier: Modifier = Modifier) {
  val palette =
    remember {
      listOf(
        Color(0xFF0F766E), // Deep Teal
        Color(0xFFC93B2B), // Crimson Red
        Color(0xFF1D5EE3), // Royal Blue
        Color(0xFFD97706), // Warm Amber
        Color(0xFF10B981), // Emerald
        Color(0xFF38BDF8), // Sky Blue
      )
    }

  val particles =
    remember {
      val rng = Random(System.currentTimeMillis())
      List(78) { i ->
        // Erupt from 3 firework bursts (left, center-top, right) like the original win animation
        val originX =
          when (i % 3) {
            0 -> 0.24f + rng.nextFloat() * 0.08f
            1 -> 0.46f + rng.nextFloat() * 0.08f
            else -> 0.68f + rng.nextFloat() * 0.08f
          }
        val originY =
          when (i % 3) {
            0 -> 0.30f + rng.nextFloat() * 0.08f
            1 -> 0.22f + rng.nextFloat() * 0.08f
            else -> 0.30f + rng.nextFloat() * 0.08f
          }
        val angleRad = rng.nextDouble(0.0, Math.PI * 2.0)
        val speed = 0.24f + rng.nextFloat() * 0.50f
        ConfettiParticle(
          originX = originX,
          originY = originY,
          vx = (kotlin.math.cos(angleRad) * speed * 0.85f).toFloat(),
          vy = (kotlin.math.sin(angleRad) * speed - 0.32f).toFloat(),
          gravity = 0.72f + rng.nextFloat() * 0.36f,
          swayAmp = 0.015f + rng.nextFloat() * 0.025f,
          swayFreq = 5f + rng.nextFloat() * 5f,
          rotation = rng.nextFloat() * 360f,
          spinSpeed = (rng.nextFloat() - 0.5f) * 520f,
          sizeDp = 5f + rng.nextFloat() * 5.5f,
          shape =
            when (i % 5) {
              0, 1 -> ParticleShape.CIRCLE
              2, 3 -> ParticleShape.RIBBON
              else -> ParticleShape.SQUARE
            },
          color = palette[i % palette.size],
        )
      }
    }

  val anim = remember { Animatable(0f) }
  LaunchedEffect(Unit) {
    anim.animateTo(1f, animationSpec = tween(durationMillis = 2800, easing = LinearEasing))
  }

  Canvas(modifier = modifier) {
    val t = anim.value
    if (t >= 0.99f) return@Canvas
    // Fast pop-in, smooth fade out in final 40% of the burst
    val alpha =
      when {
        t < 0.06f -> t / 0.06f
        t > 0.60f -> ((1f - t) / 0.40f).coerceIn(0f, 1f)
        else -> 1f
      }
    val timeSec = t * 1.65f

    for (p in particles) {
      val sway = kotlin.math.sin((timeSec * p.swayFreq).toDouble()).toFloat() * p.swayAmp
      val x = (p.originX + p.vx * timeSec + sway) * size.width
      val y = (p.originY + p.vy * timeSec + 0.5f * p.gravity * timeSec * timeSec) * size.height
      if (y in -32f..size.height + 32f && x in -32f..size.width + 32f) {
        val sz = p.sizeDp.dp.toPx()
        val particleColor = p.color.copy(alpha = alpha)
        when (p.shape) {
          ParticleShape.CIRCLE ->
            drawCircle(
              color = particleColor,
              radius = sz * 0.48f,
              center = Offset(x, y),
            )
          ParticleShape.RIBBON ->
            rotate(degrees = p.rotation + p.spinSpeed * timeSec, pivot = Offset(x, y)) {
              drawRect(
                color = particleColor,
                topLeft = Offset(x - sz * 0.72f, y - sz * 0.24f),
                size = Size(sz * 1.44f, sz * 0.48f),
              )
            }
          ParticleShape.SQUARE ->
            rotate(degrees = p.rotation + p.spinSpeed * timeSec, pivot = Offset(x, y)) {
              drawRect(
                color = particleColor,
                topLeft = Offset(x - sz * 0.42f, y - sz * 0.42f),
                size = Size(sz * 0.84f, sz * 0.84f),
              )
            }
        }
      }
    }
  }
}

private enum class ParticleShape {
  CIRCLE,
  RIBBON,
  SQUARE,
}

private data class ConfettiParticle(
  val originX: Float,
  val originY: Float,
  val vx: Float,
  val vy: Float,
  val gravity: Float,
  val swayAmp: Float,
  val swayFreq: Float,
  val rotation: Float,
  val spinSpeed: Float,
  val sizeDp: Float,
  val shape: ParticleShape,
  val color: Color,
)
