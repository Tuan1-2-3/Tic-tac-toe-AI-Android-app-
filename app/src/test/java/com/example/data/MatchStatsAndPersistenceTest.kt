package com.example.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.game.AiDifficulty
import com.example.game.AppLanguage
import com.example.game.ColorPalette
import com.example.game.GameOutcome
import com.example.game.PlayCategory
import com.example.game.Player
import com.example.game.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MatchStatsAndPersistenceTest {
  private lateinit var db: AppDatabase
  private lateinit var dao: MatchDao
  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    dao = db.matchDao()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun dao_ordersMatchesNewestFirstWithStableIdTieBreaker() = runBlocking {
    val sameTime = 1_700_000_000_000L
    dao.insertMatch(sampleRecord(outcome = GameOutcome.WIN_X, time = sameTime, snapshot = "XXXOO...."))
    dao.insertMatch(sampleRecord(outcome = GameOutcome.DRAW, time = sameTime, snapshot = "XOXOOXXXO"))
    dao.insertMatch(sampleRecord(outcome = GameOutcome.WIN_O, time = sameTime + 500L, snapshot = "OOOXX...."))

    val all = dao.getAllMatches().first()
    assertEquals(3, all.size)
    assertEquals("OOOXX....", all[0].boardSnapshot)
    assertEquals("XOXOOXXXO", all[1].boardSnapshot)
    assertEquals("XXXOO....", all[2].boardSnapshot)
  }

  @Test
  fun dao_deleteAndClearAllWorkProperly() = runBlocking {
    dao.insertMatch(sampleRecord(outcome = GameOutcome.WIN_X, time = 100L))
    dao.insertMatch(sampleRecord(outcome = GameOutcome.DRAW, time = 200L))

    val firstBatch = dao.getAllMatches().first()
    assertEquals(2, firstBatch.size)

    dao.deleteById(firstBatch.first().id)
    val afterDelete = dao.getAllMatches().first()
    assertEquals(1, afterDelete.size)

    dao.clearAll()
    assertTrue(dao.getAllMatches().first().isEmpty())
  }

  @Test
  fun matchRecord_handlesCorruptedEnumsAndWinningLinesGracefully() {
    val bad =
      MatchRecord(
        categoryName = "UNKNOWN_CAT",
        difficultyName = "IMPOSSIBLE_999",
        humanSymbol = "",
        firstPlayer = "X",
        outcomeName = "BOGUS",
        moveCount = 5,
        durationSeconds = 12,
        boardSnapshot = "XXX......",
        winningLine = "0,bad,2",
      )
    assertEquals(PlayCategory.VS_AI, bad.category)
    assertEquals(AiDifficulty.OPTIMAL, bad.difficulty)
    assertEquals(GameOutcome.DRAW, bad.outcome)
    assertEquals(Player.X, bad.humanPlayer)
    assertNull(bad.winningIndices)

    val good = bad.copy(winningLine = "0,4,8", humanSymbol = "O")
    assertEquals(listOf(0, 4, 8), good.winningIndices)
    assertEquals(Player.O, good.humanPlayer)

    val legacyTournament = bad.copy(categoryName = "TOURNAMENT")
    assertEquals(PlayCategory.VS_AI, legacyTournament.category)
  }

  @Test
  fun settingsStore_persistsAllPreferencesAcrossInstances() {
    val prefs = context.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().clear().commit()

    val store1 = SettingsStore(context)
    store1.update {
      it.copy(
        language = AppLanguage.EN,
        themeMode = ThemeMode.DARK,
        colorPalette = ColorPalette.FOREST,
        playCategory = PlayCategory.ONLINE,
        difficulty = AiDifficulty.EASY,
        humanSymbol = Player.O,
        showHints = true,
        soundEnabled = false,
        hapticsEnabled = false,
      )
    }

    // Re-instantiate to verify persistence read from SharedPreferences
    val store2 = SettingsStore(context)
    val loaded = store2.settings.value
    assertEquals(AppLanguage.EN, loaded.language)
    assertEquals(ThemeMode.DARK, loaded.themeMode)
    assertEquals(ColorPalette.FOREST, loaded.colorPalette)
    assertEquals(PlayCategory.ONLINE, loaded.playCategory)
    assertEquals(AiDifficulty.EASY, loaded.difficulty)
    assertEquals(Player.O, loaded.humanSymbol)
    assertTrue(loaded.showHints)
    assertEquals(false, loaded.soundEnabled)
    assertEquals(false, loaded.hapticsEnabled)
  }

  @Test
  fun settingsStore_legacyTournamentFallsBackToVsAi() {
    val prefs = context.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().clear().putString("play_category", "TOURNAMENT").commit()
    val loaded = SettingsStore(context).settings.value
    assertEquals(PlayCategory.VS_AI, loaded.playCategory)
  }

  @Test
  fun settingsStore_migratesLegacyBoardThemeKeysCorrectly() {
    val prefs = context.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE)

    val cases =
      listOf(
        "CLASSIC" to (ThemeMode.LIGHT to ColorPalette.DEFAULT),
        "OCEAN" to (ThemeMode.LIGHT to ColorPalette.OCEAN),
        "DARK" to (ThemeMode.DARK to ColorPalette.DEFAULT),
      )

    for ((legacy, expected) in cases) {
      prefs.edit().clear().putString("board_theme", legacy).commit()
      val loaded = SettingsStore(context).settings.value
      assertEquals("Legacy $legacy mode", expected.first, loaded.themeMode)
      assertEquals("Legacy $legacy palette", expected.second, loaded.colorPalette)
    }
  }

  private fun sampleRecord(
    outcome: GameOutcome,
    time: Long,
    snapshot: String = "XXXOO....",
    category: PlayCategory = PlayCategory.VS_AI,
    difficulty: AiDifficulty = AiDifficulty.OPTIMAL,
  ): MatchRecord =
    MatchRecord(
      categoryName = category.name,
      difficultyName = difficulty.name,
      humanSymbol = "X",
      firstPlayer = "X",
      outcomeName = outcome.name,
      moveCount = 5,
      durationSeconds = 9,
      boardSnapshot = snapshot,
      winningLine = if (outcome == GameOutcome.DRAW) null else "0,1,2",
      playedAtMillis = time,
    )
}
