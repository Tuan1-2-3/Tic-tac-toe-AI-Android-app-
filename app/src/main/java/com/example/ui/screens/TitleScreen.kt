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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AiDifficulty
import com.example.game.GameSettings
import com.example.game.PlayCategory
import com.example.game.Player
import com.example.game.StatsSnapshot
import com.example.i18n.AppStrings
import com.example.ui.components.BrandLogoCard
import com.example.ui.components.OriginalWebLinkChip
import com.example.ui.components.SettingsIconButton
import com.example.ui.theme.GameTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Faithful Title / Setup screen matching:
 * - Tablet/PC (isWideLayout): 2-column centered layout (r1-title-desktop_06baace0.png)
 * - Phone (vertical): sleek stacked scroll layout (Screenshot_2026-12-20-14-44-06 & 14-43-59)
 */
@Composable
fun TitleScreen(
  settings: GameSettings,
  stats: StatsSnapshot,
  strings: AppStrings,
  isWideLayout: Boolean,
  onSelectCategory: (PlayCategory) -> Unit,
  onSelectDifficulty: (AiDifficulty) -> Unit,
  onSelectSymbol: (Player) -> Unit,
  onOpenSettings: () -> Unit,
  onStartMatch: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors

  Column(
    modifier = modifier.fillMaxSize().background(colors.background),
  ) {
    // Top bar
    if (isWideLayout) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = strings.headerTitle,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = colors.textPrimary,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = strings.headerSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
          )
          SettingsIconButton(strings = strings, onClick = onOpenSettings)
        }
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        val quickText = strings.quickStatsHeader(stats.aiMatches, stats.humanWins, stats.winRatePercent)
        val quickParts = quickText.split("·")
        val styledQuickStats =
          buildAnnotatedString {
            quickParts.forEachIndexed { idx, part ->
              if (idx > 0) append("·")
              if (idx == 1) {
                withStyle(
                  SpanStyle(
                    color = colors.winColor,
                    fontWeight = FontWeight.SemiBold,
                  )
                ) {
                  append(part)
                }
              } else {
                append(part)
              }
            }
          }
        Text(
          text = styledQuickStats,
          style =
            MaterialTheme.typography.bodySmall.copy(
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Medium,
              fontSize = 12.sp,
              letterSpacing = 0.sp,
              fontFeatureSettings = "tnum",
            ),
          color = colors.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        SettingsIconButton(strings = strings, onClick = onOpenSettings)
      }
    }

    // Center content
    if (isWideLayout) {
      Box(
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
      ) {
        Row(
          modifier =
            Modifier.widthIn(max = 1040.dp)
              .fillMaxWidth()
              .padding(horizontal = 32.dp, vertical = 20.dp),
          horizontalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.Top,
        ) {
          // Left hero column (pinned near top so Start Match is always above the fold on landscape tablets)
          Column(
            modifier = Modifier.weight(1f).widthIn(max = 420.dp).padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
          ) {
            BrandLogoCard(size = 76.dp)
            Text(
              text = strings.heroTitle,
              style =
                MaterialTheme.typography.displayLarge.copy(
                  fontSize = 48.sp,
                  lineHeight = 52.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = (-0.96).sp,
                ),
              color = colors.textPrimary,
            )
            Text(
              text = strings.heroDescription,
              style = MaterialTheme.typography.bodyLarge,
              color = colors.textSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            StartMatchButton(
              strings = strings,
              isOnlineSelected = settings.playCategory.isOnline,
              onClick = onStartMatch,
            )
          }

          // Right setup card
          SetupCard(
            settings = settings,
            strings = strings,
            onSelectCategory = onSelectCategory,
            onSelectDifficulty = onSelectDifficulty,
            onSelectSymbol = onSelectSymbol,
            modifier = Modifier.weight(1.05f).widthIn(max = 440.dp),
          )
        }
      }
    } else {
      Column(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        Spacer(modifier = Modifier.height(2.dp))
        BrandLogoCard(size = 68.dp)
        Text(
          text = strings.heroTitle,
          style =
            MaterialTheme.typography.displayLarge.copy(
              fontSize = 36.sp,
              lineHeight = 40.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = (-0.72).sp,
            ),
          color = colors.textPrimary,
        )
        Text(
          text = strings.heroDescription,
          style = MaterialTheme.typography.bodyLarge,
          color = colors.textSecondary,
        )
        StartMatchButton(
          strings = strings,
          isOnlineSelected = settings.playCategory.isOnline,
          onClick = onStartMatch,
        )

        SetupCard(
          settings = settings,
          strings = strings,
          onSelectCategory = onSelectCategory,
          onSelectDifficulty = onSelectDifficulty,
          onSelectSymbol = onSelectSymbol,
          modifier = Modifier.fillMaxWidth(),
        )

        // Subtle original web link on mobile footer
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          OriginalWebLinkChip(label = strings.webLinkLabel)
        }

        Column(
          modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = strings.footerEngine,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
          )
        }
      }
    }

    // Desktop Footer with subtle original web link hint
    if (isWideLayout) {
      HorizontalDivider(color = colors.border)
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = strings.footerTitleHint,
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OriginalWebLinkChip(label = strings.webLinkShort)
          Text(
            text = strings.footerEngine,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
          )
        }
      }
    }
  }
}

