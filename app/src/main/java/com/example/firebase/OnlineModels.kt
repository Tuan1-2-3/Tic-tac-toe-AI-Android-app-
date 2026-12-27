package com.example.firebase

import androidx.annotation.Keep
import com.example.data.MatchRecord
import com.example.game.AiDifficulty
import com.example.game.GameOutcome
import com.example.game.MinimaxEngine
import com.example.game.PlayCategory
import com.example.game.Player
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

data class OnlineUser(
  val uid: String = "",
  val displayName: String = "Player",
  val photoUrl: String? = null,
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
  val displayName: String = "Player",
  val photoUrl: String? = null,
  val onlineWins: Int = 0,
  val onlineDraws: Int = 0,
  val onlineLosses: Int = 0,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudMatch(
  @DocumentId val id: String = "",
  val categoryName: String = PlayCategory.VS_AI.name,
  val difficultyName: String = AiDifficulty.OPTIMAL.name,
  val humanSymbol: String = "X",
  val firstPlayer: String = "X",
  val outcomeName: String = GameOutcome.DRAW.name,
  val moveCount: Int = 1,
  val durationSeconds: Int = 0,
  val boardSnapshot: String = ".........",
  val winningLine: String? = null,
  val playedAtMillis: Long = 0L,
  val roomCode: String? = null,
  val opponentName: String? = null,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toLocalMatchRecord(): MatchRecord =
    MatchRecord(
      id = 0L,
      categoryName =
        runCatching { PlayCategory.valueOf(categoryName).name }
          .getOrDefault(PlayCategory.VS_AI.name),
      difficultyName =
        runCatching { AiDifficulty.valueOf(difficultyName).name }
          .getOrDefault(AiDifficulty.OPTIMAL.name),
      humanSymbol = if (humanSymbol == "O") "O" else "X",
      firstPlayer = if (firstPlayer == "O") "O" else "X",
      outcomeName =
        runCatching { GameOutcome.valueOf(outcomeName).name }
          .getOrDefault(GameOutcome.DRAW.name),
      moveCount = moveCount.coerceIn(1, 9),
      durationSeconds = durationSeconds.coerceIn(0, 86400),
      boardSnapshot = if (boardSnapshot.length == 9) boardSnapshot else ".........",
      winningLine = winningLine?.takeIf { it.isNotBlank() },
      playedAtMillis = if (playedAtMillis > 0L) playedAtMillis else System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class OnlineRoom(
  @DocumentId val id: String = "",
  val hostUid: String = "",
  val hostName: String = "Player",
  val guestUid: String? = null,
  val guestName: String? = null,
  val publicRoom: Boolean = true,
  val status: String = STATUS_WAITING,
  val board: String = EMPTY_BOARD,
  val currentTurn: String = "X",
  val outcome: String = GameOutcome.PLAYING.name,
  val winnerUid: String? = null,
  val winningLine: String? = null,
  val moveCount: Int = 0,
  val memberUids: List<String> = emptyList(),
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  val boardCells: List<Player?>
    get() = MinimaxEngine.deserializeBoard(if (board.length == 9) board else EMPTY_BOARD)

  val parsedOutcome: GameOutcome
    get() = runCatching { GameOutcome.valueOf(outcome) }.getOrDefault(GameOutcome.PLAYING)

  val parsedTurn: Player
    get() = if (currentTurn == "O") Player.O else Player.X

  val winningIndices: List<Int>?
    get() = winningLine?.split(',')?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 3 }

  fun mySymbol(myUid: String): Player? =
    when (myUid) {
      hostUid -> Player.X
      guestUid -> Player.O
      else -> null
    }

  fun opponentNameFor(myUid: String): String? =
    when (myUid) {
      hostUid -> guestName
      guestUid -> hostName
      else -> null
    }

  fun isMyTurn(myUid: String): Boolean {
    if (status != STATUS_PLAYING) return false
    val mySym = mySymbol(myUid) ?: return false
    return mySym == parsedTurn
  }

  val isTerminal: Boolean
    get() = status == STATUS_FINISHED || status == STATUS_ABANDONED

  companion object {
    const val STATUS_WAITING = "waiting"
    const val STATUS_PLAYING = "playing"
    const val STATUS_FINISHED = "finished"
    const val STATUS_ABANDONED = "abandoned"
    const val EMPTY_BOARD = "........."
  }
}

enum class CloudSyncStatus {
  IDLE,
  SYNCING,
  SYNCED,
  ERROR,
}

enum class OnlineErrorCode {
  NONE,
  SIGN_IN_FAILED,
  ROOM_NOT_FOUND,
  ROOM_FULL,
  INVALID_CODE,
  NETWORK_OR_PERMISSION,
}

enum class DeleteAccountStatus {
  IDLE,
  DELETING,
  SUCCESS,
  CANCELLED,
  ERROR,
}

data class OnlineUiState(
  val user: OnlineUser? = null,
  val profile: PublicProfile = PublicProfile(),
  val activeRoom: OnlineRoom? = null,
  val isAuthBusy: Boolean = false,
  val isLobbyBusy: Boolean = false,
  val isMatchmaking: Boolean = false,
  val isDeletingAccount: Boolean = false,
  val deleteAccountStatus: DeleteAccountStatus = DeleteAccountStatus.IDLE,
  val syncStatus: CloudSyncStatus = CloudSyncStatus.IDLE,
  val errorCode: OnlineErrorCode = OnlineErrorCode.NONE,
  val errorDetail: String? = null,
  val roomStartedAtMillis: Long = 0L,
  val lastMatchDurationSeconds: Int = 0,
  val lastPlacedIndex: Int? = null,
  val showOnlineSummary: Boolean = false,
  val showMatchReadyModal: Boolean = false,
  val publicWaitingRooms: List<OnlineRoom> = emptyList(),
  val isLoadingPublicRooms: Boolean = false,
)

fun syncIdForMatch(record: MatchRecord): String {
  val safeCategory =
    runCatching { PlayCategory.valueOf(record.categoryName).name }
      .getOrDefault(PlayCategory.VS_AI.name)
  val hash = record.boardSnapshot.hashCode().toUInt().toString(16)
  return "m_${record.playedAtMillis}_${safeCategory}_$hash"
}

fun MatchRecord.toCloudMap(
  roomCode: String? = null,
  opponentName: String? = null,
): Map<String, Any> {
  val safeCategory =
    when (categoryName) {
      PlayCategory.VS_AI.name,
      PlayCategory.TWO_PLAYER.name,
      PlayCategory.ONLINE.name -> categoryName
      else -> PlayCategory.VS_AI.name
    }
  val safeDifficulty =
    when (difficultyName) {
      AiDifficulty.EASY.name,
      AiDifficulty.MEDIUM.name,
      AiDifficulty.OPTIMAL.name -> difficultyName
      else -> AiDifficulty.OPTIMAL.name
    }
  val safeOutcome =
    when (outcomeName) {
      GameOutcome.WIN_X.name,
      GameOutcome.WIN_O.name,
      GameOutcome.DRAW.name -> outcomeName
      else -> GameOutcome.DRAW.name
    }
  val safeBoard = if (boardSnapshot.length == 9) boardSnapshot else OnlineRoom.EMPTY_BOARD

  return buildMap<String, Any?> {
      put("categoryName", safeCategory)
      put("difficultyName", safeDifficulty)
      put("humanSymbol", if (humanSymbol == "O") "O" else "X")
      put("firstPlayer", if (firstPlayer == "O") "O" else "X")
      put("outcomeName", safeOutcome)
      put("moveCount", moveCount.coerceIn(1, 9))
      put("durationSeconds", durationSeconds.coerceIn(0, 86400))
      put("boardSnapshot", safeBoard)
      put("winningLine", winningLine?.takeIf { it.isNotBlank() && it.length <= 32 })
      put("playedAtMillis", if (playedAtMillis > 0L) playedAtMillis else System.currentTimeMillis())
      put("roomCode", roomCode?.takeIf { it.length == 6 })
      put("opponentName", opponentName?.takeIf { it.isNotBlank() }?.take(60))
      put("createdAt", FieldValue.serverTimestamp())
      put("updatedAt", FieldValue.serverTimestamp())
    }
    .filterValues { it != null }
    .mapValues { it.value!! }
}
