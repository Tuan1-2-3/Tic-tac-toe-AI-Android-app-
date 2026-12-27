package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MatchDao {
  @Query("SELECT * FROM match_history ORDER BY playedAtMillis DESC, id DESC")
  fun getAllMatches(): Flow<List<MatchRecord>>

  @Query("SELECT * FROM match_history ORDER BY playedAtMillis DESC, id DESC")
  suspend fun getAllMatchesOnce(): List<MatchRecord>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMatch(record: MatchRecord)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMatches(records: List<MatchRecord>)

  @Query("DELETE FROM match_history WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM match_history")
  suspend fun clearAll()
}
