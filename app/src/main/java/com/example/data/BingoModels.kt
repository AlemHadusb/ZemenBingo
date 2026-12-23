package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BingoBlue
import com.example.ui.theme.BingoGreen
import com.example.ui.theme.BingoOrange
import com.example.ui.theme.BingoPurple
import com.example.ui.theme.BingoRed
import com.example.ui.theme.MarkBrightRed
import com.example.ui.theme.MarkDarkRed

/** The 5 classic 75-ball Bingo columns with exact brand colors and number ranges. */
enum class BingoColumn(
  val letter: Char,
  val range: IntRange,
  val color: Color,
  val modalTitle: String,
) {
  B('B', 1..15, BingoBlue, "B numbers 1–15"),
  I('I', 16..30, BingoOrange, "I numbers 16–30"),
  N('N', 31..45, BingoPurple, "N numbers 31–45"),
  G('G', 46..60, BingoGreen, "G numbers 46–60"),
  O('O', 61..75, BingoRed, "O numbers 61–75");

  companion object {
    fun forNumber(number: Int): BingoColumn =
      entries.firstOrNull { number in it.range } ?: B
  }
}

/** 6 selectable mark color swatches in the Game Menu drawer. */
enum class MarkColorOption(
  val id: String,
  val label: String,
  val color: Color,
) {
  DARK_RED("dark_red", "Dark Red", MarkDarkRed),
  GREEN("green", "Green", BingoGreen),
  BLUE("blue", "Blue", BingoBlue),
  ORANGE("orange", "Orange", BingoOrange),
  PURPLE("purple", "Purple", BingoPurple),
  BRIGHT_RED("bright_red", "Bright Red", MarkBrightRed);

  companion object {
    fun fromId(id: String): MarkColorOption =
      entries.firstOrNull { it.id == id } ?: GREEN
  }
}

/**
 * Single Bingo cartela card.
 * [grid] is a 5x5 row-major matrix where cell (2, 2) == 0 represents the Free space ("F").
 */
data class CartelaCard(
  val id: Int,
  val grid: List<List<Int>>,
) {
  fun displayedNumber(row: Int, col: Int, offset: Int): Int {
    val raw = grid[row][col]
    if (raw == 0 || (row == 2 && col == 2)) return 0
    return if (offset == 0) raw else ((raw + offset - 1).mod(75)) + 1
  }
}

/** Grid coordinate (0..4, 0..4). */
data class GridCell(val row: Int, val col: Int)

/** Accordion groups for Tigrinya pattern sorting rules. */
enum class PatternGroup(val title: String) {
  LINES("መስመራት (Lines - L)"),
  T_SHAPES("T ቅርጺ / ናብ ኩሉ ጎድኒ (T)"),
  PLUS_SHAPES("ፕላስ + (+)"),
  SQUARES("ስኩዌር 2×2 (Sq)"),
  RECTANGLES("ሬክታንግላት 2×3 / 3×2 (Rec)"),
  HORIZONTAL("ዝደቀሱ (Horizontal - H)"),
  VERTICAL("ደው ዝበለ (Vertical - V)"),
  LETTERS("ቅርጺ ፊደላት Z, Y, H, L, U (ABC)"),
  SPECIAL("ልዩ ቅርጽታት (Special)"),
}

