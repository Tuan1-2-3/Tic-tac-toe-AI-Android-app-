package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.firebase.CloudSyncStatus
import com.example.firebase.OnlineErrorCode
import com.example.firebase.OnlineRoom
import com.example.firebase.OnlineUiState
import com.example.game.GameOutcome
import com.example.game.Player
import com.example.i18n.AppStrings
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.components.RecessedTicTacToeBoard
import com.example.ui.components.SymbolTurnBadge
import com.example.ui.theme.GameTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.BoardShakeEvent
import kotlinx.coroutines.delay

@Composable
fun OnlineModeContent(
  onlineState: OnlineUiState,
  strings: AppStrings,
  shakeEvent: BoardShakeEvent?,
  onSignInGoogle: () -> Unit,
  onSignOut: () -> Unit,
  onSyncNow: () -> Unit,
  onQuickMatch: () -> Unit,
  onCreatePrivateRoom: () -> Unit,
  onCreatePublicRoom: () -> Unit,
  onJoinByCode: (String) -> Unit,
  onCellClick: (Int) -> Unit,
  onInvalidTouch: () -> Unit,
  onShakeConsumed: () -> Unit,
  onLeaveRoom: () -> Unit,
  onViewResult: () -> Unit,
  onClearError: () -> Unit,
  modifier: Modifier = Modifier,
  onNewRoom: () -> Unit = {},
) {
  val user = onlineState.user
  val room = onlineState.activeRoom
  when {
    user == null ->
      OnlineAuthPanel(
        onlineState = onlineState,
        strings = strings,
        onSignInGoogle = onSignInGoogle,
        modifier = modifier,
      )
    room == null ->
      OnlineLobbyPanel(
        onlineState = onlineState,
        strings = strings,
        onSignOut = onSignOut,
        onQuickMatch = onQuickMatch,
        onCreatePrivateRoom = onCreatePrivateRoom,
        onCreatePublicRoom = onCreatePublicRoom,
        onJoinByCode = onJoinByCode,
        onClearError = onClearError,
        modifier = modifier,
      )
    room.status == OnlineRoom.STATUS_WAITING ->
      OnlineRoomWaitingPanel(
        room = room,
        strings = strings,
        onCancel = onLeaveRoom,
        modifier = modifier,
      )
    else ->
      OnlineLiveArenaPanel(
        room = room,
        myUid = user.uid,
        lastPlacedIndex = onlineState.lastPlacedIndex,
        shakeEvent = shakeEvent,
        strings = strings,
        onCellClick = onCellClick,
        onInvalidTouch = onInvalidTouch,
        onShakeConsumed = onShakeConsumed,
        onLeaveRoom = onLeaveRoom,
        onViewResult = onViewResult,
        onNewRoom = onNewRoom,
        modifier = modifier,
      )
  }
}