@Composable
private fun StartMatchButton(
  strings: AppStrings,
  isOnlineSelected: Boolean,
  onClick: () -> Unit,
) {
  val colors = GameTheme.colors
  Button(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = colors.primaryButton,
        contentColor = colors.onPrimaryButton,
      ),
    modifier = Modifier.height(52.dp).testTag("start_match_button"),
  ) {
    Text(
      text = if (isOnlineSelected) strings.openOnlineLobby else strings.startMatch,
      style =
        MaterialTheme.typography.titleSmall.copy(
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = (-0.1).sp,
        ),
      modifier = Modifier.padding(horizontal = 6.dp),
    )
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
      contentDescription = null,
      modifier = Modifier.size(18.dp),
    )
  }
}

@Composable
private fun SetupCard(
  settings: GameSettings,
  strings: AppStrings,
  onSelectCategory: (PlayCategory) -> Unit,
  onSelectDifficulty: (AiDifficulty) -> Unit,
  onSelectSymbol: (Player) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(24.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
    shadowElevation = if (colors.isDark) 0.dp else 1.dp,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Play Mode Selector
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = strings.pickPlayMode,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = colors.textPrimary,
        )
        PlayModeSegmentedBar(
          selected = settings.playCategory,
          strings = strings,
          onSelect = onSelectCategory,
        )
      }

      // Difficulty Selector (when vs AI / Tournament)
      if (settings.playCategory.isVsAi) {
        HorizontalDivider(color = colors.border)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.pickDifficulty,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = colors.textPrimary,
            )
            Text(
              text = strings.canChangeAnytime,
              style = MaterialTheme.typography.bodySmall,
              color = colors.textSecondary,
            )
          }

          DifficultyOptionCard(
            title = strings.diffEasy,
            description = strings.diffEasyDesc,
            icon = Icons.Rounded.AutoAwesome,
            iconTint = Color(0xFFD97706),
            selected = settings.difficulty == AiDifficulty.EASY,
            selectLabel = strings.selectLabel,
            selectedLabel = strings.selectedLabel,
            onClick = { onSelectDifficulty(AiDifficulty.EASY) },
            testTag = "title_diff_easy",
          )
          DifficultyOptionCard(
            title = strings.diffMedium,
            description = strings.diffMediumDesc,
            icon = Icons.Outlined.Shield,
            iconTint = colors.winColor,
            selected = settings.difficulty == AiDifficulty.MEDIUM,
            selectLabel = strings.selectLabel,
            selectedLabel = strings.selectedLabel,
            onClick = { onSelectDifficulty(AiDifficulty.MEDIUM) },
            testTag = "title_diff_medium",
          )
          DifficultyOptionCard(
            title = strings.diffOptimal,
            description = strings.diffOptimalDesc,
            icon = Icons.Outlined.Psychology,
            iconTint = colors.oColor,
            selected = settings.difficulty == AiDifficulty.OPTIMAL,
            selectLabel = strings.selectLabel,
            selectedLabel = strings.selectedLabel,
            onClick = { onSelectDifficulty(AiDifficulty.OPTIMAL) },
            testTag = "title_diff_optimal",
          )
        }

        HorizontalDivider(color = colors.border)

        // Symbol Picker
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = strings.pickSymbolTitle,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            SymbolChoiceCard(
              player = Player.X,
              title = strings.symbolXCard,
              subtitle = strings.youGoFirst,
              selected = settings.humanSymbol == Player.X,
              onClick = { onSelectSymbol(Player.X) },
              modifier = Modifier.weight(1f),
            )
            SymbolChoiceCard(
              player = Player.O,
              title = strings.symbolOCard,
              subtitle = strings.aiGoFirst,
              selected = settings.humanSymbol == Player.O,
              onClick = { onSelectSymbol(Player.O) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      } else if (settings.playCategory == PlayCategory.ONLINE) {
        HorizontalDivider(color = colors.border)
        OnlineModeInfoCard(strings = strings)
      } else if (settings.playCategory == PlayCategory.TWO_PLAYER) {
        HorizontalDivider(color = colors.border)
        TwoPlayerModeInfoCard(strings = strings)
        TwoPlayerOpeningSymbolSelector(
          selectedSymbol = settings.humanSymbol,
          strings = strings,
          onSelectSymbol = onSelectSymbol,
        )
      }
    }
  }
}

