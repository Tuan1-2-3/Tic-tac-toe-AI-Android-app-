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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.firebase.CloudSyncStatus
import com.example.firebase.DeleteAccountStatus
import com.example.firebase.OnlineErrorCode
import com.example.firebase.OnlineUiState
import com.example.game.AppLanguage
import com.example.game.ColorPalette
import com.example.game.GameSettings
import com.example.game.ThemeMode
import com.example.i18n.AppStrings
import com.example.ui.components.ColorPalettePickerGrid
import com.example.ui.components.OriginalWebLinkChip
import com.example.ui.components.ThemeModePickerBar
import com.example.ui.theme.GameTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Dedicated bilingual Settings screen consolidating Language, Theme/Material You Palette,
 * Audio & Haptics, Account (Google Sign-In, Sync, Sign Out, Delete Account), and About info.
 */
@Composable
fun SettingsScreen(
  settings: GameSettings,
  onlineState: OnlineUiState,
  strings: AppStrings,
  isWideLayout: Boolean,
  onBack: () -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onSelectColorPalette: (ColorPalette) -> Unit,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onSignInGoogle: () -> Unit,
  onSignOut: () -> Unit,
  onSyncNow: () -> Unit,
  onDeleteAccount: () -> Unit,
  onDismissDeleteStatus: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  var showDeleteDialog by remember { mutableStateOf(false) }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      containerColor = colors.surface,
      modifier = Modifier.testTag("delete_account_dialog"),
      icon = {
        Icon(
          imageVector = Icons.Outlined.WarningAmber,
          contentDescription = null,
          tint = colors.loseColor,
          modifier = Modifier.size(28.dp),
        )
      },
      title = {
        Text(
          text = strings.settingsDeleteDialogTitle,
          color = colors.textPrimary,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
      },
      text = {
        Text(
          text = strings.settingsDeleteDialogBody,
          color = colors.textSecondary,
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteDialog = false
            onDeleteAccount()
          },
          shape = RoundedCornerShape(10.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = colors.loseColor,
              contentColor = colors.onPrimaryButton,
            ),
          modifier = Modifier.height(44.dp).testTag("confirm_delete_account_button"),
        ) {
          Text(
            text = strings.settingsDeleteDialogConfirm,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          )
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showDeleteDialog = false },
          modifier = Modifier.testTag("cancel_delete_account_button"),
        ) {
          Text(strings.cancel, color = colors.textSecondary)
        }
      },
    )
  }

  Column(modifier = modifier.fillMaxSize().background(colors.background)) {
    // Top bar
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = if (isWideLayout) 24.dp else 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.testTag("settings_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = strings.settingsBackCd,
          tint = colors.textPrimary,
        )
      }
      Text(
        text = strings.settingsTitle,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = colors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    HorizontalDivider(color = colors.border)

    // Scrollable settings body
    Box(
      modifier =
        Modifier.weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(
            horizontal = if (isWideLayout) 28.dp else 16.dp,
            vertical = 18.dp,
          ),
      contentAlignment = Alignment.TopCenter,
    ) {
      if (isWideLayout) {
        Row(
          modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.Top,
        ) {
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            LanguageSectionCard(
              currentLanguage = settings.language,
              strings = strings,
              onSelectLanguage = onSelectLanguage,
            )
            AudioSectionCard(
              soundEnabled = settings.soundEnabled,
              hapticsEnabled = settings.hapticsEnabled,
              strings = strings,
              onToggleSound = onToggleSound,
              onToggleHaptics = onToggleHaptics,
            )
            AppearanceSectionCard(
              themeMode = settings.themeMode,
              palette = settings.colorPalette,
              strings = strings,
              onSelectThemeMode = onSelectThemeMode,
              onSelectColorPalette = onSelectColorPalette,
            )
          }
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            AccountSectionCard(
              onlineState = onlineState,
              strings = strings,
              onSignInGoogle = onSignInGoogle,
              onSignOut = onSignOut,
              onSyncNow = onSyncNow,
              onRequestDeleteAccount = { showDeleteDialog = true },
              onDismissDeleteStatus = onDismissDeleteStatus,
            )
            AboutSectionCard(strings = strings)
          }
        }
      } else {
        Column(
          modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          LanguageSectionCard(
            currentLanguage = settings.language,
            strings = strings,
            onSelectLanguage = onSelectLanguage,
          )
          AppearanceSectionCard(
            themeMode = settings.themeMode,
            palette = settings.colorPalette,
            strings = strings,
            onSelectThemeMode = onSelectThemeMode,
            onSelectColorPalette = onSelectColorPalette,
          )
          AudioSectionCard(
            soundEnabled = settings.soundEnabled,
            hapticsEnabled = settings.hapticsEnabled,
            strings = strings,
            onToggleSound = onToggleSound,
            onToggleHaptics = onToggleHaptics,
          )
          AccountSectionCard(
            onlineState = onlineState,
            strings = strings,
            onSignInGoogle = onSignInGoogle,
            onSignOut = onSignOut,
            onSyncNow = onSyncNow,
            onRequestDeleteAccount = { showDeleteDialog = true },
            onDismissDeleteStatus = onDismissDeleteStatus,
          )
          AboutSectionCard(strings = strings)
          Spacer(modifier = Modifier.height(12.dp))
        }
      }
    }
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  icon: ImageVector,
  content: @Composable () -> Unit,
) {
  val colors = GameTheme.colors
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
    shadowElevation = if (colors.isDark) 0.dp else 1.dp,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = colors.textPrimary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = colors.textPrimary,
        )
      }
      content()
    }
  }
}