@Composable
private fun OnlineAuthPanel(
  onlineState: OnlineUiState,
  strings: AppStrings,
  onSignInGoogle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  Surface(
    modifier = modifier.fillMaxWidth().testTag("online_auth_panel"),
    shape = RoundedCornerShape(22.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
    shadowElevation = if (colors.isDark) 0.dp else 1.dp,
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Surface(
        modifier = Modifier.size(64.dp),
        shape = RoundedCornerShape(18.dp),
        color = colors.winSoft,
        border = BorderStroke(1.dp, colors.winBorder),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Outlined.Public,
            contentDescription = null,
            tint = colors.winColor,
            modifier = Modifier.size(30.dp),
          )
        }
      }

      Text(
        text = strings.onlineAuthTitle,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = colors.textPrimary,
        textAlign = TextAlign.Center,
      )

      Text(
        text = strings.onlineAuthBody,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary,
        textAlign = TextAlign.Center,
      )

      if (onlineState.errorCode != OnlineErrorCode.NONE) {
        OnlineErrorBanner(
          message = onlineErrorMessage(onlineState.errorCode, strings),
        )
      }

      Button(
        onClick = onSignInGoogle,
        enabled = !onlineState.isAuthBusy,
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = colors.primaryButton,
            contentColor = colors.onPrimaryButton,
          ),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("online_google_signin_button"),
      ) {
        if (onlineState.isAuthBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = colors.onPrimaryButton,
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = strings.onlineSigningIn,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          )
        } else {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Login,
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

      Text(
        text = strings.onlineOfflineModeNote,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun OnlineLobbyPanel(
  onlineState: OnlineUiState,
  strings: AppStrings,
  onSignOut: () -> Unit,
  onQuickMatch: () -> Unit,
  onCreatePrivateRoom: () -> Unit,
  onCreatePublicRoom: () -> Unit,
  onJoinByCode: (String) -> Unit,
  onClearError: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  val user = onlineState.user ?: return
  var codeInput by remember { mutableStateOf("") }
  val waitingRooms = onlineState.publicWaitingRooms
  val initial = user.displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"

  Surface(
    modifier = modifier.fillMaxWidth().testTag("online_lobby_panel"),
    shape = RoundedCornerShape(22.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
    shadowElevation = if (colors.isDark) 0.dp else 1.dp,
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Compact Account Header (matches web screenshot: avatar + name + record + icon sign-out)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            modifier = Modifier.size(42.dp),
            shape = CircleShape,
            color = colors.winSoft,
            border = BorderStroke(1.dp, colors.winBorder),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.winColor,
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = user.displayName,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = colors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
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
                  fontWeight = FontWeight.Medium,
                ),
              color = colors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = colors.surfaceSubtle,
          border = BorderStroke(1.dp, colors.border),
        ) {
          IconButton(
            onClick = onSignOut,
            modifier = Modifier.testTag("online_signout_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
              contentDescription = strings.onlineSignOutCd,
              tint = colors.textSecondary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      HorizontalDivider(color = colors.border)

      if (onlineState.errorCode != OnlineErrorCode.NONE) {
        OnlineErrorBanner(message = onlineErrorMessage(onlineState.errorCode, strings))
      }

      // Quick Match full-width primary button (joins an open public room or creates one)
      Button(
        onClick = onQuickMatch,
        enabled = !onlineState.isLobbyBusy,
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = colors.primaryButton,
            contentColor = colors.onPrimaryButton,
          ),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("online_quick_match_button"),
      ) {
        if (onlineState.isLobbyBusy && onlineState.isMatchmaking) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = colors.onPrimaryButton,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = strings.onlineSearchingTitle,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = strings.onlineQuickMatch,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          )
        }
      }

      // Side-by-side Create Private Room & Create Public Room buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onCreatePrivateRoom,
          enabled = !onlineState.isLobbyBusy,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, colors.border),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 12.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("online_create_private_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.onlineCreatePrivate,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        OutlinedButton(
          onClick = onCreatePublicRoom,
          enabled = !onlineState.isLobbyBusy,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, colors.border),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 12.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("online_create_public_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(17.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.onlineCreatePublic,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      // Join by Room Code
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = strings.onlineJoinByCodeTitle,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = colors.textPrimary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = codeInput,
            onValueChange = { raw ->
              val cleaned = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)
              codeInput = cleaned
              if (onlineState.errorCode != OnlineErrorCode.NONE) onClearError()
            },
            placeholder = {
              Text(
                text = strings.onlineRoomCodeHint,
                style =
                  MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    letterSpacing = 1.5.sp,
                  ),
                color = colors.textSecondary,
              )
            },
            singleLine = true,
            textStyle =
              MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = colors.textPrimary,
              ),
            keyboardOptions =
              KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Go,
              ),
            keyboardActions =
              KeyboardActions(
                onGo = {
                  if (codeInput.length == 6 && !onlineState.isLobbyBusy) onJoinByCode(codeInput)
                }
              ),
            shape = RoundedCornerShape(12.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.textPrimary,
                unfocusedBorderColor = colors.border,
                focusedContainerColor = colors.surfaceSubtle,
                unfocusedContainerColor = colors.surfaceSubtle,
              ),
            modifier = Modifier.weight(1f).testTag("online_room_code_input"),
          )
          OutlinedButton(
            onClick = { onJoinByCode(codeInput) },
            enabled = codeInput.length == 6 && !onlineState.isLobbyBusy,
            shape = RoundedCornerShape(12.dp),
            border =
              BorderStroke(
                1.dp,
                if (codeInput.length == 6) colors.textPrimary else colors.border,
              ),
            modifier = Modifier.height(54.dp).testTag("online_join_room_button"),
          ) {
            Text(
              text = strings.onlineJoinRoomButton,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = if (codeInput.length == 6) colors.textPrimary else colors.textSecondary,
            )
          }
        }
      }

      HorizontalDivider(color = colors.border)

      // Real-time Public Rooms Waiting Section
      Column(
        modifier = Modifier.fillMaxWidth().testTag("online_public_rooms_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Group,
              contentDescription = null,
              tint = colors.textSecondary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = strings.onlineWaitingRoomsTitle,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = colors.textPrimary,
            )
          }
          Text(
            text = waitingRooms.size.toString(),
            style =
              MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
              ),
            color = if (waitingRooms.isNotEmpty()) colors.winColor else colors.textSecondary,
            modifier = Modifier.testTag("online_public_rooms_count"),
          )
        }

        when {
          onlineState.isLoadingPublicRooms && waitingRooms.isEmpty() -> {
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = colors.textSecondary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.onlineSearchingTitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
              )
            }
          }
          waitingRooms.isEmpty() -> {
            Text(
              text = strings.onlineWaitingRoomsEmpty,
              style = MaterialTheme.typography.bodySmall,
              color = colors.textSecondary,
              modifier = Modifier.testTag("online_public_rooms_empty"),
            )
          }
          else -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              waitingRooms.forEach { room ->
                val isOwnRoom = room.hostUid == user.uid
                Surface(
                  modifier = Modifier.fillMaxWidth().testTag("online_public_room_row_${room.id}"),
                  shape = RoundedCornerShape(14.dp),
                  color = colors.surfaceSubtle,
                  border = BorderStroke(1.dp, colors.border),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = room.hostName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = room.id,
                        style =
                          MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            letterSpacing = 1.5.sp,
                          ),
                        color = colors.textSecondary,
                      )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (isOwnRoom) {
                      Text(
                        text = strings.onlineOwnRoomBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.winColor,
                      )
                    } else {
                      Button(
                        onClick = { onJoinByCode(room.id) },
                        enabled = !onlineState.isLobbyBusy,
                        shape = RoundedCornerShape(10.dp),
                        colors =
                          ButtonDefaults.buttonColors(
                            containerColor = colors.primaryButton,
                            contentColor = colors.onPrimaryButton,
                          ),
                        modifier =
                          Modifier.height(48.dp).testTag("online_join_public_room_${room.id}"),
                      ) {
                        Text(
                          text = strings.onlineJoinShort,
                          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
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
    }
  }
}

