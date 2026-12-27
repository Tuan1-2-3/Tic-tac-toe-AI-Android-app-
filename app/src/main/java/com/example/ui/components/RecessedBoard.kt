package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.MoveEvaluation
import com.example.game.Player
import com.example.game.ProjectedResult
import com.example.i18n.AppStrings
import com.example.ui.theme.GameTheme
import com.example.viewmodel.BoardShakeEvent
import com.example.viewmodel.BoardShakeSignal
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Exact recessed-tray 3x3 board matching the web screenshots:
 * - Warm sand / ocean blue / dark graphite outer tray
 * - 9 raised individual rounded tile cards
 * - Subtle top-left index numbers 1..9
 * - Top-right "Mới" / "New" badge on the last placed move
 * - Bottom "★ Hòa" / "★ Thắng" / "Thua" pill badge when hints are enabled
 * - Animated bold X/O stroke drawing & thick teal winning strike-through line
 */
@Composable
fun RecessedTicTacToeBoard(
  board: List<Player?>,
  winningLine: List<Int>?,
  lastPlacedIndex: Int?,
  showHints: Boolean,
  cellEvaluations: Map<Int, MoveEvaluation>,
  enabled: Boolean,
  strings: AppStrings,
  onCellClick: (Int) -> Unit,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
  shakeEvent: BoardShakeEvent? = null,
  onInvalidTouch: (() -> Unit)? = null,
  onShakeConsumed: (() -> Unit)? = null,
) {
  val colors = GameTheme.colors
  val trayPadding: Dp = if (compact) 10.dp else 12.dp
  val cellGap: Dp = if (compact) 7.dp else 9.dp
  val cellCorner: Dp = if (compact) 12.dp else 16.dp

  val winLineProgress = remember { Animatable(0f) }
  LaunchedEffect(winningLine) {
    if (winningLine != null) {
      winLineProgress.snapTo(0f)
      winLineProgress.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
      )
    } else {
      winLineProgress.snapTo(0f)
    }
  }

  val shakeOffsetDp = remember { Animatable(0f) }
  val shakeScale = remember { Animatable(1f) }
  LaunchedEffect(shakeEvent?.id) {
    val event = shakeEvent ?: return@LaunchedEffect
    if (compact) return@LaunchedEffect
    try {
      when (event.signal) {
        BoardShakeSignal.INVALID_TAP -> {
          val steps = listOf(10f, -10f, 8f, -7f, 4f, -3f, 0f)
          for (target in steps) {
            shakeOffsetDp.animateTo(
              targetValue = target,
              animationSpec = tween(durationMillis = 42, easing = FastOutSlowInEasing),
            )
          }
        }
        BoardShakeSignal.WIN -> {
          val pulseJob = launch {
            shakeScale.animateTo(1.024f, tween(durationMillis = 120))
            shakeScale.animateTo(1f, tween(durationMillis = 220))
          }
          val steps = listOf(6f, -6f, 4f, -3f, 0f)
          for (target in steps) {
            shakeOffsetDp.animateTo(
              targetValue = target,
              animationSpec = tween(durationMillis = 56, easing = FastOutSlowInEasing),
            )
          }
          pulseJob.join()
        }
        BoardShakeSignal.LOSE -> {
          val steps = listOf(12f, -12f, 9f, -8f, 5f, -4f, 2f, 0f)
          for (target in steps) {
            shakeOffsetDp.animateTo(
              targetValue = target,
              animationSpec = tween(durationMillis = 50, easing = FastOutSlowInEasing),
            )
          }
        }
      }
    } finally {
      shakeOffsetDp.snapTo(0f)
      shakeScale.snapTo(1f)
      onShakeConsumed?.invoke()
    }
  }

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .aspectRatio(1f)
        .graphicsLayer {
          translationX = shakeOffsetDp.value.dp.toPx()
          scaleX = shakeScale.value
          scaleY = shakeScale.value
        },
    shape = RoundedCornerShape(if (compact) 20.dp else 24.dp),
    color = colors.boardTray,
    border = BorderStroke(1.dp, colors.border),
  ) {
    val edgeSlipModifier =
      if (!compact && onInvalidTouch != null) {
        Modifier.pointerInput(onInvalidTouch) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var lastPos = down.position
            var slippedOut = false
            while (true) {
              val event = awaitPointerEvent(pass = PointerEventPass.Final)
              val change = event.changes.firstOrNull { it.id == down.id } ?: break
              lastPos = change.position
              if (
                lastPos.x < 0f ||
                  lastPos.x > size.width.toFloat() ||
                  lastPos.y < 0f ||
                  lastPos.y > size.height.toFloat()
              ) {
                slippedOut = true
              }
              if (!change.pressed) {
                val verticalScrollLikely =
                  abs(lastPos.y - down.position.y) > size.height * 0.45f &&
                    abs(lastPos.x - down.position.x) < size.width * 0.2f
                if (slippedOut && !verticalScrollLikely) {
                  onInvalidTouch()
                }
                break
              }
            }
          }
        }
      } else {
        Modifier
      }

    Box(modifier = Modifier.fillMaxSize().then(edgeSlipModifier)) {
      // Catches taps that land directly on the outer tray border, padding, or gaps between cells
      if (!compact && onInvalidTouch != null) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .pointerInput(onInvalidTouch) { detectTapGestures { onInvalidTouch() } }
              .testTag("board_margin_catcher")
        )
      }

      Box(modifier = Modifier.fillMaxSize().padding(trayPadding)) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(cellGap),
        ) {
          for (row in 0 until 3) {
            Row(
              modifier = Modifier.weight(1f).fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(cellGap),
            ) {
              for (col in 0 until 3) {
                val index = row * 3 + col
                val value = board[index]
                val isWinningCell = winningLine?.contains(index) == true
                val isLastMove = lastPlacedIndex == index && value != null && !compact
                val evaluation =
                  if (showHints && value == null && !compact) cellEvaluations[index] else null
                val isCellValid = enabled && value == null

                val cellBg =
                  when {
                    isWinningCell -> colors.winSoft
                    else -> colors.cellSurface
                  }
                val cellBorderColor =
                  when {
                    isWinningCell -> colors.winColor
                    isLastMove -> colors.cellBorder
                    else -> colors.cellBorder
                  }
                val borderWidth = if (isWinningCell) 1.6.dp else 1.dp

                val cd =
                  if (value == null) strings.cellEmptyCd(row + 1, col + 1)
                  else strings.cellFilledCd(row + 1, col + 1, value.symbol)

                Surface(
                  modifier =
                    Modifier.weight(1f)
                      .aspectRatio(1f)
                      .semantics { contentDescription = cd }
                      .clickable(
                        enabled = !compact && (isCellValid || onInvalidTouch != null),
                        interactionSource = remember { MutableInteractionSource() },
                        indication = if (isCellValid) ripple(bounded = true) else null,
                        role = Role.Button,
                        onClick = { onCellClick(index) },
                      )
                      .testTag(if (compact) "replay_cell_$index" else "board_cell_$index"),
                  shape = RoundedCornerShape(cellCorner),
                  color = cellBg,
                  border = BorderStroke(borderWidth, cellBorderColor),
                  shadowElevation = if (colors.isDark || compact) 0.dp else 1.dp,
                ) {
                Box(modifier = Modifier.fillMaxSize()) {
                  // Subtle top-left cell number 1–9
                  Text(
                    text = (index + 1).toString(),
                    style =
                      MaterialTheme.typography.bodySmall.copy(
                        fontSize = if (compact) 9.sp else 11.sp,
                        fontWeight = FontWeight.Medium,
                      ),
                    color = colors.textSecondary.copy(alpha = 0.65f),
                    modifier =
                      Modifier.align(Alignment.TopStart)
                        .padding(start = if (compact) 5.dp else 8.dp, top = if (compact) 3.dp else 5.dp),
                  )

                  // Subtle "Mới" / "New" pill on most recent move
                  if (isLastMove) {
                    Text(
                      text = strings.newCellBadge,
                      style =
                        MaterialTheme.typography.bodySmall.copy(
                          fontSize = 10.sp,
                          fontWeight = FontWeight.SemiBold,
                        ),
                      color = colors.textSecondary,
                      modifier = Modifier.align(Alignment.TopEnd).padding(end = 8.dp, top = 5.dp),
                    )
                  }

                  // Animated X or O mark
                  if (value != null) {
                    AnimatedMarkGlyph(
                      player = value,
                      color = if (value == Player.X) colors.xColor else colors.oColor,
                      compact = compact,
                      animate = !compact,
                    )
                  }

                  // Bottom teal/amber/red Hint badge inside empty cell (matches r1-midgame-hints)
                  if (evaluation != null) {
                    val (badgeFg, badgeBg, showStar) =
                      when (evaluation.result) {
                        ProjectedResult.WIN -> Triple(colors.winColor, colors.winSoft, true)
                        ProjectedResult.DRAW -> Triple(colors.winColor, colors.winSoft, true)
                        ProjectedResult.LOSE -> Triple(colors.loseColor, colors.loseSoft, false)
                      }
                    Box(
                      modifier =
                        Modifier.align(Alignment.BottomCenter)
                          .padding(horizontal = 6.dp, vertical = 6.dp)
                          .fillMaxWidth()
                          .background(color = badgeBg, shape = RoundedCornerShape(8.dp))
                          .padding(vertical = 4.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                      ) {
                        if (showStar) {
                          Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(11.dp),
                          )
                          Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text(
                          text = strings.hintBadge(evaluation.result),
                          style =
                            MaterialTheme.typography.labelSmall.copy(
                              fontSize = 11.sp,
                              fontWeight = FontWeight.Bold,
                            ),
                          color = badgeFg,
                          maxLines = 1,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Winning strike-through line (always teal-emerald matching all web screenshots!)
      if (winningLine != null && winningLine.size == 3 && winLineProgress.value > 0f) {
        val strikeColor = colors.winColor
        Canvas(modifier = Modifier.fillMaxSize()) {
          val cellW = size.width / 3f
          val cellH = size.height / 3f
          val startIdx = winningLine.first()
          val endIdx = winningLine.last()
          val startCenter = Offset((startIdx % 3 + 0.5f) * cellW, (startIdx / 3 + 0.5f) * cellH)
          val endCenter = Offset((endIdx % 3 + 0.5f) * cellW, (endIdx / 3 + 0.5f) * cellH)

          // Extend slightly past center of end cells for a crisp editorial slash
          val dx = endCenter.x - startCenter.x
          val dy = endCenter.y - startCenter.y
          val ext = if (compact) 0.14f else 0.16f
          val s = Offset(startCenter.x - dx * ext * 0.5f, startCenter.y - dy * ext * 0.5f)
          val e = Offset(endCenter.x + dx * ext * 0.5f, endCenter.y + dy * ext * 0.5f)
          val cur =
            Offset(
              x = s.x + (e.x - s.x) * winLineProgress.value,
              y = s.y + (e.y - s.y) * winLineProgress.value,
            )

          drawLine(
            color = strikeColor,
            start = s,
            end = cur,
            strokeWidth = if (compact) 4.5.dp.toPx() else 6.5.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      }
      }
    }
  }
}

@Composable
private fun AnimatedMarkGlyph(
  player: Player,
  color: Color,
  compact: Boolean,
  animate: Boolean,
) {
  val progress = remember { Animatable(if (animate) 0f else 1f) }
  LaunchedEffect(player, animate) {
    if (animate) {
      progress.snapTo(0f)
      progress.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing),
      )
    } else {
      progress.snapTo(1f)
    }
  }

  Canvas(modifier = Modifier.fillMaxSize()) {
    // Proportional editorial sizing matching the original web screenshots:
    // clean centered glyph occupying ~42% of the tile with generous breathing room
    val scale = if (compact) 0.46f else 0.40f
    val glyphSize = size.minDimension * scale
    val strokeWidth =
      if (compact) (glyphSize * 0.19f).coerceIn(2.8.dp.toPx(), 4.8.dp.toPx())
      else (glyphSize * 0.165f).coerceIn(4.8.dp.toPx(), 7.5.dp.toPx())

    val left = (size.width - glyphSize) / 2f
    val top = (size.height - glyphSize) / 2f
    val right = left + glyphSize
    val bottom = top + glyphSize
    val p = progress.value

    if (player == Player.X) {
      val leg1 = (p * 2f).coerceIn(0f, 1f)
      val leg2 = ((p - 0.5f) * 2f).coerceIn(0f, 1f)

      if (leg1 > 0f) {
        drawLine(
          color = color,
          start = Offset(left, top),
          end = Offset(left + glyphSize * leg1, top + glyphSize * leg1),
          strokeWidth = strokeWidth,
          cap = StrokeCap.Round,
        )
      }
      if (leg2 > 0f) {
        drawLine(
          color = color,
          start = Offset(right, top),
          end = Offset(right - glyphSize * leg2, top + glyphSize * leg2),
          strokeWidth = strokeWidth,
          cap = StrokeCap.Round,
        )
      }
    } else {
      drawArc(
        color = color,
        startAngle = -90f,
        sweepAngle = 360f * p,
        useCenter = false,
        topLeft = Offset(left, top),
        size = Size(glyphSize, glyphSize),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )
    }
  }
}
