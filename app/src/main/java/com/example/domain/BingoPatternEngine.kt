package com.example.domain

import com.example.data.CartelaCard
import com.example.data.EvaluatedCard
import com.example.data.GridCell
import com.example.data.PatternRule

/**
 * Exact pattern detection & auto-sorting engine for all 36 Zemen Bingo Tigrinya rules.
 *
 * Center cell (2, 2) is always pre-marked ("F").
 */
object BingoPatternEngine {

  private val CENTER = GridCell(2, 2)

  private val ALL_ROWS: List<Set<GridCell>> =
    (0..4).map { r -> (0..4).map { c -> GridCell(r, c) }.toSet() }

  private val ALL_COLS: List<Set<GridCell>> =
    (0..4).map { c -> (0..4).map { r -> GridCell(r, c) }.toSet() }

  private val DIAG_MAIN: Set<GridCell> = (0..4).map { GridCell(it, it) }.toSet()
  private val DIAG_ANTI: Set<GridCell> = (0..4).map { GridCell(it, 4 - it) }.toSet()
  private val ALL_DIAGS: List<Set<GridCell>> = listOf(DIAG_MAIN, DIAG_ANTI)
  private val ALL_LINES: List<Set<GridCell>> = ALL_ROWS + ALL_COLS + ALL_DIAGS

  // 5x5 T shapes (4 rotations)
  private val T5_PATTERNS: List<Set<GridCell>> = listOf(
    (ALL_ROWS[0] + ALL_COLS[2]), // Upright T
    (ALL_ROWS[4] + ALL_COLS[2]), // Inverted T
    (ALL_COLS[0] + ALL_ROWS[2]), // Left-base T
    (ALL_COLS[4] + ALL_ROWS[2]), // Right-base T
  )

  // All 3x3 T shapes (4 rotations x 9 windows)
  private val T3_PATTERNS: List<Set<GridCell>> = buildList {
    for (r in 0..2) {
      for (c in 0..2) {
        add(setOf(GridCell(r, c), GridCell(r, c + 1), GridCell(r, c + 2), GridCell(r + 1, c + 1), GridCell(r + 2, c + 1)))
        add(setOf(GridCell(r + 2, c), GridCell(r + 2, c + 1), GridCell(r + 2, c + 2), GridCell(r + 1, c + 1), GridCell(r, c + 1)))
        add(setOf(GridCell(r, c), GridCell(r + 1, c), GridCell(r + 2, c), GridCell(r + 1, c + 1), GridCell(r + 1, c + 2)))
        add(setOf(GridCell(r, c + 2), GridCell(r + 1, c + 2), GridCell(r + 2, c + 2), GridCell(r + 1, c + 1), GridCell(r + 1, c)))
      }
    }
  }

  // Big Plus 5x5
  private val PLUS5_PATTERN: Set<GridCell> = ALL_ROWS[2] + ALL_COLS[2]

  // All 3x3 Plus shapes (9 windows)
  private val PLUS3_PATTERNS: List<Set<GridCell>> = buildList {
    for (r in 0..2) {
      for (c in 0..2) {
        add(
          setOf(
            GridCell(r, c + 1),
            GridCell(r + 1, c), GridCell(r + 1, c + 1), GridCell(r + 1, c + 2),
            GridCell(r + 2, c + 1),
          )
        )
      }
    }
  }

  // All 2x2 Squares (16 windows)
  private val SQ2_PATTERNS: List<Set<GridCell>> = buildList {
    for (r in 0..3) {
      for (c in 0..3) {
        add(setOf(GridCell(r, c), GridCell(r, c + 1), GridCell(r + 1, c), GridCell(r + 1, c + 1)))
      }
    }
  }

