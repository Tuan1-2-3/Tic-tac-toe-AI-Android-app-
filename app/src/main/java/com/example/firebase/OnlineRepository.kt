package com.example.firebase

import android.content.Context
import com.example.R
import com.example.data.MatchRecord
import com.example.game.GameOutcome
import com.example.game.MinimaxEngine
import com.example.game.Player
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import java.security.SecureRandom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await

class RoomJoinException(val reason: OnlineErrorCode, message: String) : Exception(message)

class OnlineRepository(private val context: Context) {

  private val firestore: FirebaseFirestore by lazy {
    val dbId = context.getString(R.string.firestore_database_id)
    FirebaseFirestore.getInstance(dbId)
  }

  private val rng = SecureRandom()

  private fun profileDoc(uid: String) =
    firestore.collection("users").document(uid).collection("public").document("profile")

  private fun matchesCol(uid: String) =
    firestore.collection("users").document(uid).collection("matches")

  private fun roomsCol() = firestore.collection("rooms")

  fun generateRoomCode(): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    return buildString(6) {
      repeat(6) { append(alphabet[rng.nextInt(alphabet.length)]) }
    }
  }

  fun normalizeRoomCode(raw: String): String =
    raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)

  suspend fun ensurePublicProfile(user: OnlineUser): Result<Unit> =
    runCatching {
      val path = "users/${user.uid}/public/profile"
      try {
        val doc = profileDoc(user.uid).get().await()
        if (!doc.exists()) {
          val data =
            buildMap<String, Any?> {
                put("displayName", user.displayName.take(60).ifBlank { "Player" })
                put("photoUrl", user.photoUrl?.take(512))
                put("onlineWins", 0)
                put("onlineDraws", 0)
                put("onlineLosses", 0)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
              }
              .filterValues { it != null }
              .mapValues { it.value!! }
          profileDoc(user.uid).set(data).await()
        } else {
          val updates =
            buildMap<String, Any?> {
                put("displayName", user.displayName.take(60).ifBlank { "Player" })
                put("photoUrl", user.photoUrl?.take(512))
                put("updatedAt", FieldValue.serverTimestamp())
              }
              .filterValues { it != null }
              .mapValues { it.value!! }
          profileDoc(user.uid).set(updates, SetOptions.merge()).await()
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, path)
        throw e
      }
    }

  fun observeProfile(uid: String): Flow<PublicProfile> =
    callbackFlow {
      val path = "users/$uid/public/profile"
      val reg =
        profileDoc(uid).addSnapshotListener { snap, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.GET, path)
            close(error)
            return@addSnapshotListener
          }
          if (snap != null && snap.exists()) {
            trySend(snap.toPublicProfile())
          }
        }
      awaitClose { reg.remove() }
    }.catch { error ->
      val fsEx =
        generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
      if (fsEx != null) {
        handleFirestoreError(fsEx, OperationType.GET, "users/$uid/public/profile")
      } else if (error is CancellationException) {
        throw error
      }
    }

  suspend fun incrementOnlineResult(uid: String, resultField: String): Result<Unit> =
    runCatching {
      val safeField =
        when (resultField) {
          "onlineWins",
          "onlineDraws",
          "onlineLosses" -> resultField
          else -> throw IllegalArgumentException("Unsupported counter field: $resultField")
        }
      val path = "users/$uid/public/profile"
      try {
        profileDoc(uid)
          .update(
            mapOf(
              safeField to FieldValue.increment(1L),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
        throw e
      }
    }

  suspend fun uploadMatch(
    uid: String,
    record: MatchRecord,
    matchId: String = syncIdForMatch(record),
    roomCode: String? = null,
    opponentName: String? = null,
  ): Result<String> =
    runCatching {
      val path = "users/$uid/matches/$matchId"
      try {
        val docRef = matchesCol(uid).document(matchId)
        val existing = docRef.get().await()
        if (!existing.exists()) {
          docRef.set(record.toCloudMap(roomCode = roomCode, opponentName = opponentName)).await()
        }
        matchId
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, path)
        throw e
      }
    }

  suspend fun fetchCloudMatches(uid: String): Result<List<CloudMatch>> =
    runCatching {
      val path = "users/$uid/matches"
      try {
        val snap =
          matchesCol(uid)
            .orderBy("playedAtMillis", Query.Direction.DESCENDING)
            .limit(200)
            .get()
            .await()
        snap.documents.mapNotNull { it.toCloudMatch() }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, path)
        throw e
      }
    }

  suspend fun clearCloudMatches(uid: String): Result<Unit> =
    runCatching {
      val path = "users/$uid/matches"
      try {
        val snap = matchesCol(uid).limit(200).get().await()
        if (snap.isEmpty) return@runCatching
        val batch = firestore.batch()
        snap.documents.forEach { batch.delete(it.reference) }
        batch.commit().await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, path)
        throw e
      }
    }

  suspend fun createRoom(user: OnlineUser, publicRoom: Boolean): Result<OnlineRoom> =
    runCatching {
      var lastError: Exception? = null
      repeat(5) {
        val code = generateRoomCode()
        val path = "rooms/$code"
        try {
          val docRef = roomsCol().document(code)
          val roomData =
            mapOf(
              "hostUid" to user.uid,
              "hostName" to user.displayName.take(60).ifBlank { "Player" },
              "publicRoom" to publicRoom,
              "status" to OnlineRoom.STATUS_WAITING,
              "board" to OnlineRoom.EMPTY_BOARD,
              "currentTurn" to "X",
              "outcome" to GameOutcome.PLAYING.name,
              "moveCount" to 0,
              "memberUids" to listOf(user.uid),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          val created =
            firestore.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                  false
                } else {
                  tx.set(docRef, roomData)
                  true
                }
              }
              .await()
          if (created) {
            return@runCatching OnlineRoom(
              id = code,
              hostUid = user.uid,
              hostName = user.displayName.take(60).ifBlank { "Player" },
              publicRoom = publicRoom,
              status = OnlineRoom.STATUS_WAITING,
              board = OnlineRoom.EMPTY_BOARD,
              currentTurn = "X",
              outcome = GameOutcome.PLAYING.name,
              moveCount = 0,
              memberUids = listOf(user.uid),
            )
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          lastError = e
          handleFirestoreError(e, OperationType.CREATE, path)
        }
      }
      throw lastError ?: IllegalStateException("Could not allocate a unique room code.")
    }

  suspend fun joinRoomByCode(user: OnlineUser, rawCode: String): Result<OnlineRoom> =
    runCatching {
      val code = normalizeRoomCode(rawCode)
      if (code.length != 6) {
        throw RoomJoinException(OnlineErrorCode.INVALID_CODE, "Room code must be 6 characters.")
      }
      val path = "rooms/$code"
      val docRef = roomsCol().document(code)
      try {
        firestore.runTransaction { tx ->
            val snap = tx.get(docRef)
            if (!snap.exists()) {
              throw RoomJoinException(OnlineErrorCode.ROOM_NOT_FOUND, "Room $code not found.")
            }
            val room = snap.toOnlineRoom()
            if (room.hostUid == user.uid) {
              return@runTransaction room
            }
            if (room.guestUid == user.uid) {
              return@runTransaction room
            }
            if (room.status != OnlineRoom.STATUS_WAITING || !room.guestUid.isNullOrBlank()) {
              throw RoomJoinException(OnlineErrorCode.ROOM_FULL, "Room $code is already full.")
            }
            val updatedMembers = listOf(room.hostUid, user.uid)
            tx.update(
              docRef,
              mapOf(
                "guestUid" to user.uid,
                "guestName" to user.displayName.take(60).ifBlank { "Player" },
                "status" to OnlineRoom.STATUS_PLAYING,
                "memberUids" to updatedMembers,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
            room.copy(
              guestUid = user.uid,
              guestName = user.displayName.take(60).ifBlank { "Player" },
              status = OnlineRoom.STATUS_PLAYING,
              memberUids = updatedMembers,
            )
          }
          .await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: RoomJoinException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.TRANSACTION, path)
        throw e
      }
    }

  /**
   * Finds an open public waiting room hosted by someone else, or creates a new public waiting room.
   */
  suspend fun findOrCreatePublicRoom(user: OnlineUser): Result<OnlineRoom> =
    runCatching {
      val path = "rooms"
      try {
        val snap =
          roomsCol()
            .whereEqualTo("status", OnlineRoom.STATUS_WAITING)
            .whereEqualTo("publicRoom", true)
            .limit(10)
            .get()
            .await()

        val candidates =
          snap.documents
            .map { it.toOnlineRoom() }
            .filter { it.hostUid != user.uid && it.guestUid.isNullOrBlank() }

        for (candidate in candidates) {
          val joined = joinRoomByCode(user, candidate.id)
          if (joined.isSuccess) return@runCatching joined.getOrThrow()
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, path)
      }
      createRoom(user = user, publicRoom = true).getOrThrow()
    }

  /**
   * Streams public waiting rooms in real time.
   * Query filters strictly match firestore.rules allow list (status == 'waiting' && publicRoom == true).
   */
  fun observePublicWaitingRooms(): Flow<List<OnlineRoom>> =
    callbackFlow {
      val path = "rooms"
      val reg =
        roomsCol()
          .whereEqualTo("status", OnlineRoom.STATUS_WAITING)
          .whereEqualTo("publicRoom", true)
          .limit(20)
          .addSnapshotListener { snap, error ->
            if (error != null) {
              handleFirestoreError(error, OperationType.LIST, path)
              close(error)
              return@addSnapshotListener
            }
            val rooms =
              snap?.documents
                ?.map { it.toOnlineRoom() }
                ?.filter { it.guestUid.isNullOrBlank() }
                ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                ?: emptyList()
            trySend(rooms)
          }
      awaitClose { reg.remove() }
    }.catch { error ->
      val fsEx =
        generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
      if (fsEx != null) {
        handleFirestoreError(fsEx, OperationType.LIST, "rooms")
      } else if (error is CancellationException) {
        throw error
      }
      emit(emptyList())
    }

  fun observeRoom(roomCode: String): Flow<OnlineRoom?> =
    callbackFlow {
      val path = "rooms/$roomCode"
      val reg =
        roomsCol().document(roomCode).addSnapshotListener { snap, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.GET, path)
            close(error)
            return@addSnapshotListener
          }
          trySend(if (snap != null && snap.exists()) snap.toOnlineRoom() else null)
        }
      awaitClose { reg.remove() }
    }.catch { error ->
      val fsEx =
        generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
      if (fsEx != null) {
        handleFirestoreError(fsEx, OperationType.GET, "rooms/$roomCode")
      } else if (error is CancellationException) {
        throw error
      }
      emit(null)
    }

  suspend fun submitMove(
    roomCode: String,
    userUid: String,
    cellIndex: Int,
  ): Result<Unit> =
    runCatching {
      if (cellIndex !in 0..8) throw IllegalArgumentException("Cell index out of bounds")
      val path = "rooms/$roomCode"
      val docRef = roomsCol().document(roomCode)
      try {
        firestore.runTransaction { tx ->
            val snap = tx.get(docRef)
            if (!snap.exists()) return@runTransaction
            val room = snap.toOnlineRoom()
            if (room.status != OnlineRoom.STATUS_PLAYING) return@runTransaction
            val mySym = room.mySymbol(userUid) ?: return@runTransaction
            if (room.parsedTurn != mySym) return@runTransaction

            val cells = room.boardCells.toMutableList()
            if (cells[cellIndex] != null) return@runTransaction
            cells[cellIndex] = mySym

            val (outcome, winLine) = MinimaxEngine.evaluateOutcome(cells)
            val serialized = MinimaxEngine.serializeBoard(cells)
            val nextMoveCount = room.moveCount + 1
            val updates =
              mutableMapOf<String, Any>(
                "board" to serialized,
                "currentTurn" to mySym.opponent().symbol.toString(),
                "moveCount" to nextMoveCount,
                "outcome" to outcome.name,
                "status" to
                  if (outcome.isFinished) OnlineRoom.STATUS_FINISHED
                  else OnlineRoom.STATUS_PLAYING,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            if (outcome == GameOutcome.WIN_X) {
              updates["winnerUid"] = room.hostUid
            } else if (outcome == GameOutcome.WIN_O && !room.guestUid.isNullOrBlank()) {
              updates["winnerUid"] = room.guestUid
            }
            if (winLine != null) {
              updates["winningLine"] = winLine.joinToString(",")
            }
            tx.update(docRef, updates)
          }
          .await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.TRANSACTION, path)
        throw e
      }
    }

  suspend fun leaveOrAbandonRoom(roomCode: String, userUid: String): Result<Unit> =
    runCatching {
      val path = "rooms/$roomCode"
      val docRef = roomsCol().document(roomCode)
      try {
        firestore.runTransaction { tx ->
            val snap = tx.get(docRef)
            if (!snap.exists()) return@runTransaction
            val room = snap.toOnlineRoom()
            when {
              room.status == OnlineRoom.STATUS_WAITING && room.hostUid == userUid -> {
                tx.delete(docRef)
              }
              room.status == OnlineRoom.STATUS_PLAYING && userUid in room.memberUids -> {
                val updates =
                  mutableMapOf<String, Any>(
                    "status" to OnlineRoom.STATUS_ABANDONED,
                    "updatedAt" to FieldValue.serverTimestamp(),
                  )
                if (userUid == room.hostUid && !room.guestUid.isNullOrBlank()) {
                  updates["winnerUid"] = room.guestUid
                  updates["outcome"] = GameOutcome.WIN_O.name
                } else if (userUid == room.guestUid) {
                  updates["winnerUid"] = room.hostUid
                  updates["outcome"] = GameOutcome.WIN_X.name
                }
                tx.update(docRef, updates)
              }
            }
          }
          .await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.TRANSACTION, path)
        throw e
      }
    }

  suspend fun deleteAllUserCloudData(uid: String): Result<Unit> =
    runCatching {
      try {
        val roomsSnap = roomsCol().whereArrayContains("memberUids", uid).get().await()
        for (doc in roomsSnap.documents) {
          val room = doc.toOnlineRoom()
          if (
            (room.status == OnlineRoom.STATUS_WAITING && room.hostUid == uid) ||
              (room.status == OnlineRoom.STATUS_PLAYING && uid in room.memberUids)
          ) {
            leaveOrAbandonRoom(room.id, uid).getOrThrow()
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "rooms")
        throw e
      }

      try {
        while (true) {
          val snap = matchesCol(uid).limit(400).get().await()
          if (snap.isEmpty) break
          val batch = firestore.batch()
          snap.documents.forEach { batch.delete(it.reference) }
          batch.commit().await()
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/$uid/matches")
        throw e
      }

      try {
        profileDoc(uid).delete().await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/$uid/public/profile")
        throw e
      }
    }
}

private fun DocumentSnapshot.toPublicProfile(): PublicProfile {
  val data = this.data ?: return PublicProfile()
  return PublicProfile(
    displayName = (data["displayName"] as? String)?.takeIf { it.isNotBlank() } ?: "Player",
    photoUrl = data["photoUrl"] as? String,
    onlineWins = (data["onlineWins"] as? Number)?.toInt() ?: 0,
    onlineDraws = (data["onlineDraws"] as? Number)?.toInt() ?: 0,
    onlineLosses = (data["onlineLosses"] as? Number)?.toInt() ?: 0,
    createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
    updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
  )
}

private fun DocumentSnapshot.toCloudMatch(): CloudMatch? {
  val data = this.data ?: return null
  return CloudMatch(
    id = id,
    categoryName = (data["categoryName"] as? String) ?: "VS_AI",
    difficultyName = (data["difficultyName"] as? String) ?: "OPTIMAL",
    humanSymbol = (data["humanSymbol"] as? String) ?: "X",
    firstPlayer = (data["firstPlayer"] as? String) ?: "X",
    outcomeName = (data["outcomeName"] as? String) ?: "DRAW",
    moveCount = (data["moveCount"] as? Number)?.toInt() ?: 1,
    durationSeconds = (data["durationSeconds"] as? Number)?.toInt() ?: 0,
    boardSnapshot = (data["boardSnapshot"] as? String) ?: OnlineRoom.EMPTY_BOARD,
    winningLine = data["winningLine"] as? String,
    playedAtMillis = (data["playedAtMillis"] as? Number)?.toLong() ?: 0L,
    roomCode = data["roomCode"] as? String,
    opponentName = data["opponentName"] as? String,
    createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
    updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
  )
}

private fun DocumentSnapshot.toOnlineRoom(): OnlineRoom {
  val data = this.data ?: return OnlineRoom(id = id)
  val rawMembers = (data["memberUids"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
  return OnlineRoom(
    id = id,
    hostUid = (data["hostUid"] as? String) ?: "",
    hostName = (data["hostName"] as? String)?.takeIf { it.isNotBlank() } ?: "Player",
    guestUid = data["guestUid"] as? String,
    guestName = data["guestName"] as? String,
    publicRoom = (data["publicRoom"] as? Boolean) ?: true,
    status = (data["status"] as? String) ?: OnlineRoom.STATUS_WAITING,
    board = (data["board"] as? String) ?: OnlineRoom.EMPTY_BOARD,
    currentTurn = (data["currentTurn"] as? String) ?: "X",
    outcome = (data["outcome"] as? String) ?: GameOutcome.PLAYING.name,
    winnerUid = data["winnerUid"] as? String,
    winningLine = data["winningLine"] as? String,
    moveCount = (data["moveCount"] as? Number)?.toInt() ?: 0,
    memberUids = rawMembers,
    createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
    updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
  )
}
