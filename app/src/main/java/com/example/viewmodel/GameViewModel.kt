package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.MatchRecord
import com.example.data.MatchRepository
import com.example.data.SettingsStore
import com.example.feedback.SoundEffectsPlayer
import com.example.firebase.CloudSyncStatus
import com.example.firebase.DeleteAccountStatus
import com.example.firebase.DeleteAuthOutcome
import com.example.firebase.GoogleAuthHelper
import com.example.firebase.OnlineErrorCode
import com.example.firebase.OnlineRepository
import com.example.firebase.OnlineRoom
import com.example.firebase.OnlineUiState
import com.example.firebase.OnlineUser
import com.example.firebase.PublicProfile
import com.example.firebase.RoomJoinException
import com.example.firebase.isFirebaseAvailable
import com.example.firebase.syncIdForMatch
import com.example.game.ActiveScreen
import com.example.game.AiDifficulty
import com.example.game.AiInsight
import com.example.game.AppLanguage
import com.example.game.ColorPalette
import com.example.game.DifficultyRecord
import com.example.game.GameOutcome
import com.example.game.GameSettings
import com.example.game.InsightReason
import com.example.game.MinimaxEngine
import com.example.game.MoveEvaluation
import com.example.game.PlayCategory
import com.example.game.Player
import com.example.game.ProjectedResult
import com.example.game.StatsSnapshot
import com.example.game.ThemeMode
import com.example.game.TrendPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class HapticSignal {
  TAP_REJECT,
  HINT,
  MATCH_READY,
  WIN,
  DRAW,
  LOSE,
}

data class HapticEvent(val id: Long, val signal: HapticSignal)

enum class BoardShakeSignal {
  INVALID_TAP,
  WIN,
  LOSE,
}

data class BoardShakeEvent(val id: Long, val signal: BoardShakeSignal)