  // All 2x3 and 3x2 Rectangles (24 windows)
  private val REC_PATTERNS: List<Set<GridCell>> = buildList {
    // 2 rows x 3 cols
    for (r in 0..3) {
      for (c in 0..2) {
        add(
          buildSet {
            for (dr in 0..1) for (dc in 0..2) add(GridCell(r + dr, c + dc))
          }
        )
      }
    }
    // 3 rows x 2 cols
    for (r in 0..2) {
      for (c in 0..3) {
        add(
          buildSet {
            for (dr in 0..2) for (dc in 0..1) add(GridCell(r + dr, c + dc))
          }
        )
      }
    }
  }

  // All 3x3 X shapes (9 windows)
  private val X3_PATTERNS: List<Set<GridCell>> = buildList {
    for (r in 0..2) {
      for (c in 0..2) {
        add(
          setOf(
            GridCell(r, c), GridCell(r, c + 2),
            GridCell(r + 1, c + 1),
            GridCell(r + 2, c), GridCell(r + 2, c + 2),
          )
        )
      }
    }
  }

  // Letter patterns
  private val LETTER_Z: Set<GridCell> = ALL_ROWS[0] + DIAG_ANTI + ALL_ROWS[4]
  private val LETTER_Y: Set<GridCell> = setOf(
    GridCell(0, 0), GridCell(0, 4),
    GridCell(1, 1), GridCell(1, 3),
    GridCell(2, 2), GridCell(3, 2), GridCell(4, 2),
  )
  private val LETTER_H: Set<GridCell> = ALL_COLS[0] + ALL_COLS[4] + ALL_ROWS[2]
  private val LETTER_L: Set<GridCell> = ALL_COLS[0] + ALL_ROWS[4]
  private val LETTER_U: Set<GridCell> = ALL_COLS[0] + ALL_COLS[4] + ALL_ROWS[4]

  // Half House: top 3 rows, bottom 3 rows, left 3 cols, or right 3 cols
  private val HALF_HOUSE_PATTERNS: List<Set<GridCell>> = listOf(
    ALL_ROWS[0] + ALL_ROWS[1] + ALL_ROWS[2],
    ALL_ROWS[2] + ALL_ROWS[3] + ALL_ROWS[4],
    ALL_COLS[0] + ALL_COLS[1] + ALL_COLS[2],
    ALL_COLS[2] + ALL_COLS[3] + ALL_COLS[4],
  )

  private val FOUR_CORNERS: Set<GridCell> = setOf(
    GridCell(0, 0), GridCell(0, 4), GridCell(4, 0), GridCell(4, 4),
  )

  fun evaluateAndSort(
    cards: List<CartelaCard>,
    calledBalls: Set<Int>,
    selectedRules: Set<PatternRule>,
    numberOffset: Int,
  ): List<EvaluatedCard> {
    val evaluated = cards.map { card ->
      evaluateCard(card, calledBalls, selectedRules, numberOffset)
    }
    val sortByMostMarked = PatternRule.MOST_MARKED in selectedRules
    return evaluated.sortedWith(
      compareByDescending<EvaluatedCard> { it.matchesActiveRule }
        .thenByDescending { it.matchedActiveRuleCount }
        .thenByDescending { it.lineCount }
        .thenByDescending { if (sortByMostMarked) it.markedCount else 0 }
        .thenBy { it.card.id }
    )
  }