@Composable
private fun LanguageSectionCard(
  currentLanguage: AppLanguage,
  strings: AppStrings,
  onSelectLanguage: (AppLanguage) -> Unit,
) {
  val colors = GameTheme.colors
  SettingsSectionCard(
    title = strings.settingsLanguageSection,
    icon = Icons.Outlined.Translate,
  ) {
    Text(
      text = strings.settingsLanguageSubtitle,
      style = MaterialTheme.typography.bodySmall,
      color = colors.textSecondary,
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      LanguageOptionCard(
        nativeLabel = "Tiếng Việt",
        code = "VI",
        isSelected = currentLanguage == AppLanguage.VI,
        onClick = { onSelectLanguage(AppLanguage.VI) },
        modifier = Modifier.weight(1f).testTag("settings_lang_vi"),
      )
      LanguageOptionCard(
        nativeLabel = "English",
        code = "EN",
        isSelected = currentLanguage == AppLanguage.EN,
        onClick = { onSelectLanguage(AppLanguage.EN) },
        modifier = Modifier.weight(1f).testTag("settings_lang_en"),
      )
    }
  }
}

@Composable
private fun LanguageOptionCard(
  nativeLabel: String,
  code: String,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  Surface(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(14.dp))
        .semantics { selected = isSelected }
        .clickable(role = Role.RadioButton, onClick = onClick),
    shape = RoundedCornerShape(14.dp),
    color = if (isSelected) colors.winSoft else colors.surfaceMuted,
    border =
      BorderStroke(
        width = if (isSelected) 1.5.dp else 1.dp,
        color = if (isSelected) colors.winColor else colors.border,
      ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = nativeLabel,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = colors.textPrimary,
          maxLines = 1,
        )
        Text(
          text = code,
          style =
            MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
          color = colors.textSecondary,
        )
      }
      if (isSelected) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = null,
          tint = colors.winColor,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun AppearanceSectionCard(
  themeMode: ThemeMode,
  palette: ColorPalette,
  strings: AppStrings,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onSelectColorPalette: (ColorPalette) -> Unit,
) {
  val colors = GameTheme.colors
  SettingsSectionCard(
    title = strings.settingsAppearanceSection,
    icon = Icons.Outlined.Palette,
  ) {
    Text(
      text = strings.themeModeTitle,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
      color = colors.textSecondary,
    )
    ThemeModePickerBar(
      selectedMode = themeMode,
      strings = strings,
      onSelectMode = onSelectThemeMode,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = strings.paletteSectionTitle,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
      color = colors.textSecondary,
    )
    ColorPalettePickerGrid(
      selectedPalette = palette,
      strings = strings,
      onSelectPalette = onSelectColorPalette,
    )
  }
}

