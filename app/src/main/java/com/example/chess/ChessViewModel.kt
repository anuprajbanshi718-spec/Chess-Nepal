package com.example.chess

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ChessFeedbackEvent {
    data object Move : ChessFeedbackEvent
    data object Capture : ChessFeedbackEvent
    data object Check : ChessFeedbackEvent
    data object GameOver : ChessFeedbackEvent
}

class ChessViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ChessUiState())
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    private val _feedback = MutableStateFlow<Pair<Long, ChessFeedbackEvent>?>(null)
    val feedback: StateFlow<Pair<Long, ChessFeedbackEvent>?> = _feedback.asStateFlow()

    private data class HistoryEntry(
        val position: BoardPosition,
        val positionCounts: Map<String, Int>,
        val lastMove: ChessMove?,
        val moveRecord: MoveRecord?
    )

    private val undoStack = mutableListOf<HistoryEntry>()
    private var positionCounts: MutableMap<String, Int> = mutableMapOf()
    private var aiJob: Job? = null
    private var feedbackCounter: Long = 0L

    init {
        val initial = ChessEngine.initialPosition()
        positionCounts[initial.toPositionKey()] = 1
        _uiState.value = buildState(
            position = initial,
            mode = GameMode.VS_AI,
            aiDifficulty = AiDifficulty.MEDIUM,
            playerColor = PieceColor.WHITE,
            isBoardFlipped = false,
            lastMove = null,
            moveHistory = emptyList()
        )
    }

    fun onSquareTapped(square: Square) {
        val state = _uiState.value
        if (state.status.isGameOver || state.isAiThinking || state.pendingPromotion != null) return
        if (state.mode == GameMode.VS_AI && state.position.turn != state.playerColor) return

        val tappedPiece = state.position.pieceAt(square)
        val selected = state.selectedSquare

        if (selected != null && square in state.legalTargets) {
            val matchingMoves = ChessEngine.generateLegalMoves(state.position, selected)
                .filter { it.to == square }
            if (matchingMoves.isNotEmpty()) {
                if (matchingMoves.any { it.promotion != null }) {
                    _uiState.update {
                        it.copy(
                            pendingPromotion = PendingPromotion(
                                from = selected,
                                to = square,
                                color = state.position.turn
                            )
                        )
                    }
                } else {
                    commitMove(matchingMoves.first())
                }
                return
            }
        }

        if (selected == square) {
            _uiState.update { it.copy(selectedSquare = null, legalTargets = emptySet()) }
            return
        }

        if (tappedPiece != null && tappedPiece.color == state.position.turn) {
            val targets = ChessEngine.generateLegalMoves(state.position, square)
                .map { it.to }
                .toSet()
            _uiState.update { it.copy(selectedSquare = square, legalTargets = targets) }
        } else {
            _uiState.update { it.copy(selectedSquare = null, legalTargets = emptySet()) }
        }
    }

    fun onPromotionSelected(pieceType: PieceType) {
        val state = _uiState.value
        val pending = state.pendingPromotion ?: return
        val move = ChessEngine.generateLegalMoves(state.position, pending.from)
            .firstOrNull { it.to == pending.to && it.promotion == pieceType }
            ?: return
        _uiState.update { it.copy(pendingPromotion = null) }
        commitMove(move)
    }

    fun dismissPromotion() {
        _uiState.update { it.copy(pendingPromotion = null) }
    }

    fun flipBoard() {
        _uiState.update { it.copy(isBoardFlipped = !it.isBoardFlipped) }
    }

    fun setModeQuick(mode: GameMode) {
        val state = _uiState.value
        if (state.mode == mode) return
        if (state.moveHistory.isEmpty()) {
            startNewGame(
                mode = mode,
                aiDifficulty = state.aiDifficulty,
                playerColor = PieceColor.WHITE
            )
        } else {
            startNewGame(
                mode = mode,
                aiDifficulty = state.aiDifficulty,
                playerColor = state.playerColor
            )
        }
    }

    fun openNewGameDialog() {
        _uiState.update { it.copy(showNewGameDialog = true) }
    }

    fun dismissNewGameDialog() {
        _uiState.update { it.copy(showNewGameDialog = false) }
    }

    fun dismissGameOverDialog() {
        _uiState.update { it.copy(showGameOverDialog = false) }
    }

    fun setMoveHistoryVisible(visible: Boolean) {
        _uiState.update { it.copy(showMoveHistorySheet = visible) }
    }

    fun startNewGame(
        mode: GameMode = _uiState.value.mode,
        aiDifficulty: AiDifficulty = _uiState.value.aiDifficulty,
        playerColor: PieceColor = _uiState.value.playerColor
    ) {
        aiJob?.cancel()
        aiJob = null
        undoStack.clear()
        val initial = ChessEngine.initialPosition()
        positionCounts = mutableMapOf(initial.toPositionKey() to 1)
        val flipped = mode == GameMode.VS_AI && playerColor == PieceColor.BLACK

        _uiState.value = buildState(
            position = initial,
            mode = mode,
            aiDifficulty = aiDifficulty,
            playerColor = playerColor,
            isBoardFlipped = flipped,
            lastMove = null,
            moveHistory = emptyList()
        )

        if (mode == GameMode.VS_AI && playerColor == PieceColor.BLACK) {
            scheduleAiMove()
        }
    }

    fun undoMove() {
        val state = _uiState.value
        if (undoStack.isEmpty()) return

        if (state.isAiThinking) {
            aiJob?.cancel()
            aiJob = null
            popOnce()
            return
        }

        if (state.mode == GameMode.VS_AI) {
            if (state.position.turn == state.playerColor && undoStack.size >= 2) {
                popWithoutPublish()
                popOnce()
            } else if (state.position.turn != state.playerColor && undoStack.isNotEmpty()) {
                popOnce()
            } else if (undoStack.size == 1 && state.playerColor == PieceColor.BLACK) {
                return
            } else {
                popOnce()
            }
        } else {
            popOnce()
        }
    }

    private fun popWithoutPublish() {
        if (undoStack.isEmpty()) return
        undoStack.removeAt(undoStack.lastIndex)
    }

    private fun popOnce() {
        if (undoStack.isEmpty()) return
        val restored = undoStack.removeAt(undoStack.lastIndex)
        positionCounts = restored.positionCounts.toMutableMap()
        val trimmedHistory = _uiState.value.moveHistory.take(undoStack.size)
        val state = _uiState.value
        _uiState.value = buildState(
            position = restored.position,
            mode = state.mode,
            aiDifficulty = state.aiDifficulty,
            playerColor = state.playerColor,
            isBoardFlipped = state.isBoardFlipped,
            lastMove = restored.lastMove,
            moveHistory = trimmedHistory
        )
    }

    private fun commitMove(move: ChessMove) {
        val state = _uiState.value
        val previousEntry = HistoryEntry(
            position = state.position,
            positionCounts = positionCounts.toMap(),
            lastMove = state.lastMove,
            moveRecord = state.moveHistory.lastOrNull()
        )
        undoStack.add(previousEntry)

        val (nextPos, record) = ChessEngine.executeMove(state.position, move, positionCounts)
        val nextKey = nextPos.toPositionKey()
        positionCounts[nextKey] = (positionCounts[nextKey] ?: 0) + 1
        val nextHistory = state.moveHistory + record

        val nextState = buildState(
            position = nextPos,
            mode = state.mode,
            aiDifficulty = state.aiDifficulty,
            playerColor = state.playerColor,
            isBoardFlipped = state.isBoardFlipped,
            lastMove = move,
            moveHistory = nextHistory
        )
        _uiState.value = nextState

        emitFeedback(
            when {
                nextState.status.isGameOver -> ChessFeedbackEvent.GameOver
                nextState.status is GameStatus.Check -> ChessFeedbackEvent.Check
                record.captured != null -> ChessFeedbackEvent.Capture
                else -> ChessFeedbackEvent.Move
            }
        )

        if (!nextState.status.isGameOver &&
            nextState.mode == GameMode.VS_AI &&
            nextState.position.turn != nextState.playerColor
        ) {
            scheduleAiMove()
        }
    }

    private fun scheduleAiMove() {
        aiJob?.cancel()
        _uiState.update { it.copy(isAiThinking = true, selectedSquare = null, legalTargets = emptySet()) }
        aiJob = viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            val currentState = _uiState.value
            val bestMove = withContext(Dispatchers.Default) {
                ChessAi.chooseMove(currentState.position, currentState.aiDifficulty)
            }
            val elapsed = System.currentTimeMillis() - startMs
            if (elapsed < 320L) {
                delay(320L - elapsed)
            }
            if (bestMove != null && !_uiState.value.status.isGameOver) {
                _uiState.update { it.copy(isAiThinking = false) }
                commitMove(bestMove)
            } else {
                _uiState.update { it.copy(isAiThinking = false) }
            }
        }
    }

    private fun buildState(
        position: BoardPosition,
        mode: GameMode,
        aiDifficulty: AiDifficulty,
        playerColor: PieceColor,
        isBoardFlipped: Boolean,
        lastMove: ChessMove?,
        moveHistory: List<MoveRecord>
    ): ChessUiState {
        val status = ChessEngine.evaluateStatus(position, positionCounts)
        val checkedKing = when (status) {
            is GameStatus.Check -> ChessEngine.findKing(position, status.sideInCheck)
            is GameStatus.Checkmate -> ChessEngine.findKing(position, status.winner.opposite())
            else -> null
        }
        val canUndo = when {
            undoStack.isEmpty() -> false
            mode == GameMode.VS_AI && playerColor == PieceColor.BLACK && undoStack.size <= 1 -> false
            else -> true
        }
        return ChessUiState(
            position = position,
            status = status,
            selectedSquare = null,
            legalTargets = emptySet(),
            lastMove = lastMove,
            moveHistory = moveHistory,
            mode = mode,
            aiDifficulty = aiDifficulty,
            playerColor = playerColor,
            isBoardFlipped = isBoardFlipped,
            isAiThinking = false,
            pendingPromotion = null,
            showGameOverDialog = status.isGameOver,
            showNewGameDialog = false,
            showMoveHistorySheet = false,
            materialSummary = ChessEngine.computeMaterialSummary(position),
            checkedKingSquare = checkedKing,
            canUndo = canUndo
        )
    }

    private fun emitFeedback(event: ChessFeedbackEvent) {
        feedbackCounter++
        _feedback.value = feedbackCounter to event
    }
}