  fun evaluateCard(
    card: CartelaCard,
    calledBalls: Set<Int>,
    selectedRules: Set<PatternRule>,
    numberOffset: Int,
  ): EvaluatedCard {
    val marked = BooleanArray(25)
    var markedNumbers = 0
    for (r in 0..4) {
      for (c in 0..4) {
        val isFree = (r == 2 && c == 2) || card.grid[r][c] == 0
        val displayNum = card.displayedNumber(r, c, numberOffset)
        val isMarked = isFree || displayNum in calledBalls
        marked[r * 5 + c] = isMarked
        if (isMarked && !isFree) markedNumbers++
      }
    }

    fun isAllMarked(pattern: Set<GridCell>): Boolean =
      pattern.all { marked[it.row * 5 + it.col] }

    fun patternProgress(pattern: Set<GridCell>): Float {
      if (pattern.isEmpty()) return 0f
      val hit = pattern.count { marked[it.row * 5 + it.col] }
      return hit.toFloat() / pattern.size.toFloat()
    }

    val standardLinePatterns = ALL_LINES.filter { isAllMarked(it) }
    val hasFourCorners = isAllMarked(FOUR_CORNERS)
    // Standard line count includes rows, cols, diagonals, AND 4 corners as 1 line
    val standardLineCount = standardLinePatterns.size + if (hasFourCorners) 1 else 0
    val activePatternRules = selectedRules.filter { it != PatternRule.MOST_MARKED }

    val winningCells = linkedSetOf<GridCell>()
    val winningBadges = linkedSetOf<String>()
    var matchedActiveRuleCount = 0
    var bestProgress = 0f

    if (activePatternRules.isEmpty()) {
      bestProgress = maxOf(
        ALL_LINES.maxOfOrNull { patternProgress(it) } ?: 0f,
        patternProgress(FOUR_CORNERS),
      )
      if (standardLinePatterns.isNotEmpty()) {
        standardLinePatterns.forEach { winningCells.addAll(it) }
        winningBadges.add("L")
      }
      if (hasFourCorners) {
        winningCells.addAll(FOUR_CORNERS)
        winningBadges.add("Crn")
      }
    } else {
      for (rule in activePatternRules) {
        val matchedPatterns = findMatchesForRule(rule, ::isAllMarked)
        val ruleProgress = maxProgressForRule(rule, ::patternProgress)
        if (ruleProgress > bestProgress) bestProgress = ruleProgress
        if (matchedPatterns.isNotEmpty()) {
          matchedActiveRuleCount += matchedPatterns.size
          matchedPatterns.forEach { winningCells.addAll(it) }
          winningBadges.add(rule.shortBadge)
        }
      }
    }

    val matchesActiveRule = activePatternRules.isNotEmpty() && matchedActiveRuleCount > 0
    val isWinning = if (activePatternRules.isEmpty()) {
      standardLineCount > 0
    } else {
      matchesActiveRule
    }
    val matchedTotalCount = if (activePatternRules.isEmpty()) standardLineCount else matchedActiveRuleCount

    return EvaluatedCard(
      card = card,
      markedCount = markedNumbers,
      lineCount = standardLineCount,
      matchedPatternCount = matchedTotalCount,
      matchesActiveRule = matchesActiveRule,
      matchedActiveRuleCount = matchedActiveRuleCount,
      isWinning = isWinning,
      winningCells = winningCells,
      winningBadges = winningBadges.toList(),
      bestProgressRatio = bestProgress,
    )
  }

