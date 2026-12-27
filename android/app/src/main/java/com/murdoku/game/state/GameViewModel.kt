package com.murdoku.game.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.murdoku.game.data.DifficultyStats
import com.murdoku.game.data.StatsRepository
import com.murdoku.game.engine.Difficulty
import com.murdoku.game.engine.HintResultDto
import com.murdoku.game.engine.MurdokuNative
import com.murdoku.game.engine.PlacementDto
import com.murdoku.game.engine.PuzzleDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.random.Random

enum class ToolMode(val labelFr: String) {
    PLACE("Placer"),
    NOTE("Notes"),
    CROSS("Barrer"),
    ERASE("Gomme"),
}

data class BoardSnapshot(
    val placements: Map<Int, Pair<Int, Int>>, // personId -> (row, col)
    val notes: Map<Pair<Int, Int>, Set<Int>>, // (row, col) -> set of personIds
    val manualCrosses: Set<Pair<Int, Int>>,
)

data class VictoryInfo(
    val isVictory: Boolean,
    val accusedPersonId: Int,
    val actualMurdererId: Int,
    val elapsedSeconds: Int,
    val hintsUsed: Int,
    val gridComplete: Boolean,
)

data class GameUiState(
    val isOnGameScreen: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val engineVersion: String = "",
    val selectedHomeDifficulty: Difficulty = Difficulty.EASY,
    val statsByDifficulty: Map<Difficulty, DifficultyStats> = emptyMap(),
    val puzzle: PuzzleDto? = null,
    val puzzleJson: String = "",
    val selectedPersonId: Int = 0,
    val toolMode: ToolMode = ToolMode.PLACE,
    val autoCrossEnabled: Boolean = true,
    val placements: Map<Int, Pair<Int, Int>> = emptyMap(),
    val notes: Map<Pair<Int, Int>, Set<Int>> = emptyMap(),
    val manualCrosses: Set<Pair<Int, Int>> = emptySet(),
    val checkedClueIds: Set<Int> = emptySet(),
    val undoStack: List<BoardSnapshot> = emptyList(),
    val elapsedSeconds: Int = 0,
    val hintsUsed: Int = 0,
    val activeHint: HintResultDto? = null,
    val conflictCells: Set<Pair<Int, Int>> = emptySet(),
    val conflictMessages: List<String> = emptyList(),
    val victoryInfo: VictoryInfo? = null,
    val isDailyCase: Boolean = false,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepo = StatsRepository(application)
    private var timerJob: Job? = null

    private val _uiState = MutableStateFlow(
        GameUiState(
            engineVersion = MurdokuNative.safeEngineVersion(),
            statsByDifficulty = statsRepo.getAllStats(),
            autoCrossEnabled = statsRepo.getAutoCross(),
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    fun selectHomeDifficulty(difficulty: Difficulty) {
        _uiState.update { it.copy(selectedHomeDifficulty = difficulty) }
    }

    fun startNewGame(difficulty: Difficulty, seed: Long? = null, isDaily: Boolean = false) {
        val chosenSeed = seed ?: Random.nextLong(100_000L, 9_999_999L)
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                isOnGameScreen = true,
                isLoading = true,
                errorMessage = null,
                isDailyCase = isDaily,
                victoryInfo = null,
                activeHint = null,
                conflictCells = emptySet(),
                conflictMessages = emptyList(),
                checkedClueIds = emptySet(),
                undoStack = emptyList(),
                placements = emptyMap(),
                notes = emptyMap(),
                manualCrosses = emptySet(),
                elapsedSeconds = 0,
                hintsUsed = 0,
                toolMode = ToolMode.PLACE,
            )
        }

        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                runCatching { MurdokuNative.loadPuzzle(difficulty, chosenSeed) }
            }
            result.onSuccess { (puzzle, rawJson) ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        puzzle = puzzle,
                        puzzleJson = rawJson,
                        selectedPersonId = 0,
                    )
                }
                startTimer()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Impossible de générer l'enquête.",
                    )
                }
            }
        }
    }

    fun startDailyCase(difficulty: Difficulty) {
        val today = LocalDate.now()
        val seed = (today.year * 10_000L + today.monthValue * 100L + today.dayOfMonth) * 10L +
            difficulty.code
        startNewGame(difficulty, seed = seed, isDaily = true)
    }

    fun returnHome() {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                isOnGameScreen = false,
                victoryInfo = null,
                activeHint = null,
                statsByDifficulty = statsRepo.getAllStats(),
            )
        }
    }

    fun selectPerson(personId: Int) {
        _uiState.update {
            it.copy(
                selectedPersonId = personId,
                toolMode = if (it.toolMode == ToolMode.CROSS || it.toolMode == ToolMode.ERASE) {
                    ToolMode.PLACE
                } else {
                    it.toolMode
                },
            )
        }
    }

    fun setToolMode(mode: ToolMode) {
        _uiState.update { it.copy(toolMode = mode) }
    }

    fun toggleAutoCross() {
        val next = !_uiState.value.autoCrossEnabled
        statsRepo.setAutoCross(next)
        _uiState.update { it.copy(autoCrossEnabled = next) }
    }

    fun toggleClueChecked(clueId: Int) {
        _uiState.update { state ->
            val next = if (clueId in state.checkedClueIds) {
                state.checkedClueIds - clueId
            } else {
                state.checkedClueIds + clueId
            }
            state.copy(checkedClueIds = next)
        }
    }

    fun onCellTap(row: Int, col: Int) {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        if (state.victoryInfo?.isVictory == true) return
        val cell = puzzle.cellAt(row, col)
        if (cell.furniture.isBlocking) return

        val coord = row to col
        val snapshot = BoardSnapshot(state.placements, state.notes, state.manualCrosses)

        when (state.toolMode) {
            ToolMode.PLACE -> {
                val selected = state.selectedPersonId
                val existingOccupant = state.placements.entries.firstOrNull { it.value == coord }?.key
                val nextPlacements = state.placements.toMutableMap()
                val nextNotes = state.notes.toMutableMap()
                val nextCrosses = state.manualCrosses.toMutableSet()

                if (existingOccupant == selected) {
                    // Tapping same person toggles removal
                    nextPlacements.remove(selected)
                } else {
                    if (existingOccupant != null) {
                        nextPlacements.remove(existingOccupant)
                    }
                    nextPlacements[selected] = coord
                    nextNotes.remove(coord)
                    nextCrosses.remove(coord)
                }

                // Auto-advance selection to next unplaced person
                val nextSelected = if (nextPlacements.containsKey(selected)) {
                    puzzle.people.firstOrNull { !nextPlacements.containsKey(it.id) }?.id ?: selected
                } else {
                    selected
                }

                applyBoardUpdate(
                    state = state,
                    snapshot = snapshot,
                    placements = nextPlacements,
                    notes = nextNotes,
                    crosses = nextCrosses,
                    nextSelected = nextSelected,
                )
            }

            ToolMode.NOTE -> {
                if (state.placements.values.any { it == coord }) return
                val selected = state.selectedPersonId
                val nextNotes = state.notes.toMutableMap()
                val current = nextNotes[coord]?.toMutableSet() ?: mutableSetOf()
                if (!current.add(selected)) {
                    current.remove(selected)
                }
                if (current.isEmpty()) nextNotes.remove(coord) else nextNotes[coord] = current

                applyBoardUpdate(
                    state = state,
                    snapshot = snapshot,
                    placements = state.placements,
                    notes = nextNotes,
                    crosses = state.manualCrosses,
                )
            }

            ToolMode.CROSS -> {
                if (state.placements.values.any { it == coord }) return
                val nextCrosses = state.manualCrosses.toMutableSet()
                if (!nextCrosses.add(coord)) nextCrosses.remove(coord)
                val nextNotes = state.notes.toMutableMap()
                if (coord in nextCrosses) nextNotes.remove(coord)

                applyBoardUpdate(
                    state = state,
                    snapshot = snapshot,
                    placements = state.placements,
                    notes = nextNotes,
                    crosses = nextCrosses,
                )
            }

            ToolMode.ERASE -> {
                val occupant = state.placements.entries.firstOrNull { it.value == coord }?.key
                val nextPlacements = state.placements.toMutableMap()
                val nextNotes = state.notes.toMutableMap()
                val nextCrosses = state.manualCrosses.toMutableSet()
                var changed = false
                if (occupant != null) {
                    nextPlacements.remove(occupant)
                    changed = true
                }
                if (nextNotes.remove(coord) != null) changed = true
                if (nextCrosses.remove(coord)) changed = true
                if (!changed) return

                applyBoardUpdate(
                    state = state,
                    snapshot = snapshot,
                    placements = nextPlacements,
                    notes = nextNotes,
                    crosses = nextCrosses,
                )
            }
        }
    }

    fun onCellLongPress(row: Int, col: Int) {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        if (state.victoryInfo?.isVictory == true) return
        if (puzzle.cellAt(row, col).furniture.isBlocking) return

        val coord = row to col
        val snapshot = BoardSnapshot(state.placements, state.notes, state.manualCrosses)
        val occupant = state.placements.entries.firstOrNull { it.value == coord }?.key
        if (occupant != null) {
            val nextPlacements = state.placements.toMutableMap().apply { remove(occupant) }
            applyBoardUpdate(state, snapshot, nextPlacements, state.notes, state.manualCrosses)
            return
        }
        val nextCrosses = state.manualCrosses.toMutableSet()
        if (!nextCrosses.add(coord)) nextCrosses.remove(coord)
        val nextNotes = state.notes.toMutableMap()
        if (coord in nextCrosses) nextNotes.remove(coord)
        applyBoardUpdate(state, snapshot, state.placements, nextNotes, nextCrosses)
    }

    fun undo() {
        val state = _uiState.value
        val prev = state.undoStack.lastOrNull() ?: return
        val (conflicts, messages) = computeConflicts(state.puzzle, prev.placements)
        _uiState.update {
            it.copy(
                placements = prev.placements,
                notes = prev.notes,
                manualCrosses = prev.manualCrosses,
                undoStack = it.undoStack.dropLast(1),
                conflictCells = conflicts,
                conflictMessages = messages,
                activeHint = null,
            )
        }
    }

    fun resetBoard() {
        val state = _uiState.value
        if (state.placements.isEmpty() && state.notes.isEmpty() && state.manualCrosses.isEmpty()) return
        val snapshot = BoardSnapshot(state.placements, state.notes, state.manualCrosses)
        _uiState.update {
            it.copy(
                placements = emptyMap(),
                notes = emptyMap(),
                manualCrosses = emptySet(),
                undoStack = it.undoStack + snapshot,
                conflictCells = emptySet(),
                conflictMessages = emptyList(),
                activeHint = null,
            )
        }
    }

    fun requestHint() {
        val state = _uiState.value
        val puzzleJson = state.puzzleJson
        if (puzzleJson.isBlank()) return

        val plList = state.placements.map { (pid, rc) -> PlacementDto(pid, rc.first, rc.second) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.Default) {
                runCatching { MurdokuNative.computeHint(puzzleJson, plList) }
            }
            res.onSuccess { hint ->
                _uiState.update {
                    it.copy(
                        activeHint = hint,
                        hintsUsed = it.hintsUsed + 1,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(errorMessage = err.message ?: "Impossible d'obtenir un indice.")
                }
            }
        }
    }

    fun dismissHint() {
        _uiState.update { it.copy(activeHint = null) }
    }

    fun accuseSuspect(personId: Int) {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        val plList = state.placements.map { (pid, rc) -> PlacementDto(pid, rc.first, rc.second) }

        viewModelScope.launch {
            val validation = withContext(Dispatchers.Default) {
                runCatching { MurdokuNative.validate(state.puzzleJson, plList) }.getOrNull()
            }
            val gridSolved = validation?.isSolved == true
            val isCorrectMurderer = personId == puzzle.murdererId

            if (isCorrectMurderer && gridSolved) {
                timerJob?.cancel()
                statsRepo.recordWin(puzzle.difficulty, state.elapsedSeconds)
                _uiState.update {
                    it.copy(
                        victoryInfo = VictoryInfo(
                            isVictory = true,
                            accusedPersonId = personId,
                            actualMurdererId = puzzle.murdererId,
                            elapsedSeconds = it.elapsedSeconds,
                            hintsUsed = it.hintsUsed,
                            gridComplete = true,
                        ),
                        statsByDifficulty = statsRepo.getAllStats(),
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        victoryInfo = VictoryInfo(
                            isVictory = false,
                            accusedPersonId = personId,
                            actualMurdererId = puzzle.murdererId,
                            elapsedSeconds = it.elapsedSeconds,
                            hintsUsed = it.hintsUsed,
                            gridComplete = gridSolved,
                        )
                    )
                }
            }
        }
    }

    fun dismissVictoryDialog() {
        _uiState.update { it.copy(victoryInfo = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun applyBoardUpdate(
        state: GameUiState,
        snapshot: BoardSnapshot,
        placements: Map<Int, Pair<Int, Int>>,
        notes: Map<Pair<Int, Int>, Set<Int>>,
        crosses: Set<Pair<Int, Int>>,
        nextSelected: Int = state.selectedPersonId,
    ) {
        val (conflicts, messages) = computeConflicts(state.puzzle, placements)
        _uiState.update {
            it.copy(
                placements = placements,
                notes = notes,
                manualCrosses = crosses,
                undoStack = (it.undoStack + snapshot).takeLast(80),
                selectedPersonId = nextSelected,
                conflictCells = conflicts,
                conflictMessages = messages,
                activeHint = null,
            )
        }
    }

    private fun computeConflicts(
        puzzle: PuzzleDto?,
        placements: Map<Int, Pair<Int, Int>>,
    ): Pair<Set<Pair<Int, Int>>, List<String>> {
        if (puzzle == null) return emptySet<Pair<Int, Int>>() to emptyList()
        val rowMap = mutableMapOf<Int, MutableList<Int>>()
        val colMap = mutableMapOf<Int, MutableList<Int>>()
        val conflictCells = mutableSetOf<Pair<Int, Int>>()
        val messages = mutableListOf<String>()

        placements.forEach { (pid, rc) ->
            rowMap.getOrPut(rc.first) { mutableListOf() }.add(pid)
            colMap.getOrPut(rc.second) { mutableListOf() }.add(pid)
        }

        rowMap.forEach { (row, ids) ->
            if (ids.size > 1) {
                ids.forEach { id -> placements[id]?.let { conflictCells.add(it) } }
                val names = ids.joinToString(", ") { puzzle.people[it].name }
                messages.add("Rangée ${row + 1} : $names")
            }
        }
        colMap.forEach { (col, ids) ->
            if (ids.size > 1) {
                ids.forEach { id -> placements[id]?.let { conflictCells.add(it) } }
                val names = ids.joinToString(", ") { puzzle.people[it].name }
                messages.add("Colonne ${('A' + col)} : $names")
            }
        }
        return conflictCells to messages
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}

fun formatDuration(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%02d:%02d".format(m, s)
}