data class BoardUiState(
  val board: List<Player?> = MinimaxEngine.emptyBoard(),
  val playCategory: PlayCategory = PlayCategory.VS_AI,
  val difficulty: AiDifficulty = AiDifficulty.OPTIMAL,
  val humanSymbol: Player = Player.X,
  val currentTurn: Player = Player.X,
  val outcome: GameOutcome = GameOutcome.PLAYING,
  val winningLine: List<Int>? = null,
  val isAiThinking: Boolean = false,
  val lastPlacedIndex: Int? = null,
  val showHints: Boolean = false,
  val cellEvaluations: Map<Int, MoveEvaluation> = emptyMap(),
  val aiInsight: AiInsight = AiInsight(),
  val lastDurationSeconds: Int = 0,
  val roundNumber: Int = 1,
) {
  val aiSymbol: Player
    get() = humanSymbol.opponent()

  val isHumanTurn: Boolean
    get() =
      outcome == GameOutcome.PLAYING &&
        !isAiThinking &&
        (!playCategory.isVsAi || currentTurn == humanSymbol)

  val moveCount: Int
    get() = board.count { it != null }
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
  private val settingsStore = SettingsStore(application)
  private val matchRepository = MatchRepository(AppDatabase.getInstance(application).matchDao())
  private val soundPlayer = SoundEffectsPlayer()
  private val onlineRepo: OnlineRepository? =
    if (isFirebaseAvailable(application)) OnlineRepository(application) else null

  val settings: StateFlow<GameSettings> = settingsStore.settings

  private val _activeScreen = MutableStateFlow(ActiveScreen.TITLE)
  val activeScreen: StateFlow<ActiveScreen> = _activeScreen.asStateFlow()

  private val _boardState = MutableStateFlow(BoardUiState())
  val boardState: StateFlow<BoardUiState> = _boardState.asStateFlow()

  private val _onlineState = MutableStateFlow(OnlineUiState())
  val onlineState: StateFlow<OnlineUiState> = _onlineState.asStateFlow()

  private val _chartFilter = MutableStateFlow<AiDifficulty?>(null)
  val chartFilter: StateFlow<AiDifficulty?> = _chartFilter.asStateFlow()

  private val _showSummaryModal = MutableStateFlow(false)
  val showSummaryModal: StateFlow<Boolean> = _showSummaryModal.asStateFlow()

  private val _replayRecord = MutableStateFlow<MatchRecord?>(null)
  val replayRecord: StateFlow<MatchRecord?> = _replayRecord.asStateFlow()

  private val _replayQueue = MutableStateFlow<List<MatchRecord>>(emptyList())
  val replayQueue: StateFlow<List<MatchRecord>> = _replayQueue.asStateFlow()

  private val _replayIndex = MutableStateFlow(-1)
  val replayIndex: StateFlow<Int> = _replayIndex.asStateFlow()

  private val _hapticEvent = MutableStateFlow<HapticEvent?>(null)
  val hapticEvent: StateFlow<HapticEvent?> = _hapticEvent.asStateFlow()

  private val _boardShakeEvent = MutableStateFlow<BoardShakeEvent?>(null)
  val boardShakeEvent: StateFlow<BoardShakeEvent?> = _boardShakeEvent.asStateFlow()

  val allMatches: StateFlow<List<MatchRecord>> =
    matchRepository.allMatches.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList(),
    )

  val statsSnapshot: StateFlow<StatsSnapshot> =
    allMatches
      .map { computeStats(it) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatsSnapshot(),
      )

  val trendMatches: StateFlow<List<MatchRecord>> =
    combine(allMatches, _chartFilter) { matches, filter ->
        matches
          .filter { it.category.isVsAi && (filter == null || it.difficulty == filter) }
          .take(10)
          .asReversed()
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
      )

  val trendPoints: StateFlow<List<TrendPoint>> =
    trendMatches
      .map { computeTrendPoints(it) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
      )

  private var aiJob: Job? = null
  private var evalJob: Job? = null
  private var summaryJob: Job? = null
  private var profileJob: Job? = null
  private var roomJob: Job? = null
  private var publicRoomsJob: Job? = null
  private var onlineSummaryJob: Job? = null
  private var syncJob: Job? = null
  private var matchStartElapsedMs: Long = SystemClock.elapsedRealtime()
  private var matchSavedForRound: Boolean = false
  private var handledTerminalRoomIds = mutableSetOf<String>()
  private var shownIntroRoomCodes = mutableSetOf<String>()
  private var previousRoomBoard: String? = null
  private var hapticCounter = 0L
  private var shakeCounter = 0L
  private var lastObservedUid: String? = null
  private var autoSignInAttempted = false
  private var previousScreen: ActiveScreen = ActiveScreen.TITLE

  init {
    val saved = settingsStore.settings.value
    _boardState.value =
      BoardUiState(
        playCategory = saved.playCategory,
        difficulty = saved.difficulty,
        humanSymbol = saved.humanSymbol,
        showHints = saved.showHints,
        aiInsight =
          if (saved.playCategory == PlayCategory.TWO_PLAYER)
            AiInsight(reason = InsightReason.TWO_PLAYER_TURN)
          else AiInsight(reason = InsightReason.READY),
      )

    if (onlineRepo != null) {
      viewModelScope.launch {
        GoogleAuthHelper.authStateFlow(application).collect { user ->
          onAuthUserChanged(user)
        }
      }
    }
  }

  private fun onAuthUserChanged(user: OnlineUser?) {
    if (user?.uid == lastObservedUid) {
      _onlineState.update { it.copy(user = user) }
      return
    }
    lastObservedUid = user?.uid
    profileJob?.cancel()
    syncJob?.cancel()

    if (user == null) {
      roomJob?.cancel()
      publicRoomsJob?.cancel()
      onlineSummaryJob?.cancel()
      previousRoomBoard = null
      _onlineState.update { current ->
        OnlineUiState(
          user = null,
          deleteAccountStatus =
            if (current.deleteAccountStatus == DeleteAccountStatus.SUCCESS)
              DeleteAccountStatus.SUCCESS
            else DeleteAccountStatus.IDLE,
        )
      }
      return
    }

    _onlineState.update {
      it.copy(
        user = user,
        isAuthBusy = false,
        errorCode = OnlineErrorCode.NONE,
        errorDetail = null,
      )
    }

    val repo = onlineRepo ?: return
    profileJob =
      viewModelScope.launch {
        repo.ensurePublicProfile(user)
        repo.observeProfile(user.uid).collect { profile ->
          _onlineState.update { it.copy(profile = profile) }
        }
      }

    syncLocalAndCloudMatches()
    syncPublicRoomsListener()
  }

  fun attemptSilentOnlineSignIn(context: Context) {
    if (autoSignInAttempted || onlineRepo == null || _onlineState.value.user != null) return
    autoSignInAttempted = true
    viewModelScope.launch {
      val user = GoogleAuthHelper.attemptAutoSignIn(context)
      if (user != null) onAuthUserChanged(user)
    }
  }

  fun signInWithGoogle(context: Context) {
    if (onlineRepo == null) {
      _onlineState.update {
        it.copy(errorCode = OnlineErrorCode.NETWORK_OR_PERMISSION)
      }
      return
    }
    if (_onlineState.value.isAuthBusy) return
    _onlineState.update {
      it.copy(isAuthBusy = true, errorCode = OnlineErrorCode.NONE, errorDetail = null)
    }
    viewModelScope.launch {
      val result = GoogleAuthHelper.signInWithGoogle(context)
      result.fold(
        onSuccess = { user ->
          _onlineState.update { it.copy(isAuthBusy = false) }
          if (user != null) onAuthUserChanged(user)
        },
        onFailure = { err ->
          _onlineState.update {
            it.copy(
              isAuthBusy = false,
              errorCode = OnlineErrorCode.SIGN_IN_FAILED,
              errorDetail = err.message,
            )
          }
        },
      )
    }
  }

  fun signOutOnline(context: Context) {
    viewModelScope.launch {
      val currentUser = _onlineState.value.user
      val currentRoom = _onlineState.value.activeRoom
      if (currentUser != null && currentRoom != null && !currentRoom.isTerminal) {
        onlineRepo?.leaveOrAbandonRoom(currentRoom.id, currentUser.uid)
      }
      roomJob?.cancel()
      onlineSummaryJob?.cancel()
      publicRoomsJob?.cancel()
      profileJob?.cancel()
      syncJob?.cancel()
      GoogleAuthHelper.signOut(context)
      lastObservedUid = null
      _onlineState.value = OnlineUiState()
    }
  }

  fun clearOnlineError() {
    _onlineState.update { it.copy(errorCode = OnlineErrorCode.NONE, errorDetail = null) }
  }

  fun clearDeleteAccountStatus() {
    _onlineState.update { it.copy(deleteAccountStatus = DeleteAccountStatus.IDLE) }
  }

  /**
   * Permanently deletes all Firestore cloud data belonging to the current user
   * and deletes their Firebase Auth account, while keeping local offline Room history.
   */
  fun deleteAccount(context: Context) {
    if (_onlineState.value.isDeletingAccount) return
    val currentUser = _onlineState.value.user ?: return
    val repo = onlineRepo
    if (repo == null) {
      _onlineState.update { it.copy(deleteAccountStatus = DeleteAccountStatus.ERROR) }
      return
    }

    _onlineState.update {
      it.copy(
        isDeletingAccount = true,
        deleteAccountStatus = DeleteAccountStatus.DELETING,
        errorCode = OnlineErrorCode.NONE,
        errorDetail = null,
      )
    }

    viewModelScope.launch {
      roomJob?.cancel()
      onlineSummaryJob?.cancel()
      publicRoomsJob?.cancel()
      profileJob?.cancel()
      syncJob?.cancel()

      val cleanupResult = repo.deleteAllUserCloudData(currentUser.uid)
      if (cleanupResult.isFailure) {
        _onlineState.update {
          it.copy(
            isDeletingAccount = false,
            deleteAccountStatus = DeleteAccountStatus.ERROR,
            errorDetail = cleanupResult.exceptionOrNull()?.message,
          )
        }
        return@launch
      }

      val authDeleteResult = GoogleAuthHelper.deleteCurrentUser(context)
      authDeleteResult.fold(
        onSuccess = { outcome ->
          when (outcome) {
            DeleteAuthOutcome.DELETED -> {
              lastObservedUid = null
              previousRoomBoard = null
              _onlineState.value =
                OnlineUiState(
                  deleteAccountStatus = DeleteAccountStatus.SUCCESS,
                  isDeletingAccount = false,
                )
            }
            DeleteAuthOutcome.CANCELLED -> {
              _onlineState.update {
                it.copy(
                  isDeletingAccount = false,
                  deleteAccountStatus = DeleteAccountStatus.CANCELLED,
                )
              }
            }
          }
        },
        onFailure = { err ->
          _onlineState.update {
            it.copy(
              isDeletingAccount = false,
              deleteAccountStatus = DeleteAccountStatus.ERROR,
              errorDetail = err.message,
            )
          }
        },
      )
    }
  }

  fun syncLocalAndCloudMatches() {
    val repo = onlineRepo ?: return
    val uid = _onlineState.value.user?.uid ?: return
    syncJob?.cancel()
    syncJob =
      viewModelScope.launch {
        _onlineState.update { it.copy(syncStatus = CloudSyncStatus.SYNCING) }
        val localMatches = matchRepository.getAllMatchesOnce()
        val localBySyncId = localMatches.associateBy { syncIdForMatch(it) }

        val cloudResult = repo.fetchCloudMatches(uid)
        if (cloudResult.isFailure) {
          _onlineState.update { it.copy(syncStatus = CloudSyncStatus.ERROR) }
          return@launch
        }

        val cloudMatches = cloudResult.getOrDefault(emptyList())
        val cloudIds = cloudMatches.map { it.id }.toSet()

        // Pull cloud-only matches into local Room
        val toInsertLocal =
          cloudMatches
            .filter { cm ->
              if (cm.id in localBySyncId) return@filter false
              // Also skip if an identical timestamp + board exists locally (e.g., online_<roomCode>)
              localMatches.none { local ->
                local.playedAtMillis == cm.playedAtMillis && local.boardSnapshot == cm.boardSnapshot
              }
            }
            .map { it.toLocalMatchRecord() }

        if (toInsertLocal.isNotEmpty()) {
          matchRepository.recordMatches(toInsertLocal)
        }

        // Upload local-only matches to Firestore
        var uploadFailed = false
        for (local in localMatches) {
          val sid = syncIdForMatch(local)
          if (sid !in cloudIds) {
            val res = repo.uploadMatch(uid = uid, record = local, matchId = sid)
            if (res.isFailure) uploadFailed = true
          }
        }

        _onlineState.update {
          it.copy(
            syncStatus = if (uploadFailed) CloudSyncStatus.ERROR else CloudSyncStatus.SYNCED
          )
        }
      }
  }

  fun startQuickMatch() {
    val repo = onlineRepo ?: return
    val user = _onlineState.value.user ?: return
    if (_onlineState.value.isLobbyBusy) return
    _onlineState.update {
      it.copy(
        isLobbyBusy = true,
        isMatchmaking = true,
        errorCode = OnlineErrorCode.NONE,
        errorDetail = null,
      )
    }
    viewModelScope.launch {
      val result = repo.findOrCreatePublicRoom(user)
      result.fold(
        onSuccess = { room -> attachToRoom(room) },
        onFailure = {
          _onlineState.update {
            it.copy(
              isLobbyBusy = false,
              isMatchmaking = false,
              errorCode = OnlineErrorCode.NETWORK_OR_PERMISSION,
            )
          }
        },
      )
    }
  }

  fun createPrivateRoom() {
    createRoomInternal(publicRoom = false)
  }

  fun createPublicRoom() {
    createRoomInternal(publicRoom = true)
  }

  private fun createRoomInternal(publicRoom: Boolean) {
    val repo = onlineRepo ?: return
    val user = _onlineState.value.user ?: return
    if (_onlineState.value.isLobbyBusy) return
    _onlineState.update {
      it.copy(
        isLobbyBusy = true,
        isMatchmaking = false,
        errorCode = OnlineErrorCode.NONE,
        errorDetail = null,
      )
    }
    viewModelScope.launch {
      val result = repo.createRoom(user = user, publicRoom = publicRoom)
      result.fold(
        onSuccess = { room -> attachToRoom(room) },
        onFailure = {
          _onlineState.update {
            it.copy(isLobbyBusy = false, errorCode = OnlineErrorCode.NETWORK_OR_PERMISSION)
          }
        },
      )
    }
  }

  private fun syncPublicRoomsListener() {
    val repo = onlineRepo
    val user = _onlineState.value.user
    val shouldListen =
      repo != null &&
        user != null &&
        _activeScreen.value == ActiveScreen.PLAYING &&
        _boardState.value.playCategory.isOnline &&
        _onlineState.value.activeRoom == null

    if (!shouldListen) {
      publicRoomsJob?.cancel()
      publicRoomsJob = null
      if (_onlineState.value.isLoadingPublicRooms) {
        _onlineState.update { it.copy(isLoadingPublicRooms = false) }
      }
      return
    }

    if (publicRoomsJob?.isActive == true) return
    _onlineState.update { it.copy(isLoadingPublicRooms = true) }
    publicRoomsJob =
      viewModelScope.launch {
        repo!!.observePublicWaitingRooms().collect { rooms ->
          _onlineState.update {
            it.copy(
              publicWaitingRooms = rooms,
              isLoadingPublicRooms = false,
            )
          }
        }
      }
  }

  fun joinRoomByCode(rawCode: String) {
    val repo = onlineRepo ?: return
    val user = _onlineState.value.user ?: return
    if (_onlineState.value.isLobbyBusy) return
    val cleaned = repo.normalizeRoomCode(rawCode)
    if (cleaned.length != 6) {
      _onlineState.update { it.copy(errorCode = OnlineErrorCode.INVALID_CODE) }
      return
    }
    _onlineState.update {
      it.copy(
        isLobbyBusy = true,
        isMatchmaking = false,
        errorCode = OnlineErrorCode.NONE,
        errorDetail = null,
      )
    }
    viewModelScope.launch {
      val result = repo.joinRoomByCode(user, cleaned)
      result.fold(
        onSuccess = { room -> attachToRoom(room) },
        onFailure = { err ->
          val code =
            if (err is RoomJoinException) err.reason else OnlineErrorCode.NETWORK_OR_PERMISSION
          _onlineState.update { it.copy(isLobbyBusy = false, errorCode = code) }
        },
      )
    }
  }

  private fun attachToRoom(initialRoom: OnlineRoom) {
    val repo = onlineRepo ?: return
    roomJob?.cancel()
    onlineSummaryJob?.cancel()
    publicRoomsJob?.cancel()
    publicRoomsJob = null
    previousRoomBoard = initialRoom.board
    val startedAt =
      if (initialRoom.status == OnlineRoom.STATUS_PLAYING) SystemClock.elapsedRealtime() else 0L
    val shouldShowIntroNow =
      initialRoom.status == OnlineRoom.STATUS_PLAYING &&
        initialRoom.moveCount == 0 &&
        !initialRoom.guestUid.isNullOrBlank() &&
        initialRoom.id !in shownIntroRoomCodes
    if (shouldShowIntroNow) {
      shownIntroRoomCodes.add(initialRoom.id)
      if (settings.value.soundEnabled) soundPlayer.playHint()
      emitHaptic(HapticSignal.MATCH_READY)
    }
    _onlineState.update {
      it.copy(
        activeRoom = initialRoom,
        isLobbyBusy = false,
        isMatchmaking = false,
        showOnlineSummary = false,
        showMatchReadyModal = shouldShowIntroNow,
        roomStartedAtMillis = startedAt,
        lastPlacedIndex = null,
        errorCode = OnlineErrorCode.NONE,
      )
    }

    roomJob =
      viewModelScope.launch {
        repo.observeRoom(initialRoom.id).collect { updated ->
          if (updated == null) {
            onlineSummaryJob?.cancel()
            _onlineState.update {
              it.copy(
                activeRoom = null,
                showOnlineSummary = false,
                showMatchReadyModal = false,
                roomStartedAtMillis = 0L,
                lastPlacedIndex = null,
              )
            }
            return@collect
          }
          handleRoomUpdate(updated)
        }
      }
  }

  private fun handleRoomUpdate(room: OnlineRoom) {
    val prev = _onlineState.value.activeRoom
    val prevBoard = previousRoomBoard
    val placedIdx =
      if (prevBoard != null && prevBoard.length == 9 && room.board.length == 9 && prevBoard != room.board) {
        (0..8).firstOrNull { prevBoard[it] != room.board[it] }
      } else {
        _onlineState.value.lastPlacedIndex
      }
    previousRoomBoard = room.board

    if (placedIdx != null && placedIdx != _onlineState.value.lastPlacedIndex) {
      val placedChar = room.board.getOrNull(placedIdx)
      if (settings.value.soundEnabled) {
        if (placedChar == 'X') soundPlayer.playPlaceX() else if (placedChar == 'O') soundPlayer.playPlaceO()
      }
    }

    val justBecameReady =
      room.status == OnlineRoom.STATUS_PLAYING &&
        room.moveCount == 0 &&
        !room.guestUid.isNullOrBlank() &&
        room.id !in shownIntroRoomCodes

    if (justBecameReady) {
      shownIntroRoomCodes.add(room.id)
      if (settings.value.soundEnabled) soundPlayer.playHint()
      emitHaptic(HapticSignal.MATCH_READY)
    }

    val startedAt =
      when {
        _onlineState.value.roomStartedAtMillis > 0L -> _onlineState.value.roomStartedAtMillis
        room.status == OnlineRoom.STATUS_PLAYING -> SystemClock.elapsedRealtime()
        else -> 0L
      }

    val justFinished =
      room.isTerminal &&
        room.id !in handledTerminalRoomIds &&
        (prev == null || !prev.isTerminal || room.status == OnlineRoom.STATUS_FINISHED || room.status == OnlineRoom.STATUS_ABANDONED)

    val durationSec =
      if (justFinished && startedAt > 0L) {
        ((SystemClock.elapsedRealtime() - startedAt) / 1000L).toInt().coerceAtLeast(1)
      } else {
        _onlineState.value.lastMatchDurationSeconds
      }

    _onlineState.update {
      it.copy(
        activeRoom = room,
        roomStartedAtMillis = startedAt,
        lastPlacedIndex = placedIdx,
        lastMatchDurationSeconds = durationSec,
        showMatchReadyModal =
          when {
            room.isTerminal || room.moveCount > 0 -> false
            justBecameReady -> true
            else -> it.showMatchReadyModal
          },
      )
    }

    if (justFinished) {
      handledTerminalRoomIds.add(room.id)
      onOnlineRoomFinished(room, durationSec)
    }
  }

  private fun onOnlineRoomFinished(room: OnlineRoom, durationSeconds: Int) {
    val myUser = _onlineState.value.user ?: return
    val myUid = myUser.uid
    val mySymbol = room.mySymbol(myUid) ?: Player.X
    val outcome = room.parsedOutcome

    val isDraw = outcome == GameOutcome.DRAW
    val iWon = !isDraw && room.winnerUid == myUid
    val iLost = !isDraw && !room.winnerUid.isNullOrBlank() && room.winnerUid != myUid

    onlineSummaryJob?.cancel()
    onlineSummaryJob =
      viewModelScope.launch {
        delay(140L)
        when {
          isDraw -> {
            if (settings.value.soundEnabled) soundPlayer.playDraw()
            emitHaptic(HapticSignal.DRAW)
          }
          iLost -> {
            if (settings.value.soundEnabled) soundPlayer.playLose()
            emitHaptic(HapticSignal.LOSE)
            emitBoardShake(BoardShakeSignal.LOSE)
          }
          else -> {
            if (settings.value.soundEnabled) soundPlayer.playWin()
            emitHaptic(HapticSignal.WIN)
            emitBoardShake(BoardShakeSignal.WIN)
          }
        }
        // Total delay ~420ms (140ms + 280ms) so the winning line draws cleanly before summary appears
        delay(280L)
        _onlineState.update { it.copy(showOnlineSummary = true) }
      }

    // Only persist matches that actually completed or had moves played (skip empty waiting cancels)
    if (room.moveCount > 0 && outcome.isFinished) {
      val record =
        MatchRecord(
          categoryName = PlayCategory.ONLINE.name,
          difficultyName = AiDifficulty.OPTIMAL.name,
          humanSymbol = mySymbol.symbol.toString(),
          firstPlayer = "X",
          outcomeName = outcome.name,
          moveCount = room.moveCount.coerceIn(1, 9),
          durationSeconds = durationSeconds,
          boardSnapshot = if (room.board.length == 9) room.board else OnlineRoom.EMPTY_BOARD,
          winningLine = room.winningLine,
          playedAtMillis = System.currentTimeMillis(),
        )
      val counterField =
        when {
          iWon -> "onlineWins"
          iLost -> "onlineLosses"
          else -> "onlineDraws"
        }
      val repo = onlineRepo
      val oppName = room.opponentNameFor(myUid)
      viewModelScope.launch {
        matchRepository.recordMatch(record)
        repo?.uploadMatch(
          uid = myUid,
          record = record,
          matchId = syncIdForMatch(record),
          roomCode = room.id,
          opponentName = oppName,
        )
        repo?.incrementOnlineResult(myUid, counterField)
      }
    }
  }

  fun onOnlineCellTapped(index: Int) {
    val repo = onlineRepo ?: return
    val user = _onlineState.value.user ?: return
    val room = _onlineState.value.activeRoom ?: return
    if (index !in 0..8) return
    if (!room.isMyTurn(user.uid) || room.boardCells[index] != null) {
      onInvalidBoardTouch()
      return
    }
    viewModelScope.launch {
      val res = repo.submitMove(room.id, user.uid, index)
      if (res.isFailure) {
        _onlineState.update { it.copy(errorCode = OnlineErrorCode.NETWORK_OR_PERMISSION) }
      }
    }
  }

  fun leaveOnlineRoom() {
    val repo = onlineRepo
    val user = _onlineState.value.user
    val room = _onlineState.value.activeRoom
    roomJob?.cancel()
    onlineSummaryJob?.cancel()
    previousRoomBoard = null
    _onlineState.update {
      it.copy(
        activeRoom = null,
        showOnlineSummary = false,
        showMatchReadyModal = false,
        roomStartedAtMillis = 0L,
        lastPlacedIndex = null,
        errorCode = OnlineErrorCode.NONE,
      )
    }
    if (repo != null && user != null && room != null && !room.isTerminal) {
      viewModelScope.launch { repo.leaveOrAbandonRoom(room.id, user.uid) }
    }
    syncPublicRoomsListener()
  }

  /**
   * Leaves a finished room (without mutating it) and creates a brand-new waiting room
   * preserving the previous room's publicRoom setting.
   */
  fun createNewRoomFromFinished(publicRoom: Boolean) {
    roomJob?.cancel()
    onlineSummaryJob?.cancel()
    previousRoomBoard = null
    _onlineState.update {
      it.copy(
        activeRoom = null,
        showOnlineSummary = false,
        showMatchReadyModal = false,
        roomStartedAtMillis = 0L,
        lastPlacedIndex = null,
        errorCode = OnlineErrorCode.NONE,
      )
    }
    createRoomInternal(publicRoom = publicRoom)
  }

  fun dismissMatchReady() {
    _onlineState.update { it.copy(showMatchReadyModal = false) }
  }

  fun dismissOnlineSummary() {
    _onlineState.update { it.copy(showOnlineSummary = false) }
  }

  fun reopenOnlineSummary() {
    if (_onlineState.value.activeRoom?.isTerminal == true) {
      _onlineState.update { it.copy(showOnlineSummary = true) }
    }
  }

  fun startMatchFromTitle() {
    _activeScreen.value = ActiveScreen.PLAYING
    val saved = settingsStore.settings.value
    startNewGame(
      playCategory = saved.playCategory,
      difficulty = saved.difficulty,
      humanSymbol = saved.humanSymbol,
      showHints = saved.showHints,
    )
    syncPublicRoomsListener()
  }

  fun returnToTitle() {
    aiJob?.cancel()
    evalJob?.cancel()
    summaryJob?.cancel()
    onlineSummaryJob?.cancel()
    _showSummaryModal.value = false
    _onlineState.update { it.copy(showOnlineSummary = false, showMatchReadyModal = false) }
    closeReplay()
    _activeScreen.value = ActiveScreen.TITLE
    syncPublicRoomsListener()
  }

  fun openSettings() {
    val current = _activeScreen.value
    if (current != ActiveScreen.SETTINGS) {
      previousScreen = current
      _activeScreen.value = ActiveScreen.SETTINGS
      syncPublicRoomsListener()
    }
  }

  fun closeSettings() {
    if (_activeScreen.value == ActiveScreen.SETTINGS) {
      _activeScreen.value = previousScreen
      syncPublicRoomsListener()
    }
  }

  fun toggleLanguage() {
    val next = if (settings.value.language == AppLanguage.VI) AppLanguage.EN else AppLanguage.VI
    settingsStore.update { it.copy(language = next) }
  }

  fun setLanguage(language: AppLanguage) {
    settingsStore.update { it.copy(language = language) }
  }

  fun setThemeMode(mode: ThemeMode) {
    settingsStore.update { it.copy(themeMode = mode) }
  }

  fun setColorPalette(palette: ColorPalette) {
    settingsStore.update { it.copy(colorPalette = palette) }
  }

  fun toggleSound() {
    settingsStore.update { it.copy(soundEnabled = !it.soundEnabled) }
  }

  fun toggleHaptics() {
    settingsStore.update { it.copy(hapticsEnabled = !it.hapticsEnabled) }
  }

  fun selectPlayCategory(category: PlayCategory) {
    settingsStore.update { it.copy(playCategory = category) }
    if (_activeScreen.value == ActiveScreen.PLAYING && _boardState.value.playCategory != category) {
      if (category.isOnline) {
        aiJob?.cancel()
        evalJob?.cancel()
        summaryJob?.cancel()
        _showSummaryModal.value = false
        _boardState.update { it.copy(playCategory = category, isAiThinking = false) }
      } else {
        startNewGame(playCategory = category)
      }
    } else {
      _boardState.update {
        it.copy(
          playCategory = category,
          aiInsight =
            if (category == PlayCategory.TWO_PLAYER)
              AiInsight(reason = InsightReason.TWO_PLAYER_TURN)
            else AiInsight(reason = InsightReason.READY),
        )
      }
    }
    syncPublicRoomsListener()
  }

  fun selectDifficulty(difficulty: AiDifficulty) {
    settingsStore.update { it.copy(difficulty = difficulty) }
    if (_activeScreen.value == ActiveScreen.PLAYING && _boardState.value.difficulty != difficulty) {
      startNewGame(difficulty = difficulty)
    } else {
      _boardState.update { it.copy(difficulty = difficulty) }
    }
  }

  fun selectHumanSymbol(symbol: Player) {
    settingsStore.update { it.copy(humanSymbol = symbol) }
    if (_activeScreen.value == ActiveScreen.PLAYING && _boardState.value.humanSymbol != symbol) {
      startNewGame(humanSymbol = symbol)
    } else {
      _boardState.update { it.copy(humanSymbol = symbol) }
    }
  }

  fun swapSidesAndStart() {
    val newSym = _boardState.value.humanSymbol.opponent()
    settingsStore.update { it.copy(humanSymbol = newSym) }
    startNewGame(humanSymbol = newSym)
  }

  fun toggleHints() {
    val next = !_boardState.value.showHints
    settingsStore.update { it.copy(showHints = next) }
    _boardState.update { it.copy(showHints = next) }
    if (next) {
      if (settings.value.soundEnabled) soundPlayer.playHint()
      emitHaptic(HapticSignal.HINT)
      refreshEvaluations()
    } else {
      evalJob?.cancel()
      _boardState.update { it.copy(cellEvaluations = emptyMap()) }
    }
  }

  fun selectChartFilter(difficulty: AiDifficulty?) {
    _chartFilter.value = difficulty
  }

  fun dismissSummaryModal() {
    _showSummaryModal.value = false
  }

  fun reopenSummaryModal() {
    if (_boardState.value.outcome.isFinished) {
      _showSummaryModal.value = true
    }
  }

  fun openReplay(record: MatchRecord, queue: List<MatchRecord> = trendMatches.value) {
    val activeQueue = if (queue.any { it.id == record.id }) queue else listOf(record)
    val idx = activeQueue.indexOfFirst { it.id == record.id }.coerceAtLeast(0)
    _replayQueue.value = activeQueue
    _replayIndex.value = idx
    _replayRecord.value = activeQueue[idx]
  }

  fun openReplayAtChartIndex(index: Int) {
    val queue = trendMatches.value
    if (index !in queue.indices) return
    _replayQueue.value = queue
    _replayIndex.value = index
    _replayRecord.value = queue[index]
  }

  fun replayPrevious() {
    val queue = _replayQueue.value
    val nextIdx = _replayIndex.value - 1
    if (nextIdx in queue.indices) {
      _replayIndex.value = nextIdx
      _replayRecord.value = queue[nextIdx]
    }
  }

  fun replayNext() {
    val queue = _replayQueue.value
    val nextIdx = _replayIndex.value + 1
    if (nextIdx in queue.indices) {
      _replayIndex.value = nextIdx
      _replayRecord.value = queue[nextIdx]
    }
  }

  fun closeReplay() {
    _replayRecord.value = null
    _replayQueue.value = emptyList()
    _replayIndex.value = -1
  }

  fun clearAllStats() {
    closeReplay()
    val uid = _onlineState.value.user?.uid
    val repo = onlineRepo
    viewModelScope.launch {
      matchRepository.clearHistory()
      if (uid != null && repo != null) {
        repo.clearCloudMatches(uid)
      }
    }
  }

  fun startNewGame(
    playCategory: PlayCategory = _boardState.value.playCategory,
    difficulty: AiDifficulty = _boardState.value.difficulty,
    humanSymbol: Player = _boardState.value.humanSymbol,
    showHints: Boolean = _boardState.value.showHints,
  ) {
    aiJob?.cancel()
    evalJob?.cancel()
    summaryJob?.cancel()
    _showSummaryModal.value = false
    matchSavedForRound = false
    matchStartElapsedMs = SystemClock.elapsedRealtime()

    val firstTurn = if (playCategory == PlayCategory.TWO_PLAYER) humanSymbol else Player.X
    _boardState.update { prev ->
      BoardUiState(
        board = MinimaxEngine.emptyBoard(),
        playCategory = playCategory,
        difficulty = difficulty,
        humanSymbol = humanSymbol,
        currentTurn = firstTurn,
        outcome = GameOutcome.PLAYING,
        winningLine = null,
        isAiThinking = false,
        lastPlacedIndex = null,
        showHints = showHints,
        cellEvaluations = emptyMap(),
        aiInsight =
          if (playCategory == PlayCategory.TWO_PLAYER)
            AiInsight(reason = InsightReason.TWO_PLAYER_TURN)
          else AiInsight(reason = InsightReason.READY),
        lastDurationSeconds = 0,
        roundNumber = prev.roundNumber + 1,
      )
    }

    if (playCategory.isOnline) return

    if (playCategory.isVsAi && firstTurn != humanSymbol) {
      triggerAiTurn()
    } else if (showHints) {
      refreshEvaluations()
    }
  }

  fun onCellTapped(index: Int) {
    val state = _boardState.value
    if (state.playCategory.isOnline) {
      onOnlineCellTapped(index)
      return
    }
    if (index !in 0..8) return
    if (!state.isHumanTurn || state.board[index] != null) {
      onInvalidBoardTouch()
      return
    }
    applyMove(index, state.currentTurn, aiInsightOverride = null)
  }

  fun onInvalidBoardTouch() {
    emitHaptic(HapticSignal.TAP_REJECT)
    emitBoardShake(BoardShakeSignal.INVALID_TAP)
  }

  fun consumeHapticEvent() {
    _hapticEvent.value = null
  }

  fun consumeBoardShakeEvent() {
    _boardShakeEvent.value = null
  }

  private fun emitHaptic(signal: HapticSignal) {
    if (!settings.value.hapticsEnabled) return
    hapticCounter += 1
    _hapticEvent.value = HapticEvent(id = hapticCounter, signal = signal)
  }

  private fun emitBoardShake(signal: BoardShakeSignal) {
    shakeCounter += 1
    _boardShakeEvent.value = BoardShakeEvent(id = shakeCounter, signal = signal)
  }

  private fun applyMove(index: Int, player: Player, aiInsightOverride: AiInsight?) {
    val current = _boardState.value
    if (current.outcome.isFinished || current.board[index] != null) return

    val updatedBoard = current.board.toMutableList().apply { this[index] = player }
    val (outcome, winLine) = MinimaxEngine.evaluateOutcome(updatedBoard)

    if (settings.value.soundEnabled) {
      if (player == Player.X) soundPlayer.playPlaceX() else soundPlayer.playPlaceO()
    }

    val durationSec =
      ((SystemClock.elapsedRealtime() - matchStartElapsedMs) / 1000L).toInt().coerceAtLeast(1)

    _boardState.update {
      it.copy(
        board = updatedBoard,
        currentTurn = player.opponent(),
        outcome = outcome,
        winningLine = winLine,
        isAiThinking = false,
        lastPlacedIndex = index,
        cellEvaluations = emptyMap(),
        aiInsight = aiInsightOverride ?: it.aiInsight,
        lastDurationSeconds = if (outcome.isFinished) durationSec else it.lastDurationSeconds,
      )
    }

    if (outcome.isFinished) {
      handleGameFinished(_boardState.value, durationSec)
    } else if (current.playCategory.isVsAi && player == current.humanSymbol) {
      triggerAiTurn()
    } else if (_boardState.value.showHints) {
      refreshEvaluations()
    }
  }

  private fun triggerAiTurn() {
    val snapshot = _boardState.value
    if (!snapshot.playCategory.isVsAi || snapshot.outcome.isFinished) return

    _boardState.update { it.copy(isAiThinking = true, cellEvaluations = emptyMap()) }
    aiJob?.cancel()
    aiJob =
      viewModelScope.launch {
        val decision =
          withContext(Dispatchers.Default) {
            MinimaxEngine.chooseAiDecision(
              board = snapshot.board,
              aiPlayer = snapshot.aiSymbol,
              difficulty = snapshot.difficulty,
            )
          }
        delay(240L)
        applyMove(decision.cellIndex, snapshot.aiSymbol, aiInsightOverride = decision.insight)
      }
  }

  private fun refreshEvaluations() {
    val snapshot = _boardState.value
    if (
      !snapshot.showHints ||
        snapshot.outcome.isFinished ||
        snapshot.isAiThinking ||
        snapshot.playCategory.isOnline
    ) {
      _boardState.update { it.copy(cellEvaluations = emptyMap()) }
      return
    }
    evalJob?.cancel()
    evalJob =
      viewModelScope.launch {
        val evals =
          withContext(Dispatchers.Default) {
            MinimaxEngine.evaluateAllMoves(snapshot.board, snapshot.currentTurn)
          }
        _boardState.update { current ->
          if (current.showHints && current.board == snapshot.board && !current.isAiThinking) {
            current.copy(cellEvaluations = evals)
          } else {
            current
          }
        }
      }
  }

  private fun handleGameFinished(state: BoardUiState, durationSeconds: Int) {
    val winner =
      when (state.outcome) {
        GameOutcome.WIN_X -> Player.X
        GameOutcome.WIN_O -> Player.O
        else -> null
      }
    val humanLost = state.playCategory.isVsAi && winner != null && winner != state.humanSymbol

    summaryJob?.cancel()
    summaryJob =
      viewModelScope.launch {
        delay(140L)
        when {
          state.outcome == GameOutcome.DRAW -> {
            if (settings.value.soundEnabled) soundPlayer.playDraw()
            emitHaptic(HapticSignal.DRAW)
          }
          humanLost -> {
            if (settings.value.soundEnabled) soundPlayer.playLose()
            emitHaptic(HapticSignal.LOSE)
            emitBoardShake(BoardShakeSignal.LOSE)
          }
          else -> {
            if (settings.value.soundEnabled) soundPlayer.playWin()
            emitHaptic(HapticSignal.WIN)
            emitBoardShake(BoardShakeSignal.WIN)
          }
        }
        delay(220L)
        _showSummaryModal.value = true
      }

    if (!matchSavedForRound) {
      matchSavedForRound = true
      val record =
        MatchRecord(
          categoryName = state.playCategory.name,
          difficultyName = state.difficulty.name,
          humanSymbol = state.humanSymbol.symbol.toString(),
          firstPlayer =
            if (state.playCategory == PlayCategory.TWO_PLAYER) state.humanSymbol.symbol.toString()
            else "X",
          outcomeName = state.outcome.name,
          moveCount = state.moveCount,
          durationSeconds = durationSeconds,
          boardSnapshot = MinimaxEngine.serializeBoard(state.board),
          winningLine = state.winningLine?.joinToString(","),
        )
      val uid = _onlineState.value.user?.uid
      val repo = onlineRepo
      viewModelScope.launch {
        matchRepository.recordMatch(record)
        if (uid != null && repo != null) {
          val res = repo.uploadMatch(uid = uid, record = record)
          _onlineState.update {
            it.copy(
              syncStatus = if (res.isSuccess) CloudSyncStatus.SYNCED else CloudSyncStatus.ERROR
            )
          }
        }
      }
    }
  }

  private fun computeStats(matches: List<MatchRecord>): StatsSnapshot {
    var humanWins = 0
    var draws = 0
    var aiWins = 0
    var xWins = 0
    var oWins = 0
    var twoPlayerXWins = 0
    var twoPlayerDraws = 0
    var twoPlayerOWins = 0
    var onlineWins = 0
    var onlineDraws = 0
    var onlineLosses = 0
    var easyW = 0; var easyD = 0; var easyL = 0
    var medW = 0; var medD = 0; var medL = 0
    var optW = 0; var optD = 0; var optL = 0

    // Chronological oldest -> newest for best streaks
    val chronological = matches.asReversed()
    var runningWin = 0
    var bestWin = 0
    var runningUnbeaten = 0
    var bestUnbeaten = 0

    for (m in chronological) {
      when (m.outcome) {
        GameOutcome.WIN_X -> xWins++
        GameOutcome.WIN_O -> oWins++
        else -> Unit
      }
      if (m.category == PlayCategory.TWO_PLAYER) {
        when (m.outcome) {
          GameOutcome.WIN_X -> twoPlayerXWins++
          GameOutcome.DRAW -> twoPlayerDraws++
          GameOutcome.WIN_O -> twoPlayerOWins++
          else -> Unit
        }
        continue
      }
      if (m.category == PlayCategory.ONLINE) {
        val isWin =
          (m.outcome == GameOutcome.WIN_X && m.humanPlayer == Player.X) ||
            (m.outcome == GameOutcome.WIN_O && m.humanPlayer == Player.O)
        val isDraw = m.outcome == GameOutcome.DRAW
        when {
          isWin -> onlineWins++
          isDraw -> onlineDraws++
          else -> onlineLosses++
        }
        continue
      }

      val isWin =
        (m.outcome == GameOutcome.WIN_X && m.humanPlayer == Player.X) ||
          (m.outcome == GameOutcome.WIN_O && m.humanPlayer == Player.O)
      val isDraw = m.outcome == GameOutcome.DRAW

      when {
        isWin -> {
          humanWins++
          runningWin++
          runningUnbeaten++
          bestWin = maxOf(bestWin, runningWin)
          bestUnbeaten = maxOf(bestUnbeaten, runningUnbeaten)
          when (m.difficulty) {
            AiDifficulty.EASY -> easyW++
            AiDifficulty.MEDIUM -> medW++
            AiDifficulty.OPTIMAL -> optW++
          }
        }
        isDraw -> {
          draws++
          runningWin = 0
          runningUnbeaten++
          bestUnbeaten = maxOf(bestUnbeaten, runningUnbeaten)
          when (m.difficulty) {
            AiDifficulty.EASY -> easyD++
            AiDifficulty.MEDIUM -> medD++
            AiDifficulty.OPTIMAL -> optD++
          }
        }
        else -> {
          aiWins++
          runningWin = 0
          runningUnbeaten = 0
          when (m.difficulty) {
            AiDifficulty.EASY -> easyL++
            AiDifficulty.MEDIUM -> medL++
            AiDifficulty.OPTIMAL -> optL++
          }
        }
      }
    }

    val aiTotal = humanWins + draws + aiWins
    val winRate = if (aiTotal > 0) ((humanWins.toFloat() / aiTotal) * 100f).toInt() else 0
    val unbeatenRate =
      if (aiTotal > 0) (((humanWins + draws).toFloat() / aiTotal) * 100f).toInt() else 0

    return StatsSnapshot(
      totalMatches = matches.size,
      aiMatches = aiTotal,
      humanWins = humanWins,
      draws = draws,
      aiWins = aiWins,
      xWins = xWins,
      oWins = oWins,
      twoPlayerXWins = twoPlayerXWins,
      twoPlayerDraws = twoPlayerDraws,
      twoPlayerOWins = twoPlayerOWins,
      onlineWins = onlineWins,
      onlineDraws = onlineDraws,
      onlineLosses = onlineLosses,
      winRatePercent = winRate,
      unbeatenRatePercent = unbeatenRate,
      currentWinStreak = runningWin,
      bestWinStreak = bestWin,
      currentUnbeatenStreak = runningUnbeaten,
      bestUnbeatenStreak = bestUnbeaten,
      easyStats = DifficultyRecord(easyW, easyD, easyL),
      mediumStats = DifficultyRecord(medW, medD, medL),
      optimalStats = DifficultyRecord(optW, optD, optL),
    )
  }

  private fun computeTrendPoints(chronologicalMatches: List<MatchRecord>): List<TrendPoint> {
    if (chronologicalMatches.isEmpty()) return emptyList()

    var cw = 0
    var cd = 0
    var cl = 0
    return chronologicalMatches.mapIndexed { idx, m ->
      val isWin =
        (m.outcome == GameOutcome.WIN_X && m.humanPlayer == Player.X) ||
          (m.outcome == GameOutcome.WIN_O && m.humanPlayer == Player.O)
      val isDraw = m.outcome == GameOutcome.DRAW
      val projected =
        when {
          isWin -> {
            cw++
            ProjectedResult.WIN
          }
          isDraw -> {
            cd++
            ProjectedResult.DRAW
          }
          else -> {
            cl++
            ProjectedResult.LOSE
          }
        }
      TrendPoint(
        matchNumber = idx + 1,
        matchId = m.id,
        result = projected,
        cumulativeWins = cw,
        cumulativeDraws = cd,
        cumulativeLosses = cl,
      )
    }
  }

  override fun onCleared() {
    super.onCleared()
    aiJob?.cancel()
    evalJob?.cancel()
    summaryJob?.cancel()
    profileJob?.cancel()
    roomJob?.cancel()
    syncJob?.cancel()
    soundPlayer.release()
  }
}