  private fun findMatchesForRule(
    rule: PatternRule,
    isAllMarked: (Set<GridCell>) -> Boolean,
  ): List<Set<GridCell>> = when (rule) {
    PatternRule.ANY_LINE -> buildList {
      addAll(ALL_LINES.filter(isAllMarked))
      if (isAllMarked(FOUR_CORNERS)) add(FOUR_CORNERS)
    }
    PatternRule.LINE_TOUCH_F -> ALL_LINES.filter { CENTER in it && isAllMarked(it) }
    PatternRule.LINE_NO_F -> ALL_LINES.filter { CENTER !in it && isAllMarked(it) }
    PatternRule.DIAGONAL -> ALL_DIAGS.filter(isAllMarked)
    PatternRule.THREE_PARALLEL -> {
      val rows = ALL_ROWS.filter(isAllMarked)
      val cols = ALL_COLS.filter(isAllMarked)
      buildList {
        if (rows.size >= 3) add(rows.flatten().toSet())
        if (cols.size >= 3) add(cols.flatten().toSet())
      }
    }
    PatternRule.TWO_V_TWO_H -> {
      val rows = ALL_ROWS.filter(isAllMarked)
      val cols = ALL_COLS.filter(isAllMarked)
      if (rows.size >= 2 && cols.size >= 2) listOf((rows + cols).flatten().toSet()) else emptyList()
    }
    PatternRule.THREE_V_THREE_H -> {
      val rows = ALL_ROWS.filter(isAllMarked)
      val cols = ALL_COLS.filter(isAllMarked)
      if (rows.size >= 3 && cols.size >= 3) listOf((rows + cols).flatten().toSet()) else emptyList()
    }

    PatternRule.T5 -> T5_PATTERNS.filter(isAllMarked)
    PatternRule.T3 -> T3_PATTERNS.filter(isAllMarked)
    PatternRule.T3_F_PLUS -> T3_PATTERNS.filter { CENTER in it && isAllMarked(it) }
    PatternRule.T3_F_MINUS -> T3_PATTERNS.filter { CENTER !in it && isAllMarked(it) }

    PatternRule.PLUS5 -> if (isAllMarked(PLUS5_PATTERN)) listOf(PLUS5_PATTERN) else emptyList()
    PatternRule.PLUS3 -> PLUS3_PATTERNS.filter(isAllMarked)
    PatternRule.PLUS3_F_PLUS -> PLUS3_PATTERNS.filter { CENTER in it && isAllMarked(it) }
    PatternRule.PLUS3_F_MINUS -> PLUS3_PATTERNS.filter { CENTER !in it && isAllMarked(it) }

    PatternRule.SQ -> SQ2_PATTERNS.filter(isAllMarked)
    PatternRule.SQ_F_PLUS -> SQ2_PATTERNS.filter { CENTER in it && isAllMarked(it) }
    PatternRule.SQ_F_MINUS -> SQ2_PATTERNS.filter { CENTER !in it && isAllMarked(it) }

    PatternRule.REC -> REC_PATTERNS.filter(isAllMarked)
    PatternRule.REC_F_PLUS -> REC_PATTERNS.filter { CENTER in it && isAllMarked(it) }
    PatternRule.REC_F_MINUS -> REC_PATTERNS.filter { CENTER !in it && isAllMarked(it) }

    PatternRule.H_ANY -> ALL_ROWS.filter(isAllMarked)
    PatternRule.H_F_PLUS -> ALL_ROWS.filter { CENTER in it && isAllMarked(it) }
    PatternRule.H_F_MINUS -> ALL_ROWS.filter { CENTER !in it && isAllMarked(it) }

    PatternRule.V_ANY -> ALL_COLS.filter(isAllMarked)
    PatternRule.V_F_PLUS -> ALL_COLS.filter { CENTER in it && isAllMarked(it) }
    PatternRule.V_F_MINUS -> ALL_COLS.filter { CENTER !in it && isAllMarked(it) }

    PatternRule.LETTER_Z -> if (isAllMarked(LETTER_Z)) listOf(LETTER_Z) else emptyList()
    PatternRule.LETTER_Y -> if (isAllMarked(LETTER_Y)) listOf(LETTER_Y) else emptyList()
    PatternRule.LETTER_H -> if (isAllMarked(LETTER_H)) listOf(LETTER_H) else emptyList()
    PatternRule.LETTER_L -> if (isAllMarked(LETTER_L)) listOf(LETTER_L) else emptyList()
    PatternRule.LETTER_U -> if (isAllMarked(LETTER_U)) listOf(LETTER_U) else emptyList()

    PatternRule.HALF_HOUSE -> HALF_HOUSE_PATTERNS.filter(isAllMarked)
    PatternRule.X_3X3 -> X3_PATTERNS.filter(isAllMarked)
    PatternRule.FOUR_CORNERS -> if (isAllMarked(FOUR_CORNERS)) listOf(FOUR_CORNERS) else emptyList()
    PatternRule.MOST_MARKED -> emptyList()
  }