@Composable
private fun OnlineRoomWaitingPanel(
  room: OnlineRoom,
  strings: AppStrings,
  onCancel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  val context = LocalContext.current
  var copied by remember { mutableStateOf(false) }

  LaunchedEffect(copied) {
    if (copied) {
      delay(2000L)
      copied = false
    }
  }

  Surface(
    modifier = modifier.fillMaxWidth().testTag("online_waiting_panel"),
    shape = RoundedCornerShape(22.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Room type badge (Public vs Private)
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (room.publicRoom) colors.winSoft else colors.surfaceSubtle,
        border = BorderStroke(1.dp, if (room.publicRoom) colors.winBorder else colors.border),
        modifier = Modifier.testTag("online_waiting_room_type_badge"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = if (room.publicRoom) Icons.Outlined.Public else Icons.Outlined.Lock,
            contentDescription = null,
            tint = if (room.publicRoom) colors.winColor else colors.textSecondary,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = if (room.publicRoom) strings.onlineRoomTypePublic else strings.onlineRoomTypePrivate,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (room.publicRoom) colors.winColor else colors.textSecondary,
          )
        }
      }

      CircularProgressIndicator(
        modifier = Modifier.size(36.dp),
        strokeWidth = 3.dp,
        color = colors.winColor,
      )
      Text(
        text = strings.onlineWaitingTitle,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = colors.textPrimary,
        textAlign = TextAlign.Center,
      )
      Text(
        text = if (room.publicRoom) strings.onlineWaitingPublicBody else strings.onlineWaitingPrivateBody,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary,
        textAlign = TextAlign.Center,
      )

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceSubtle,
        border = BorderStroke(1.dp, colors.border),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = strings.onlineRoomCodeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
          )
          Text(
            text = room.id,
            style =
              MaterialTheme.typography.headlineMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                letterSpacing = 5.sp,
              ),
            color = colors.textPrimary,
            modifier = Modifier.testTag("online_room_code_display"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            val clipboard =
              context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Room Code", room.id))
            copied = true
          },
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, colors.border),
          modifier = Modifier.weight(1f).height(48.dp).testTag("online_copy_code_button"),
        ) {
          Icon(
            imageVector = if (copied) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
            contentDescription = null,
            tint = if (copied) colors.winColor else colors.textPrimary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (copied) strings.onlineCopiedCode else strings.onlineCopyCode,
            color = if (copied) colors.winColor else colors.textPrimary,
            maxLines = 1,
          )
        }
        OutlinedButton(
          onClick = onCancel,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, colors.border),
          modifier = Modifier.weight(1f).height(48.dp).testTag("online_cancel_waiting_button"),
        ) {
          Text(
            text = strings.onlineCancelWaiting,
            color = colors.loseColor,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnlineLiveArenaPanel(
  room: OnlineRoom,
  myUid: String,
  lastPlacedIndex: Int?,
  shakeEvent: BoardShakeEvent?,
  strings: AppStrings,
  onCellClick: (Int) -> Unit,
  onInvalidTouch: () -> Unit,
  onShakeConsumed: () -> Unit,
  onLeaveRoom: () -> Unit,
  onViewResult: () -> Unit,
  onNewRoom: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  val context = LocalContext.current
  var showLeaveDialog by remember { mutableStateOf(false) }
  var copied by remember(room.id) { mutableStateOf(false) }

  LaunchedEffect(copied) {
    if (copied) {
      delay(1800L)
      copied = false
    }
  }

  val mySymbol = room.mySymbol(myUid) ?: Player.X
  val opponentName = room.opponentNameFor(myUid) ?: strings.onlineOpponentLabel
  val isMyTurn = room.isMyTurn(myUid)
  val outcome = room.parsedOutcome

  if (showLeaveDialog) {
    AlertDialog(
      onDismissRequest = { showLeaveDialog = false },
      containerColor = colors.surface,
      title = { Text(strings.onlineLeaveDialogTitle, color = colors.textPrimary) },
      text = { Text(strings.onlineLeaveDialogBody, color = colors.textSecondary) },
      confirmButton = {
        TextButton(
          onClick = {
            showLeaveDialog = false
            onLeaveRoom()
          },
          modifier = Modifier.testTag("online_confirm_leave_button"),
        ) {
          Text(strings.onlineLeaveConfirm, color = colors.loseColor)
        }
      },
      dismissButton = {
        TextButton(onClick = { showLeaveDialog = false }) {
          Text(strings.cancel, color = colors.textSecondary)
        }
      },
    )
  }

  val (headline, headlineColor) =
    when {
      outcome == GameOutcome.DRAW -> strings.onlineSummaryDrawTitle to colors.textPrimary
      room.isTerminal && room.winnerUid == myUid -> strings.onlineSummaryWinTitle to colors.winColor
      room.isTerminal -> strings.onlineSummaryLoseTitle(opponentName) to colors.loseColor
      isMyTurn -> strings.turnYour(mySymbol.symbol) to colors.textPrimary
      else -> strings.turnOpponent(opponentName, room.parsedTurn.symbol) to colors.textSecondary
    }

  val badgePlayer =
    when {
      outcome == GameOutcome.DRAW -> null
      outcome == GameOutcome.WIN_X -> Player.X
      outcome == GameOutcome.WIN_O -> Player.O
      else -> room.parsedTurn
    }

  Column(
    modifier = modifier.fillMaxWidth().testTag("online_live_arena"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Status header row matching web: Turn badge + Headline/Subtitle on left, copyable room code pill on right
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SymbolTurnBadge(player = badgePlayer)
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = headline,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = headlineColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = strings.onlinePlayingAgainst(opponentName, room.moveCount),
          style = MaterialTheme.typography.labelSmall,
          color = colors.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Surface(
        onClick = {
          val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
          cm?.setPrimaryClip(ClipData.newPlainText("room_code", room.id))
          copied = true
        },
        shape = RoundedCornerShape(10.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, if (copied) colors.winBorder else colors.border),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("online_copy_header_code"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = if (copied) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
            contentDescription = strings.onlineCopyCode,
            tint = if (copied) colors.winColor else colors.textSecondary,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = room.id,
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
              ),
            color = if (copied) colors.winColor else colors.textPrimary,
          )
        }
      }
    }

    // Reuse recessed Tic-Tac-Toe board directly!
    RecessedTicTacToeBoard(
      board = room.boardCells,
      winningLine = room.winningIndices,
      lastPlacedIndex = lastPlacedIndex,
      showHints = false,
      cellEvaluations = emptyMap(),
      enabled = isMyTurn,
      strings = strings,
      onCellClick = onCellClick,
      shakeEvent = shakeEvent,
      onInvalidTouch = onInvalidTouch,
      onShakeConsumed = onShakeConsumed,
    )

    // Bottom control bar under the board: "You are playing O/X" + View Result / New Room / Leave Room
    Surface(
      modifier = Modifier.fillMaxWidth().testTag("online_bottom_controls_card"),
      shape = RoundedCornerShape(16.dp),
      color = colors.surface,
      border = BorderStroke(1.dp, colors.border),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = strings.onlinePlayingAsSymbol(mySymbol.symbol),
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
          color = colors.textSecondary,
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (room.isTerminal) {
            OutlinedButton(
              onClick = onViewResult,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, colors.border),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              modifier = Modifier.height(48.dp).testTag("online_view_result_button"),
            ) {
              Text(
                text = strings.viewResultButton,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
              )
            }
            Button(
              onClick = onNewRoom,
              shape = RoundedCornerShape(12.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = colors.primaryButton,
                  contentColor = colors.onPrimaryButton,
                ),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              modifier = Modifier.height(48.dp).testTag("online_bar_new_room_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = strings.onlineNewRoom,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
              )
            }
          }
          OutlinedButton(
            onClick = {
              if (room.status == OnlineRoom.STATUS_PLAYING) {
                showLeaveDialog = true
              } else {
                onLeaveRoom()
              }
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, colors.border),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.height(48.dp).testTag("online_leave_room_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
              contentDescription = null,
              tint = if (room.isTerminal) colors.textPrimary else colors.loseColor,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = strings.onlineLeaveRoom,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = if (room.isTerminal) colors.textPrimary else colors.loseColor,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
fun OnlineMatchReadyModal(
  room: OnlineRoom,
  myUid: String,
  strings: AppStrings,
  onPlayNow: () -> Unit,
) {
  val colors = GameTheme.colors
  val iAmHost = myUid == room.hostUid
  val hostDisplayName = room.hostName.ifBlank { strings.onlineOpponentLabel }
  val guestDisplayName = room.guestName?.takeIf { it.isNotBlank() } ?: strings.onlineOpponentLabel
  var secondsLeft by remember(room.id) { mutableStateOf(3) }

  LaunchedEffect(room.id) {
    while (secondsLeft > 0) {
      delay(1000L)
      secondsLeft -= 1
    }
    onPlayNow()
  }

  Dialog(
    onDismissRequest = onPlayNow,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black.copy(alpha = 0.32f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onPlayNow,
          ),
      contentAlignment = Alignment.Center,
    ) {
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
            .testTag("online_match_ready_modal"),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 10.dp,
      ) {
        Column(
          modifier = Modifier.padding(22.dp),
          verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          // Top row: Combined room badge + code on left, countdown on right
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = colors.surfaceSubtle,
              border = BorderStroke(1.dp, colors.border),
              modifier = Modifier.testTag("online_match_ready_room_badge"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = if (room.publicRoom) Icons.Outlined.Public else Icons.Outlined.Lock,
                  contentDescription = null,
                  tint = if (room.publicRoom) colors.oColor else colors.textSecondary,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text =
                    if (room.publicRoom) strings.onlineRoomBadgePublic
                    else strings.onlineRoomBadgePrivate,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = colors.textSecondary,
                )
                Text(
                  text = "·",
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.textSecondary,
                )
                Text(
                  text = room.id,
                  style =
                    MaterialTheme.typography.labelSmall.copy(
                      fontFamily = JetBrainsMonoFontFamily,
                      fontWeight = FontWeight.Bold,
                      letterSpacing = 1.sp,
                    ),
                  color = colors.textPrimary,
                )
              }
            }
            Text(
              text = strings.matchReadyCountdown(secondsLeft.coerceAtLeast(1)),
              style =
                MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Medium,
                ),
              color = colors.textSecondary,
              modifier = Modifier.testTag("online_match_ready_countdown"),
            )
          }

          // Header row: Crossed-swords icon box + Title + Subtitle
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Surface(
              modifier = Modifier.size(48.dp),
              shape = RoundedCornerShape(14.dp),
              color = colors.winSoft,
              border = BorderStroke(1.dp, colors.winColor.copy(alpha = 0.35f)),
            ) {
              Box(contentAlignment = Alignment.Center) {
                CrossedSwordsGlyph(color = colors.winColor, modifier = Modifier.size(24.dp))
              }
            }
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Text(
                text = strings.matchReadyTitle,
                style =
                  MaterialTheme.typography.titleLarge.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                color = colors.textPrimary,
              )
              Text(
                text = strings.matchReadyFirstSubtitle(iAmHost, hostDisplayName),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
              )
            }
          }

          // Single VS Matchup Container: Host (X · Goes first) vs Guest (O)
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.surfaceSubtle.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, colors.border),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MatchReadyPlayerSlot(
                name = hostDisplayName,
                symbol = Player.X,
                sublabel =
                  "${if (iAmHost) strings.onlineYouLabel else strings.onlineOpponentLabel} · ${strings.matchReadyGoFirstLabel}",
                accent = colors.xColor,
                accentSoft = colors.xSoft,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "vs",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textSecondary,
              )
              MatchReadyPlayerSlot(
                name = guestDisplayName,
                symbol = Player.O,
                sublabel =
                  "${if (!iAmHost) strings.onlineYouLabel else strings.onlineOpponentLabel} · O",
                accent = colors.oColor,
                accentSoft = colors.oSoft,
                modifier = Modifier.weight(1f),
              )
            }
          }

          // Primary Play Now button
          Button(
            onClick = onPlayNow,
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = colors.primaryButton,
                contentColor = colors.onPrimaryButton,
              ),
            modifier =
              Modifier.fillMaxWidth().height(50.dp).testTag("online_match_ready_play_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = strings.matchReadyPlayNow,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CrossedSwordsGlyph(color: Color, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val stroke = w * 0.085f
    // Blade 1: bottom-left to top-right
    drawLine(color, Offset(w * 0.24f, h * 0.76f), Offset(w * 0.80f, h * 0.20f), stroke, StrokeCap.Round)
    // Hilt 1
    drawLine(color, Offset(w * 0.16f, h * 0.62f), Offset(w * 0.38f, h * 0.84f), stroke, StrokeCap.Round)
    drawLine(color, Offset(w * 0.14f, h * 0.86f), Offset(w * 0.24f, h * 0.76f), stroke, StrokeCap.Round)
    // Blade 2: bottom-right to top-left
    drawLine(color, Offset(w * 0.76f, h * 0.76f), Offset(w * 0.20f, h * 0.20f), stroke, StrokeCap.Round)
    // Hilt 2
    drawLine(color, Offset(w * 0.84f, h * 0.62f), Offset(w * 0.62f, h * 0.84f), stroke, StrokeCap.Round)
    drawLine(color, Offset(w * 0.86f, h * 0.86f), Offset(w * 0.76f, h * 0.76f), stroke, StrokeCap.Round)
  }
}

