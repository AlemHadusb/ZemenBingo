package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BingoColumn
import com.example.data.CartelaCatalog
import com.example.data.GameSnapshot
import com.example.data.GameUiState
import com.example.data.MarkColorOption
import com.example.data.PatternRule
import com.example.data.local.BingoRepository
import com.example.data.local.GameStateEntity
import com.example.domain.BingoPatternEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BingoViewModel(
  private val repository: BingoRepository,
  private val cartelaCatalog: CartelaCatalog,
) : ViewModel() {

  private var activeCardIds: List<Int> = emptyList()
  private var calledBalls: List<Int> = emptyList()
  private var markColor: MarkColorOption = MarkColorOption.GREEN
  private var selectedRules: Set<PatternRule> = emptySet()
  private var numberOffset: Int = 0
  private var isDarkMode: Boolean = false
  private var undoStack: MutableList<GameSnapshot> = mutableListOf()
  private var redoStack: MutableList<GameSnapshot> = mutableListOf()

  private val _uiState = MutableStateFlow(
    GameUiState(totalAvailableCards = cartelaCatalog.size)
  )
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      val saved = repository.loadOnce()
      if (saved != null) {
        activeCardIds = BingoRepository.parseIntCsv(saved.activeCardIdsCsv)
          .filter { it in cartelaCatalog }
        calledBalls = BingoRepository.parseIntCsv(saved.calledBallsCsv)
          .filter { it in 1..75 }
        markColor = MarkColorOption.fromId(saved.markColorId)
        selectedRules = BingoRepository.parseStringCsv(saved.selectedRulesCsv)
          .mapNotNull { PatternRule.fromCode(it) }
          .toSet()
        numberOffset = saved.numberOffset
        isDarkMode = saved.isDarkMode
        undoStack = BingoRepository.decodeSnapshots(saved.undoStackJson).toMutableList()
        redoStack = BingoRepository.decodeSnapshots(saved.redoStackJson).toMutableList()
      }
      publishState(isLoaded = true)
    }
  }

  private fun currentSnapshot(): GameSnapshot =
    GameSnapshot(activeCardIds = activeCardIds.toList(), calledBalls = calledBalls.toList())

  private fun pushUndo() {
    undoStack.add(currentSnapshot())
    if (undoStack.size > MAX_HISTORY) {
      undoStack.removeAt(0)
    }
    redoStack.clear()
  }

  private fun publishState(
    isLoaded: Boolean = true,
    message: String? = null,
    persist: Boolean = true,
  ) {
    val activeCards = activeCardIds.mapNotNull { cartelaCatalog[it] }
    val evaluated = BingoPatternEngine.evaluateAndSort(
      cards = activeCards,
      calledBalls = calledBalls.toSet(),
      selectedRules = selectedRules,
      numberOffset = numberOffset,
    )
    _uiState.update { current ->
      current.copy(
        isLoaded = isLoaded,
        totalAvailableCards = cartelaCatalog.size,
        activeCards = evaluated,
        calledBalls = calledBalls.toList(),
        markColor = markColor,
        selectedRules = selectedRules.toSet(),
        numberOffset = numberOffset,
        isDarkMode = isDarkMode,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
        message = message ?: current.message,
      )
    }
    if (persist) {
      val snapshot = GameStateEntity(
        id = 1,
        activeCardIdsCsv = BingoRepository.toIntCsv(activeCardIds),
        calledBallsCsv = BingoRepository.toIntCsv(calledBalls),
        markColorId = markColor.id,
        selectedRulesCsv = selectedRules.joinToString(",") { it.code },
        numberOffset = numberOffset,
        isDarkMode = isDarkMode,
        undoStackJson = BingoRepository.encodeSnapshots(undoStack),
        redoStackJson = BingoRepository.encodeSnapshots(redoStack),
      )
      viewModelScope.launch { repository.persist(snapshot) }
    }
  }

  fun toggleBall(number: Int) {
    if (number !in 1..75) return
    pushUndo()
    calledBalls = if (number in calledBalls) {
      calledBalls.filter { it != number }
    } else {
      calledBalls + number
    }
    publishState()
  }

  fun undo() {
    if (undoStack.isEmpty()) return
    redoStack.add(currentSnapshot())
    val previous = undoStack.removeAt(undoStack.lastIndex)
    activeCardIds = previous.activeCardIds.filter { it in cartelaCatalog }
    calledBalls = previous.calledBalls.filter { it in 1..75 }
    publishState()
  }

  fun redo() {
    if (redoStack.isEmpty()) return
    undoStack.add(currentSnapshot())
    val next = redoStack.removeAt(redoStack.lastIndex)
    activeCardIds = next.activeCardIds.filter { it in cartelaCatalog }
    calledBalls = next.calledBalls.filter { it in 1..75 }
    publishState()
  }

  fun addSingleCard(cardNumber: Int): Boolean {
    if (cardNumber !in cartelaCatalog) {
      _uiState.update { it.copy(message = "Card #$cardNumber not found (1–${cartelaCatalog.size})") }
      return false
    }
    if (cardNumber in activeCardIds) {
      _uiState.update { it.copy(message = "Card #$cardNumber is already added", showAddModal = false) }
      return true
    }
    pushUndo()
    activeCardIds = activeCardIds + cardNumber
    _uiState.update { it.copy(showAddModal = false) }
    publishState(message = "Added card #$cardNumber")
    return true
  }

  fun addMultipleCards(from: Int, to: Int): Boolean {
    val start = minOf(from, to)
    val end = maxOf(from, to)
    val existingSet = activeCardIds.toHashSet()
    val rangeIds = (start..end)
      .asSequence()
      .filter { it in cartelaCatalog && it !in existingSet }
      .take(MAX_BATCH_ADD + 1)
      .toList()
    if (rangeIds.isEmpty()) {
      val existsAny = (start..end).any { it in cartelaCatalog }
      val msg = if (existsAny) {
        "All cards in $start–$end are already added"
      } else {
        "No cards found in $start–$end (${cartelaCatalog.minId}–${cartelaCatalog.maxId})"
      }
      _uiState.update { it.copy(message = msg) }
      return existsAny
    }
    if (rangeIds.size > MAX_BATCH_ADD) {
      _uiState.update { it.copy(message = "Please add up to $MAX_BATCH_ADD cards at a time") }
      return false
    }
    pushUndo()
    activeCardIds = activeCardIds + rangeIds
    _uiState.update { it.copy(showAddModal = false) }
    publishState(message = "Added ${rangeIds.size} card(s)")
    return true
  }

  fun removeCard(cardId: Int) {
    if (cardId !in activeCardIds) return
    pushUndo()
    activeCardIds = activeCardIds.filter { it != cardId }
    publishState(message = "Removed card #$cardId")
  }

  fun clearAllMarks() {
    if (calledBalls.isEmpty()) return
    pushUndo()
    calledBalls = emptyList()
    publishState(message = "All marks cleared")
  }

  fun deleteAllCardsAndReset() {
    pushUndo()
    activeCardIds = emptyList()
    calledBalls = emptyList()
    _uiState.update { it.copy(showDeleteAllConfirm = false) }
    publishState(message = "All cards deleted and game reset")
  }

  fun setMarkColor(option: MarkColorOption) {
    markColor = option
    publishState()
  }

  fun toggleRule(rule: PatternRule) {
    selectedRules = if (rule in selectedRules) {
      selectedRules - rule
    } else {
      selectedRules + rule
    }
    publishState()
  }

  fun clearSelectedRules() {
    if (selectedRules.isEmpty()) return
    selectedRules = emptySet()
    publishState(message = "Selected rules cleared")
  }

  fun adjustOffset(delta: Int) {
    numberOffset = (numberOffset + delta).coerceIn(-74, 74)
    publishState()
  }

  fun resetOffset() {
    if (numberOffset == 0) return
    numberOffset = 0
    publishState()
  }

  fun toggleDarkMode() {
    isDarkMode = !isDarkMode
    publishState()
  }

  fun openPicker(column: BingoColumn?) {
    _uiState.update { it.copy(activePickerColumn = column) }
  }

  fun setShowAddModal(show: Boolean) {
    _uiState.update { it.copy(showAddModal = show) }
  }

  fun setShowQrModal(show: Boolean) {
    _uiState.update { it.copy(showQrModal = show) }
  }

  fun setShowDeleteAllConfirm(show: Boolean) {
    _uiState.update { it.copy(showDeleteAllConfirm = show) }
  }

  fun clearMessage() {
    _uiState.update { it.copy(message = null) }
  }

  companion object {
    private const val MAX_HISTORY = 100
    private const val MAX_BATCH_ADD = 500

    fun factory(
      repository: BingoRepository,
      cartelaCatalog: CartelaCatalog,
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return BingoViewModel(repository, cartelaCatalog) as T
      }
    }
  }
}