/** All winning/sorting pattern rules matching the Tigrinya Bingo specification. */
enum class PatternRule(
  val code: String,
  val label: String,
  val shortBadge: String,
  val group: PatternGroup,
) {
  // Lines (L)
  ANY_LINE("Any", "ዝኾነ መስመር / ኩሉ መስመራት", "L", PatternGroup.LINES),
  LINE_TOUCH_F("F+", "F ዝትንክፉ መስመራት", "F+", PatternGroup.LINES),
  LINE_NO_F("F-", "F ዘይትንክፉ መስመራት", "F-", PatternGroup.LINES),
  DIAGONAL("DL", "ዲያጎናል መስመራት", "DL", PatternGroup.LINES),
  THREE_PARALLEL("3P", "3 ፓራለል መስመራት", "3P", PatternGroup.LINES),
  TWO_V_TWO_H("2V2H", "2 ደው ዝበለ + 2 ዝደቀሱ", "2V2H", PatternGroup.LINES),
  THREE_V_THREE_H("3V3H", "3 ደው ዝበለ + 3 ዝደቀሱ", "3V3H", PatternGroup.LINES),

  // T shapes
  T5("T5", "ዓቢ T 5×5", "T5", PatternGroup.T_SHAPES),
  T3("T3", "ዝኾነ T 3×3", "T3", PatternGroup.T_SHAPES),
  T3_F_PLUS("TF+", "T 3×3 F ዝትንክፍ", "TF+", PatternGroup.T_SHAPES),
  T3_F_MINUS("TF-", "T 3×3 F ዘይትንክፍ", "TF-", PatternGroup.T_SHAPES),

  // Plus +
  PLUS5("+5", "ዓቢ + 5×5", "+5", PatternGroup.PLUS_SHAPES),
  PLUS3("+3", "ዝኾነ + 3×3", "+3", PatternGroup.PLUS_SHAPES),
  PLUS3_F_PLUS("+F+", "+ 3×3 F ዝትንክፍ", "+F+", PatternGroup.PLUS_SHAPES),
  PLUS3_F_MINUS("+F-", "+ 3×3 F ዘይትንክፍ", "+F-", PatternGroup.PLUS_SHAPES),

  // Square 2x2
  SQ("Sq", "ዝኾነ ስኩዌር 2×2", "Sq 2×2", PatternGroup.SQUARES),
  SQ_F_PLUS("SqF+", "F ዝትንክፍ ስኩዌር", "SqF+", PatternGroup.SQUARES),
  SQ_F_MINUS("SqF-", "F ዘይትንክፍ ስኩዌር", "SqF-", PatternGroup.SQUARES),

  // Rectangle 2x3 / 3x2
  REC("Rec", "ዝኾነ ሬክታንግል 2×3 / 3×2", "Rec", PatternGroup.RECTANGLES),
  REC_F_PLUS("RecF+", "F ዝትንክፍ ሬክታንግላት", "RecF+", PatternGroup.RECTANGLES),
  REC_F_MINUS("RecF-", "F ዘይትንክፍ ሬክታንግላት", "RecF-", PatternGroup.RECTANGLES),

  // Horizontal
  H_ANY("HAny", "ዝኾነ ዝደቀሱ", "H", PatternGroup.HORIZONTAL),
  H_F_PLUS("HF+", "F ዝትንክፍ ዝደቀሱ", "HF+", PatternGroup.HORIZONTAL),
  H_F_MINUS("HF-", "F ዘይትንክፍ ዝደቀሱ", "HF-", PatternGroup.HORIZONTAL),

  // Vertical
  V_ANY("VAny", "ዝኾነ ደው ዝበለ", "V", PatternGroup.VERTICAL),
  V_F_PLUS("VF+", "F ዝትንክፍ ደው ዝበለ", "VF+", PatternGroup.VERTICAL),
  V_F_MINUS("VF-", "F ዘይትንክፍ ደው ዝበለ", "VF-", PatternGroup.VERTICAL),

  // Letters Z, Y, H, L, U
  LETTER_Z("Z", "ፊደል Z", "Z", PatternGroup.LETTERS),
  LETTER_Y("Y", "ፊደል Y", "Y", PatternGroup.LETTERS),
  LETTER_H("H", "ፊደል H", "H", PatternGroup.LETTERS),
  LETTER_L("L", "ፊደል L", "L", PatternGroup.LETTERS),
  LETTER_U("U", "ፊደል U", "U", PatternGroup.LETTERS),

  // Special
  HALF_HOUSE("HH", "ፍርቂ ገዛ", "HH", PatternGroup.SPECIAL),
  X_3X3("X", "ብ ብዝሒ X (3×3)", "X 3×3", PatternGroup.SPECIAL),
  FOUR_CORNERS("Crn", "ብ 4 ኮርናዕ", "Crn", PatternGroup.SPECIAL),
  MOST_MARKED("M", "ብ ብዝሒ ዝተጸወዐ", "M", PatternGroup.SPECIAL);

  companion object {
    fun fromCode(code: String): PatternRule? = entries.firstOrNull { it.code == code }
  }
}

/** Evaluated result for a single cartela given the called balls and active rules. */
data class EvaluatedCard(
  val card: CartelaCard,
  val markedCount: Int,
  val lineCount: Int,
  val matchedPatternCount: Int,
  val matchesActiveRule: Boolean,
  val matchedActiveRuleCount: Int,
  val isWinning: Boolean,
  val winningCells: Set<GridCell>,
  val winningBadges: List<String>,
  val bestProgressRatio: Float,
)

/** Undo/Redo snapshot of mutable game state. */
data class GameSnapshot(
  val activeCardIds: List<Int>,
  val calledBalls: List<Int>,
)

/** Full UI state exposed by BingoViewModel. */
data class GameUiState(
  val isLoaded: Boolean = false,
  val totalAvailableCards: Int = 0,
  val activeCards: List<EvaluatedCard> = emptyList(),
  val calledBalls: List<Int> = emptyList(),
  val markColor: MarkColorOption = MarkColorOption.GREEN,
  val selectedRules: Set<PatternRule> = emptySet(),
  val numberOffset: Int = 0,
  val isDarkMode: Boolean = false,
  val canUndo: Boolean = false,
  val canRedo: Boolean = false,
  val activePickerColumn: BingoColumn? = null,
  val showAddModal: Boolean = false,
  val showQrModal: Boolean = false,
  val showDeleteAllConfirm: Boolean = false,
  val message: String? = null,
)