@Composable
private fun AudioSectionCard(
  soundEnabled: Boolean,
  hapticsEnabled: Boolean,
  strings: AppStrings,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
) {
  val colors = GameTheme.colors
  SettingsSectionCard(
    title = strings.settingsAudioSection,
    icon = Icons.AutoMirrored.Rounded.VolumeUp,
  ) {
    SettingsSwitchRow(
      label = strings.settingsSoundLabel,
      description = strings.settingsSoundDesc,
      icon =
        if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp
        else Icons.AutoMirrored.Rounded.VolumeOff,
      checked = soundEnabled,
      onToggle = onToggleSound,
      switchTag = "settings_sound_switch",
    )
    HorizontalDivider(color = colors.border)
    SettingsSwitchRow(
      label = strings.settingsHapticsLabel,
      description = strings.settingsHapticsDesc,
      icon = Icons.Outlined.Vibration,
      checked = hapticsEnabled,
      onToggle = onToggleHaptics,
      switchTag = "settings_haptics_switch",
    )
  }
}

@Composable
private fun SettingsSwitchRow(
  label: String,
  description: String,
  icon: ImageVector,
  checked: Boolean,
  onToggle: () -> Unit,
  switchTag: String,
) {
  val colors = GameTheme.colors
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(12.dp))
        .clickable(role = Role.Switch, onClick = onToggle)
        .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (checked) colors.winColor else colors.textSecondary,
      modifier = Modifier.size(20.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = colors.textPrimary,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = { onToggle() },
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = colors.onPrimaryButton,
          checkedTrackColor = colors.primaryButton,
        ),
      modifier = Modifier.testTag(switchTag),
    )
  }
}