@Composable
private fun MatchReadyPlayerSlot(
  name: String,
  symbol: Player,
  sublabel: String,
  accent: Color,
  accentSoft: Color,
  modifier: Modifier = Modifier,
) {
  val colors = GameTheme.colors
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Surface(
      modifier = Modifier.size(44.dp),
      shape = RoundedCornerShape(12.dp),
      color = accentSoft,
      border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(18.dp)) {
          val stroke = size.minDimension * 0.15f
          if (symbol == Player.X) {
            drawLine(
              accent,
              Offset(size.width * 0.16f, size.height * 0.16f),
              Offset(size.width * 0.84f, size.height * 0.84f),
              stroke,
              StrokeCap.Round,
            )
            drawLine(
              accent,
              Offset(size.width * 0.84f, size.height * 0.16f),
              Offset(size.width * 0.16f, size.height * 0.84f),
              stroke,
              StrokeCap.Round,
            )
          } else {
            drawCircle(
              color = accent,
              radius = size.minDimension * 0.36f,
              style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
            )
          }
        }
      }
    }
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = name,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = colors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
      Text(
        text = sublabel,
        style = MaterialTheme.typography.labelSmall,
        color = colors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
fun OnlineSummaryModal(
  room: OnlineRoom,
  myUid: String,
  durationSeconds: Int,
  onlineWins: Int,
  onlineDraws: Int,
  onlineLosses: Int,
  strings: AppStrings,
  onNewRoom: () -> Unit,
  onBackToLobby: () -> Unit,
  onInspectBoard: () -> Unit,
) {
  val colors = GameTheme.colors
  val outcome = room.parsedOutcome
  val oppName = room.opponentNameFor(myUid) ?: strings.onlineOpponentLabel
  val isDraw = outcome == GameOutcome.DRAW
  val iWon = !isDraw && room.winnerUid == myUid
  val isForfeit = room.status == OnlineRoom.STATUS_ABANDONED

  val (title, body, icon, accent, accentSoft) =
    when {
      isDraw ->
        TripleAndColors(
          strings.onlineSummaryDrawTitle,
          strings.onlineSummaryDrawMovesBody(oppName, room.moveCount),
          Icons.Outlined.Balance,
          colors.drawColor,
          colors.surfaceSubtle,
        )
      iWon ->
        TripleAndColors(
          strings.onlineSummaryWinTitle,
          if (isForfeit) strings.outcomeOnlineForfeitWinBody(oppName)
          else strings.outcomeOnlineWinBody(oppName, room.moveCount),
          Icons.Outlined.EmojiEvents,
          colors.winColor,
          colors.winSoft,
        )
      else ->
        TripleAndColors(
          strings.onlineSummaryLoseTitle(oppName),
          if (isForfeit) strings.outcomeOnlineForfeitLoseBody
          else strings.onlineSummaryLoseMovesBody(oppName, room.moveCount),
          Icons.Outlined.GppMaybe,
          colors.loseColor,
          colors.loseSoft,
        )
    }

  Dialog(
    onDismissRequest = onInspectBoard,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black.copy(alpha = 0.28f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onInspectBoard,
          ),
      contentAlignment = Alignment.Center,
    ) {
      if (iWon) {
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
            .testTag("online_summary_modal"),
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
              border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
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
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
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

          // 3 equal-height stat tiles: Total Moves | Time | Room Code
          Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OnlineStatTile(
              label = strings.modalMoves,
              value = room.moveCount.toString(),
              valueColor = colors.textPrimary,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            OnlineStatTile(
              label = strings.modalTime,
              value = "${durationSeconds}s",
              valueColor = colors.textPrimary,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            OnlineStatTile(
              label = strings.onlineRoomCodeLabel,
              value = room.id,
              valueColor = colors.textPrimary,
              modifier = Modifier.weight(1.25f).fillMaxHeight().testTag("online_summary_room_code_tile"),
            )
          }

          HorizontalDivider(color = colors.border)

          Row(
            modifier = Modifier.fillMaxWidth().testTag("online_summary_record_line"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.onlineRecordTitle,
              style = MaterialTheme.typography.bodySmall,
              color = colors.textSecondary,
            )
            Text(
              text = strings.onlineRecordValuesLine(onlineWins, onlineDraws, onlineLosses),
              style =
                MaterialTheme.typography.labelMedium.copy(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                ),
              color = colors.textPrimary,
            )
          }

          HorizontalDivider(color = colors.border)

          // Actions: Full-width New Room + 2-column Back to Lobby & Inspect Board
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = onNewRoom,
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = colors.primaryButton,
                  contentColor = colors.onPrimaryButton,
                ),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("online_modal_new_room_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.onlineNewRoom,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = onBackToLobby,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.border),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("online_modal_lobby_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                  contentDescription = null,
                  tint = colors.textPrimary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = strings.modalBackToLobby,
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = colors.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              OutlinedButton(
                onClick = onInspectBoard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.border),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("online_modal_inspect_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Visibility,
                  contentDescription = null,
                  tint = colors.textPrimary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = strings.modalInspectBoard,
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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

@Composable
private fun OnlineStatTile(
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
      )
    }
  }
}

@Composable
private fun OnlineErrorBanner(message: String) {
  val colors = GameTheme.colors
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("online_error_banner"),
    shape = RoundedCornerShape(12.dp),
    color = colors.oSoft,
    border = BorderStroke(1.dp, colors.loseColor.copy(alpha = 0.35f)),
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
      color = colors.loseColor,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
    )
  }
}

private fun onlineErrorMessage(code: OnlineErrorCode, strings: AppStrings): String =
  when (code) {
    OnlineErrorCode.SIGN_IN_FAILED -> strings.onlineErrSignIn
    OnlineErrorCode.INVALID_CODE -> strings.onlineErrInvalidCode
    OnlineErrorCode.ROOM_NOT_FOUND -> strings.onlineErrRoomNotFound
    OnlineErrorCode.ROOM_FULL -> strings.onlineErrRoomFull
    OnlineErrorCode.NETWORK_OR_PERMISSION -> strings.onlineErrNetwork
    OnlineErrorCode.NONE -> ""
  }

private data class TripleAndColors(
  val title: String,
  val body: String,
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
  val accent: Color,
  val accentSoft: Color,
)
