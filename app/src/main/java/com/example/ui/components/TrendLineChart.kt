package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AiDifficulty
import com.example.game.ProjectedResult
import com.example.game.TrendPoint
import com.example.i18n.AppStrings
import com.example.ui.theme.GameTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

/**
 * Interactive Cumulative Last-10 Games Trend Line Chart.
 * - Smooth cubic Bezier lines (solid teal = Wins, dashed = Draws, coral/red = Losses)
 * - Tap directly on any point column in the chart OR on any #1..#10 chip below to open its board replay
 */
@Composable
fun TrendLineChartCard(
  points: List<TrendPoint>,
  activeFilter: AiDifficulty?,
  strings: AppStrings,
  onSelectFilter: (AiDifficulty?) -> Unit,
  onPointClick: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    // Filter chips (All / Easy / Medium / Optimal)
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilterChip(
        selected = activeFilter == null,
        onClick = { onSelectFilter(null) },
        label = { Text(strings.chartFilterAll, maxLines = 1) },
      )
      AiDifficulty.entries.forEach { diff ->
        FilterChip(
          selected = activeFilter == diff,
          onClick = { onSelectFilter(diff) },
          label = { Text(strings.difficultyLabel(diff), maxLines = 1) },
        )
      }
    }

    // Header + legend
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = strings.chartTitle,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = colors.textPrimary,
      )
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LegendDot(color = colors.winColor, label = strings.chartLegendWin)
        LegendDot(color = colors.drawColor, label = strings.chartLegendDraw)
        LegendDot(color = colors.loseColor, label = strings.chartLegendLoss)
      }
    }

    Surface(
      modifier = Modifier.fillMaxWidth().height(152.dp),
      shape = RoundedCornerShape(14.dp),
      color = colors.surfaceSubtle,
      border = BorderStroke(1.dp, colors.border),
    ) {
      if (points.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
          Text(
            text = strings.chartEmptyHint,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
          )
        }
      } else {
        val rawMax =
          points
            .maxOf { maxOf(it.cumulativeWins, it.cumulativeDraws, it.cumulativeLosses) }
            .coerceAtLeast(4)
        // Ensure maxVal is even so the halfway tick (50% line) is always an exact whole game count
        val maxVal = if (rawMax % 2 != 0) rawMax + 1 else rawMax

        Box(
          modifier =
            Modifier.fillMaxSize()
              .padding(start = 12.dp, end = 16.dp, top = 14.dp, bottom = 22.dp),
        ) {
          // Y-axis numeric labels
          Column(
            modifier = Modifier.align(Alignment.CenterStart).padding(bottom = 2.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            for (tick in listOf(maxVal, maxVal / 2, 0)) {
              Text(
                text = tick.toString(),
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                  ),
                color = colors.textSecondary,
              )
              if (tick != 0) Spacer(modifier = Modifier.weight(1f))
            }
          }

          Canvas(
            modifier =
              Modifier.fillMaxSize()
                .padding(start = 24.dp, top = 4.dp, bottom = 4.dp)
                .pointerInput(points) {
                  detectTapGestures { offset ->
                    if (points.size == 1) {
                      onPointClick(0)
                    } else if (size.width > 0) {
                      val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                      val idx = (ratio * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                      onPointClick(idx)
                    }
                  }
                }
                .testTag("trend_chart_canvas"),
          ) {
            val w = size.width
            val h = size.height
            val dashGrid = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

            for (step in 0..4) {
              val y = h * (step / 4f)
              drawLine(
                color = colors.border.copy(alpha = 0.7f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashGrid,
              )
            }

            fun xFor(i: Int): Float =
              if (points.size == 1) w / 2f else w * (i.toFloat() / (points.size - 1))

            fun yFor(v: Int): Float = h - (v.toFloat() / maxVal) * h

            fun drawSeries(values: List<Int>, color: Color, dashed: Boolean) {
              val path = Path()
              values.forEachIndexed { i, v ->
                val x = xFor(i)
                val y = yFor(v)
                if (i == 0) {
                  path.moveTo(x, y)
                } else {
                  val prevX = xFor(i - 1)
                  val prevY = yFor(values[i - 1])
                  val midX = (prevX + x) / 2f
                  path.cubicTo(midX, prevY, midX, y, x, y)
                }
              }
              if (values.size > 1) {
                drawPath(
                  path = path,
                  color = color,
                  style =
                    Stroke(
                      width = 2.2.dp.toPx(),
                      cap = StrokeCap.Round,
                      join = StrokeJoin.Round,
                      pathEffect =
                        if (dashed) PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f) else null,
                    ),
                )
              }
              values.forEachIndexed { i, v ->
                drawCircle(
                  color = color,
                  radius = 3.8.dp.toPx(),
                  center = Offset(xFor(i), yFor(v)),
                )
              }
            }

            drawSeries(points.map { it.cumulativeDraws }, colors.drawColor, dashed = true)
            drawSeries(points.map { it.cumulativeLosses }, colors.loseColor, dashed = false)
            drawSeries(points.map { it.cumulativeWins }, colors.winColor, dashed = false)
          }

          // X-axis start/end labels
          Row(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 24.dp),
            horizontalArrangement =
              if (points.size == 1) Arrangement.Center else Arrangement.SpaceBetween,
          ) {
            if (points.size == 1) {
              Text(
                text = "#1",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = colors.textSecondary,
              )
            } else {
              Text(
                text = "#${points.first().matchNumber}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = colors.textSecondary,
              )
              Text(
                text = "#${points.last().matchNumber}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = colors.textSecondary,
              )
            }
          }
        }
      }
    }

    // Interactive #1..#10 Replay Strip directly linked to chart points
    if (points.isNotEmpty()) {
      Text(
        text = strings.chartTapToReplay,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary,
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        points.forEachIndexed { index, pt ->
          val dotColor =
            when (pt.result) {
              ProjectedResult.WIN -> colors.winColor
              ProjectedResult.DRAW -> colors.drawColor
              ProjectedResult.LOSE -> colors.loseColor
            }
          val chipBg =
            when (pt.result) {
              ProjectedResult.WIN -> colors.winSoft
              ProjectedResult.DRAW -> colors.drawSoft
              ProjectedResult.LOSE -> colors.loseSoft
            }
          Surface(
            onClick = { onPointClick(index) },
            shape = RoundedCornerShape(999.dp),
            color = chipBg,
            border = BorderStroke(1.dp, dotColor.copy(alpha = 0.28f)),
            modifier = Modifier.testTag("chart_replay_chip_${pt.matchNumber}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
              Text(
                text = "#${pt.matchNumber}",
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                  ),
                color = dotColor,
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  val colors = GameTheme.colors
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.width(10.dp).height(2.5.dp).background(color, RoundedCornerShape(2.dp)))
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
      color = colors.textSecondary,
    )
  }
}
