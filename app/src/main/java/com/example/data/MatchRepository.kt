package com.example.data

import kotlinx.coroutines.flow.Flow

class MatchRepository(private val matchDao: MatchDao) {
  val allMatches: Flow<List<MatchRecord>> = matchDao.getAllMatches()

  suspend fun getAllMatchesOnce(): List<MatchRecord> = matchDao.getAllMatchesOnce()

  suspend fun recordMatch(record: MatchRecord) {
    matchDao.insertMatch(record)
  }

  suspend fun recordMatches(records: List<MatchRecord>) {
    if (records.isNotEmpty()) matchDao.insertMatches(records)
  }

  suspend fun deleteMatch(id: Long) {
    matchDao.deleteById(id)
  }

  suspend fun clearHistory() {
    matchDao.clearAll()
  }
}