@Composable
private fun OnlineModeInfoCard(strings: AppStrings) {
  val colors = GameTheme.colors
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("online_mode_info_card"),
    shape = RoundedCornerShape(16.dp),
    color = colors.surfaceSubtle,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Public,
          contentDescription = null,
          tint = colors.winColor,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = strings.onlineInfoTitle,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = colors.textPrimary,
        )
      }
      Text(
        text = strings.onlineInfoBody,
        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
        color = colors.textSecondary,
      )
      Text(
        text = strings.onlineOfflineModeNote,
        style = MaterialTheme.typography.labelSmall,
        color = colors.textSecondary.copy(alpha = 0.85f),
      )
    }
  }
}

@Composable
private fun TwoPlayerModeInfoCard(strings: AppStrings) {
  val colors = GameTheme.colors
  val description =
    buildAnnotatedString {
      append(strings.twoPlayerInfoBeforeX)
      withStyle(SpanStyle(color = colors.xColor, fontWeight = FontWeight.Bold)) { append("X") }
      append(strings.twoPlayerInfoBetweenXO)
      withStyle(SpanStyle(color = colors.oColor, fontWeight = FontWeight.Bold)) { append("O") }
      append(strings.twoPlayerInfoAfterO)
    }

  Surface(
    modifier = Modifier.fillMaxWidth().testTag("two_player_mode_info_card"),
    shape = RoundedCornerShape(16.dp),
    color = colors.surfaceSubtle,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Group,
          contentDescription = null,
          tint = colors.oColor,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = strings.twoPlayerInfoTitle,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = colors.textPrimary,
        )
      }
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
        color = colors.textSecondary,
      )
    }
  }
}

