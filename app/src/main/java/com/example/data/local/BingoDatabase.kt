package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.GameSnapshot
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "game_state")
data class GameStateEntity(
  @PrimaryKey val id: Int = 1,
  val activeCardIdsCsv: String = "",
  val calledBallsCsv: String = "",
  val markColorId: String = "green",
  val selectedRulesCsv: String = "",
  val numberOffset: Int = 0,
  val isDarkMode: Boolean = false,
  val undoStackJson: String = "[]",
  val redoStackJson: String = "[]",
  val updatedAt: Long = System.currentTimeMillis(),
)

@Dao
interface GameStateDao {
  @Query("SELECT * FROM game_state WHERE id = 1")
  fun observeState(): Flow<GameStateEntity?>

  @Query("SELECT * FROM game_state WHERE id = 1")
  suspend fun getState(): GameStateEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun saveState(state: GameStateEntity)
}

@Database(entities = [GameStateEntity::class], version = 1, exportSchema = false)
abstract class BingoDatabase : RoomDatabase() {
  abstract fun gameStateDao(): GameStateDao

  companion object {
    @Volatile
    private var INSTANCE: BingoDatabase? = null

    fun getInstance(context: Context): BingoDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          BingoDatabase::class.java,
          "zemen_bingo.db",
        ).build().also { INSTANCE = it }
      }
  }
}

/** Repository abstracting Room persistence for all offline game state and undo/redo history. */
class BingoRepository(private val dao: GameStateDao) {
  val stateFlow: Flow<GameStateEntity?> = dao.observeState()

  suspend fun loadOnce(): GameStateEntity? = dao.getState()

  suspend fun persist(state: GameStateEntity) {
    dao.saveState(state.copy(id = 1, updatedAt = System.currentTimeMillis()))
  }

  companion object {
    fun parseIntCsv(csv: String): List<Int> =
      if (csv.isBlank()) emptyList()
      else csv.split(",").mapNotNull { it.trim().toIntOrNull() }

    fun toIntCsv(list: List<Int>): String = list.joinToString(",")

    fun parseStringCsv(csv: String): Set<String> =
      if (csv.isBlank()) emptySet()
      else csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    fun encodeSnapshots(stack: List<GameSnapshot>): String {
      val arr = JSONArray()
      stack.forEach { snap ->
        val obj = JSONObject()
        obj.put("cards", JSONArray(snap.activeCardIds))
        obj.put("balls", JSONArray(snap.calledBalls))
        arr.put(obj)
      }
      return arr.toString()
    }

    fun decodeSnapshots(json: String): List<GameSnapshot> {
      if (json.isBlank()) return emptyList()
      return try {
        val arr = JSONArray(json)
        buildList {
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val cardsArr = obj.optJSONArray("cards") ?: JSONArray()
            val ballsArr = obj.optJSONArray("balls") ?: JSONArray()
            val cards = List(cardsArr.length()) { cardsArr.optInt(it) }
            val balls = List(ballsArr.length()) { ballsArr.optInt(it) }
            add(GameSnapshot(activeCardIds = cards, calledBalls = balls))
          }
        }
      } catch (_: Exception) {
        emptyList()
      }
    }
  }
}