@Composable
private fun AccountSectionCard(
  onlineState: OnlineUiState,
  strings: AppStrings,
  onSignInGoogle: () -> Unit,
  onSignOut: () -> Unit,
  onSyncNow: () -> Unit,
  onRequestDeleteAccount: () -> Unit,
  onDismissDeleteStatus: () -> Unit,
) {
  val colors = GameTheme.colors
  val user = onlineState.user

  SettingsSectionCard(
    title = strings.settingsAccountSection,
    icon = Icons.Outlined.AccountCircle,
  ) {
    // Delete account status banner (success / cancelled / error)
    when (onlineState.deleteAccountStatus) {
      DeleteAccountStatus.SUCCESS ->
        StatusFeedbackBanner(
          text = strings.settingsDeleteSuccess,
          icon = Icons.Outlined.CheckCircle,
          containerColor = colors.winSoft,
          borderColor = colors.winBorder,
          contentColor = colors.winColor,
          dismissCd = strings.close,
          onDismiss = onDismissDeleteStatus,
          modifier = Modifier.testTag("delete_status_success_banner"),
        )
      DeleteAccountStatus.CANCELLED ->
        StatusFeedbackBanner(
          text = strings.settingsDeleteCancelled,
          icon = Icons.Outlined.Info,
          containerColor = colors.surfaceMuted,
          borderColor = colors.border,
          contentColor = colors.textPrimary,
          dismissCd = strings.close,
          onDismiss = onDismissDeleteStatus,
          modifier = Modifier.testTag("delete_status_cancelled_banner"),
        )
      DeleteAccountStatus.ERROR ->
        StatusFeedbackBanner(
          text = strings.settingsDeleteError,
          icon = Icons.Outlined.WarningAmber,
          containerColor = colors.oSoft,
          borderColor = colors.loseColor.copy(alpha = 0.4f),
          contentColor = colors.loseColor,
          dismissCd = strings.close,
          onDismiss = onDismissDeleteStatus,
          modifier = Modifier.testTag("delete_status_error_banner"),
        )
      else -> Unit
    }

    if (user == null) {
      // Signed out state
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = strings.settingsNotSignedIn,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
          color = colors.textPrimary,
        )
        Text(
          text = strings.onlineOfflineModeNote,
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary,
        )
        if (onlineState.errorCode == OnlineErrorCode.SIGN_IN_FAILED) {
          Text(
            text = strings.onlineErrSignIn,
            style = MaterialTheme.typography.bodySmall,
            color = colors.loseColor,
          )
        } else if (onlineState.errorCode == OnlineErrorCode.NETWORK_OR_PERMISSION) {
          Text(
            text = strings.onlineErrNetwork,
            style = MaterialTheme.typography.bodySmall,
            color = colors.loseColor,
          )
        }
        Button(
          onClick = onSignInGoogle,
          enabled = !onlineState.isAuthBusy,
          shape = RoundedCornerShape(12.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = colors.primaryButton,
              contentColor = colors.onPrimaryButton,
            ),
          modifier =
            Modifier.fillMaxWidth().height(48.dp).testTag("settings_google_signin_button"),
        ) {
          if (onlineState.isAuthBusy) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = colors.onPrimaryButton,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.onlineSigningIn)
          } else {
            Icon(
              imageVector = Icons.Outlined.AccountCircle,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.onlineSignInGoogle,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
          }
        }
      }
    } else {
      // Signed in profile header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          modifier = Modifier.size(44.dp),
          shape = CircleShape,
          color = colors.winSoft,
          border = BorderStroke(1.dp, colors.winBorder),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = user.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "P",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = colors.winColor,
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = user.displayName,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = strings.settingsSignedInAs,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
          )
        }
      }

      // Online record summary
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceMuted,
        border = BorderStroke(1.dp, colors.border),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Public,
              contentDescription = null,
              tint = colors.winColor,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = strings.onlineRecordTitle,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = colors.textPrimary,
            )
          }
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

      // Sync & Sign out buttons
      val syncLabel =
        when (onlineState.syncStatus) {
          CloudSyncStatus.SYNCING -> strings.onlineSyncSyncing
          CloudSyncStatus.SYNCED -> strings.onlineSyncSynced
          CloudSyncStatus.ERROR -> strings.onlineSyncError
          CloudSyncStatus.IDLE -> strings.onlineSyncNow
        }
      val syncIcon =
        when (onlineState.syncStatus) {
          CloudSyncStatus.SYNCING -> Icons.Outlined.Sync
          CloudSyncStatus.SYNCED -> Icons.Outlined.CloudDone
          CloudSyncStatus.ERROR -> Icons.Outlined.CloudOff
          CloudSyncStatus.IDLE -> Icons.Outlined.Sync
        }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onSyncNow,
          enabled =
            onlineState.syncStatus != CloudSyncStatus.SYNCING && !onlineState.isDeletingAccount,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, colors.border),
          modifier = Modifier.weight(1f).height(48.dp).testTag("settings_sync_chip"),
        ) {
          Icon(
            imageVector = syncIcon,
            contentDescription = null,
            tint =
              if (onlineState.syncStatus == CloudSyncStatus.ERROR) colors.loseColor
              else colors.textPrimary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = syncLabel,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          )
        }
        OutlinedButton(
          onClick = onSignOut,
          enabled = !onlineState.isDeletingAccount,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, colors.border),
          modifier = Modifier.height(48.dp).testTag("settings_signout_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Logout,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.onlineSignOut,
            color = colors.textPrimary,
            maxLines = 1,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          )
        }
      }

      HorizontalDivider(color = colors.border)

      // Danger Zone: Delete Account
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = strings.settingsDangerZone,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = colors.loseColor,
        )
        Text(
          text = strings.settingsDeleteAccountDesc,
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary,
        )
        OutlinedButton(
          onClick = onRequestDeleteAccount,
          enabled = !onlineState.isDeletingAccount,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, colors.loseColor),
          modifier =
            Modifier.fillMaxWidth().height(48.dp).testTag("settings_delete_account_button"),
        ) {
          if (onlineState.isDeletingAccount) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = colors.loseColor,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.settingsDeletingAccount,
              color = colors.loseColor,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
          } else {
            Icon(
              imageVector = Icons.Outlined.DeleteForever,
              contentDescription = null,
              tint = colors.loseColor,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.settingsDeleteAccount,
              color = colors.loseColor,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StatusFeedbackBanner(
  text: String,
  icon: ImageVector,
  containerColor: androidx.compose.ui.graphics.Color,
  borderColor: androidx.compose.ui.graphics.Color,
  contentColor: androidx.compose.ui.graphics.Color,
  dismissCd: String,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = contentColor,
        modifier = Modifier.weight(1f),
      )
      IconButton(onClick = onDismiss) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = dismissCd,
          tint = contentColor,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun AboutSectionCard(strings: AppStrings) {
  val colors = GameTheme.colors
  SettingsSectionCard(
    title = strings.settingsAboutSection,
    icon = Icons.Outlined.Info,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = strings.settingsVersionLabel(BuildConfig.VERSION_NAME),
        style =
          MaterialTheme.typography.bodyMedium.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
          ),
        color = colors.textPrimary,
      )
      Text(
        text = strings.footerEngine,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary,
      )
    }
    OriginalWebLinkChip(label = strings.webLinkLabel)
  }
}