@Composable
private fun TwoPlayerOpeningSymbolSelector(
  selectedSymbol: Player,
  strings: AppStrings,
  onSelectSymbol: (Player) -> Unit,
) {
  val colors = GameTheme.colors
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = strings.twoPlayerOpeningSymbolTitle,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = colors.textPrimary,
      )
      Text(
        text = strings.twoPlayerP1First,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary,
      )
    }
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      color = colors.surfaceMuted,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Player.entries.forEach { sym ->
          val isSelected = sym == selectedSymbol
          val labelColor =
            if (isSelected) {
              if (sym == Player.X) colors.xColor else colors.oColor
            } else {
              colors.textSecondary
            }
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isSelected) colors.surface else Color.Transparent,
            shadowElevation = if (isSelected && !colors.isDark) 1.dp else 0.dp,
            border =
              if (isSelected) BorderStroke(1.dp, colors.border) else null,
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .semantics { selected = isSelected }
                .clickable(role = Role.RadioButton) { onSelectSymbol(sym) }
                .testTag("two_player_opening_symbol_${sym.symbol.lowercase()}"),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text =
                  if (sym == Player.X) strings.twoPlayerSymbolX else strings.twoPlayerSymbolO,
                style =
                  MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  ),
                color = labelColor,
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

@Composable
fun PlayModeSegmentedBar(
  selected: PlayCategory,
  strings: AppStrings,
  onSelect: (PlayCategory) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = colors.surfaceMuted,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      PlayCategory.entries.forEach { category ->
        val isSelected = category == selected
        val icon =
          when (category) {
            PlayCategory.VS_AI -> Icons.Outlined.SmartToy
            PlayCategory.ONLINE -> Icons.Outlined.Public
            PlayCategory.TWO_PLAYER -> Icons.Outlined.Group
          }
        val iconTint =
          when (category) {
            PlayCategory.VS_AI -> colors.xColor
            PlayCategory.ONLINE -> colors.winColor
            PlayCategory.TWO_PLAYER -> colors.oColor
          }

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (isSelected) colors.surface else Color.Transparent,
          shadowElevation = if (isSelected && !colors.isDark) 1.dp else 0.dp,
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(10.dp))
              .semantics { this.selected = isSelected }
              .clickable(role = Role.Tab) { onSelect(category) }
              .testTag("category_${category.name.lowercase()}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            if (icon != null) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) iconTint else colors.textSecondary,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
              text = strings.categoryLabel(category),
              style =
                MaterialTheme.typography.labelMedium.copy(
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                ),
              color = if (isSelected) colors.textPrimary else colors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DifficultyOptionCard(
  title: String,
  description: String,
  icon: ImageVector,
  iconTint: Color,
  selected: Boolean,
  selectLabel: String,
  selectedLabel: String,
  onClick: () -> Unit,
  testTag: String,
) {
  val colors = GameTheme.colors
  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .semantics { this.selected = selected }
        .clickable(role = Role.RadioButton, onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(14.dp),
    color = if (selected) colors.surfaceSubtle else colors.surface,
    border =
      BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color = if (selected) colors.textPrimary else colors.border,
      ),
  ) {
    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
          )
        }
        Text(
          text = if (selected) selectedLabel else selectLabel,
          style =
            MaterialTheme.typography.labelSmall.copy(
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
          color = if (selected) colors.textPrimary else colors.textSecondary,
        )
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary,
      )
    }
  }
}

@Composable
private fun SymbolChoiceCard(
  player: Player,
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  val accent = if (player == Player.X) colors.xColor else colors.oColor
  val softBg = if (player == Player.X) colors.xSoft else colors.oSoft

  Surface(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .semantics { this.selected = selected }
        .clickable(role = Role.RadioButton, onClick = onClick)
        .testTag("title_symbol_${player.symbol.lowercase()}"),
    shape = RoundedCornerShape(14.dp),
    color = if (selected) softBg else colors.surface,
    border =
      BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color = if (selected) accent else colors.border,
      ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(34.dp),
        shape = RoundedCornerShape(10.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = player.symbol.toString(),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
          )
        }
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = colors.textPrimary,
          maxLines = 1,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