  private fun maxProgressForRule(
    rule: PatternRule,
    progress: (Set<GridCell>) -> Float,
  ): Float = when (rule) {
    PatternRule.ANY_LINE -> ALL_LINES.maxOf(progress)
    PatternRule.LINE_TOUCH_F -> ALL_LINES.filter { CENTER in it }.maxOf(progress)
    PatternRule.LINE_NO_F -> ALL_LINES.filter { CENTER !in it }.maxOf(progress)
    PatternRule.DIAGONAL -> ALL_DIAGS.maxOf(progress)
    PatternRule.THREE_PARALLEL -> {
      val topRows = ALL_ROWS.map(progress).sortedDescending().take(3).average().toFloat()
      val topCols = ALL_COLS.map(progress).sortedDescending().take(3).average().toFloat()
      maxOf(topRows, topCols)
    }
    PatternRule.TWO_V_TWO_H -> {
      val r = ALL_ROWS.map(progress).sortedDescending().take(2).average().toFloat()
      val c = ALL_COLS.map(progress).sortedDescending().take(2).average().toFloat()
      (r + c) / 2f
    }
    PatternRule.THREE_V_THREE_H -> {
      val r = ALL_ROWS.map(progress).sortedDescending().take(3).average().toFloat()
      val c = ALL_COLS.map(progress).sortedDescending().take(3).average().toFloat()
      (r + c) / 2f
    }
    PatternRule.T5 -> T5_PATTERNS.maxOf(progress)
    PatternRule.T3 -> T3_PATTERNS.maxOf(progress)
    PatternRule.T3_F_PLUS -> T3_PATTERNS.filter { CENTER in it }.maxOf(progress)
    PatternRule.T3_F_MINUS -> T3_PATTERNS.filter { CENTER !in it }.maxOf(progress)
    PatternRule.PLUS5 -> progress(PLUS5_PATTERN)
    PatternRule.PLUS3 -> PLUS3_PATTERNS.maxOf(progress)
    PatternRule.PLUS3_F_PLUS -> PLUS3_PATTERNS.filter { CENTER in it }.maxOf(progress)
    PatternRule.PLUS3_F_MINUS -> PLUS3_PATTERNS.filter { CENTER !in it }.maxOf(progress)
    PatternRule.SQ -> SQ2_PATTERNS.maxOf(progress)
    PatternRule.SQ_F_PLUS -> SQ2_PATTERNS.filter { CENTER in it }.maxOf(progress)
    PatternRule.SQ_F_MINUS -> SQ2_PATTERNS.filter { CENTER !in it }.maxOf(progress)
    PatternRule.REC -> REC_PATTERNS.maxOf(progress)
    PatternRule.REC_F_PLUS -> REC_PATTERNS.filter { CENTER in it }.maxOf(progress)
    PatternRule.REC_F_MINUS -> REC_PATTERNS.filter { CENTER !in it }.maxOf(progress)
    PatternRule.H_ANY -> ALL_ROWS.maxOf(progress)
    PatternRule.H_F_PLUS -> ALL_ROWS.filter { CENTER in it }.maxOf(progress)
    PatternRule.H_F_MINUS -> ALL_ROWS.filter { CENTER !in it }.maxOf(progress)
    PatternRule.V_ANY -> ALL_COLS.maxOf(progress)
    PatternRule.V_F_PLUS -> ALL_COLS.filter { CENTER in it }.maxOf(progress)
    PatternRule.V_F_MINUS -> ALL_COLS.filter { CENTER !in it }.maxOf(progress)
    PatternRule.LETTER_Z -> progress(LETTER_Z)
    PatternRule.LETTER_Y -> progress(LETTER_Y)
    PatternRule.LETTER_H -> progress(LETTER_H)
    PatternRule.LETTER_L -> progress(LETTER_L)
    PatternRule.LETTER_U -> progress(LETTER_U)
    PatternRule.HALF_HOUSE -> HALF_HOUSE_PATTERNS.maxOf(progress)
    PatternRule.X_3X3 -> X3_PATTERNS.maxOf(progress)
    PatternRule.FOUR_CORNERS -> progress(FOUR_CORNERS)
    PatternRule.MOST_MARKED -> 0f
  }
}
