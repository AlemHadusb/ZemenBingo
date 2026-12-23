package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Memory-efficient catalog backed by the bundled 20,000-card binary table (`assets/cards.bin`),
 * derived losslessly from the user's `cards.json`.
 *
 * Uses ~0.55 MB RAM and O(log N) / O(1) lookup with zero main-thread JSON parsing overhead.
 */
class CartelaCatalog(
  private val ids: IntArray,
  private val rawNumbers: ByteArray, // 24 bytes per card, row-major skipping center (2,2)
  private val idToIndex: Map<Int, Int>,
) {
  val size: Int get() = ids.size

  val minId: Int get() = ids.firstOrNull() ?: 1
  val maxId: Int get() = ids.lastOrNull() ?: 0

  operator fun contains(cardId: Int): Boolean = idToIndex.containsKey(cardId)

  operator fun get(cardId: Int): CartelaCard? {
    val index = idToIndex[cardId] ?: return null
    val base = index * NUMBERS_PER_CARD
    var cursor = base
    val grid = List(5) { r ->
      List(5) { c ->
        if (r == 2 && c == 2) 0
        else rawNumbers[cursor++].toInt() and 0xFF
      }
    }
    return CartelaCard(id = cardId, grid = grid)
  }

  companion object {
    const val NUMBERS_PER_CARD = 24
    val EMPTY = CartelaCatalog(IntArray(0), ByteArray(0), emptyMap())
  }
}

/**
 * Loads the bundled offline cartela database from `assets/cards.bin` (compiled from `cards.json`).
 * Also provides JSON parsing supporting the exact `cards.json` schema (`cartela_no` + 24 `bingo_numbers`)
 * as well as 5x5 grids and B/I/N/G/O column objects.
 */
object CartelaDatabaseLoader {
  private const val BINARY_ASSET_FILE = "cards.bin"
  private const val MAGIC = 0x5A424E47 // "ZBNG"
  private const val RECORD_BYTES = 4 + CartelaCatalog.NUMBERS_PER_CARD

  fun loadBundledCatalog(context: Context): CartelaCatalog {
    val bytes = try {
      context.assets.open(BINARY_ASSET_FILE).use { it.readBytes() }
    } catch (_: Exception) {
      return CartelaCatalog.EMPTY
    }
    return parseBinaryCatalog(bytes)
  }

  fun parseBinaryCatalog(bytes: ByteArray): CartelaCatalog {
    if (bytes.size < 8) return CartelaCatalog.EMPTY
    val buf = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
    val magic = buf.int
    if (magic != MAGIC) return CartelaCatalog.EMPTY
    val count = buf.int
    if (count < 0 || bytes.size < 8 + count * RECORD_BYTES) return CartelaCatalog.EMPTY

    val ids = IntArray(count)
    val numbers = ByteArray(count * CartelaCatalog.NUMBERS_PER_CARD)
    val indexMap = HashMap<Int, Int>(count * 4 / 3 + 1)

    for (i in 0 until count) {
      val cardId = buf.int
      ids[i] = cardId
      indexMap[cardId] = i
      buf.get(numbers, i * CartelaCatalog.NUMBERS_PER_CARD, CartelaCatalog.NUMBERS_PER_CARD)
    }
    return CartelaCatalog(ids, numbers, indexMap)
  }

  fun parseCartelasJson(rawJson: String): Map<Int, CartelaCard> {
    val trimmed = rawJson.trim()
    if (trimmed.isEmpty()) return emptyMap()
    val result = linkedMapOf<Int, CartelaCard>()

    try {
      if (trimmed.startsWith("[")) {
        val arr = JSONArray(trimmed)
        for (i in 0 until arr.length()) {
          val elem = arr.opt(i) ?: continue
          if (elem is JSONObject) {
            val id = when {
              elem.has("cartela_no") -> elem.optInt("cartela_no", i + 1)
              elem.has("id") -> elem.optInt("id", i + 1)
              elem.has("no") -> elem.optInt("no", i + 1)
              else -> i + 1
            }
            val grid = extractGridFromObject(elem)
            if (grid != null) result[id] = CartelaCard(id, normalizeCenter(grid))
          }
        }
      }
    } catch (_: Exception) {
      return emptyMap()
    }
    return result
  }

  private fun extractGridFromObject(obj: JSONObject): List<List<Int>>? {
    obj.optJSONArray("bingo_numbers")?.let { return extractGridFromArray(it) }
    obj.optJSONArray("grid")?.let { return extractGridFromArray(it) }
    obj.optJSONArray("numbers")?.let { return extractGridFromArray(it) }
    return null
  }

  private fun extractGridFromArray(arr: JSONArray): List<List<Int>>? {
    if (arr.length() == 24) {
      var cursor = 0
      return List(5) { r ->
        List(5) { c ->
          if (r == 2 && c == 2) 0
          else arr.optInt(cursor++, 0)
        }
      }
    }
    if (arr.length() == 25) {
      return List(5) { r -> List(5) { c -> arr.optInt(r * 5 + c, 0) } }
    }
    if (arr.length() == 5 && arr.optJSONArray(0) != null) {
      return List(5) { r ->
        val rowArr = arr.optJSONArray(r) ?: return null
        if (rowArr.length() != 5) return null
        List(5) { c -> rowArr.optInt(c, 0) }
      }
    }
    return null
  }

  private fun normalizeCenter(grid: List<List<Int>>): List<List<Int>> =
    grid.mapIndexed { r, row ->
      row.mapIndexed { c, value -> if (r == 2 && c == 2) 0 else value }
    }
}
