package com.example.chess

enum class PieceColor {
    WHITE,
    BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val symbol: String, val value: Int, val materialValue: Int) {
    KING("K", 20000, 0),
    QUEEN("Q", 900, 9),
    ROOK("R", 500, 5),
    BISHOP("B", 330, 3),
    KNIGHT("N", 320, 3),
    PAWN("", 100, 1)
}

data class Piece(
    val color: PieceColor,
    val type: PieceType
)

data class Square(val row: Int, val col: Int) {
    fun isValid(): Boolean = row in 0..7 && col in 0..7

    fun toAlgebraic(): String {
        val file = ('a' + col)
        val rank = 8 - row
        return "$file$rank"
    }
}

data class ChessMove(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false,
    val isEnPassant: Boolean = false
)

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
) {
    fun toKey(): String = buildString {
        if (whiteKingSide) append('K')
        if (whiteQueenSide) append('Q')
        if (blackKingSide) append('k')
        if (blackQueenSide) append('q')
        if (isEmpty()) append('-')
    }
}

enum class GameMode {
    VS_AI,
    PASS_AND_PLAY
}

enum class AiDifficulty {
    EASY,
    MEDIUM
}

sealed class GameStatus {
    data object Playing : GameStatus()
    data class Check(val sideInCheck: PieceColor) : GameStatus()
    data class Checkmate(val winner: PieceColor) : GameStatus()
    data object Stalemate : GameStatus()
    data object DrawInsufficientMaterial : GameStatus()
    data object DrawFiftyMoveRule : GameStatus()
    data object DrawThreefoldRepetition : GameStatus()

    val isGameOver: Boolean
        get() = this !is Playing && this !is Check
}

data class MoveRecord(
    val move: ChessMove,
    val piece: Piece,
    val captured: Piece?,
    val notation: String,
    val moveNumber: Int
)

/**
 * Immutable snapshot representing a complete chess position.
 */
data class BoardPosition(
    val squares: List<Piece?>,
    val turn: PieceColor = PieceColor.WHITE,
    val castling: CastlingRights = CastlingRights(),
    val enPassantTarget: Square? = null,
    val halfMoveClock: Int = 0,
    val fullMoveNumber: Int = 1
) {
    fun pieceAt(row: Int, col: Int): Piece? {
        if (row !in 0..7 || col !in 0..7) return null
        return squares[row * 8 + col]
    }

    fun pieceAt(square: Square): Piece? = pieceAt(square.row, square.col)

    fun toPositionKey(): String = buildString(80) {
        for (r in 0..7) {
            var empty = 0
            for (c in 0..7) {
                val p = squares[r * 8 + c]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        append(empty)
                        empty = 0
                    }
                    val ch = when (p.type) {
                        PieceType.KING -> 'k'
                        PieceType.QUEEN -> 'q'
                        PieceType.ROOK -> 'r'
                        PieceType.BISHOP -> 'b'
                        PieceType.KNIGHT -> 'n'
                        PieceType.PAWN -> 'p'
                    }
                    append(if (p.color == PieceColor.WHITE) ch.uppercaseChar() else ch)
                }
            }
            if (empty > 0) append(empty)
            if (r < 7) append('/')
        }
        append(' ')
        append(if (turn == PieceColor.WHITE) 'w' else 'b')
        append(' ')
        append(castling.toKey())
        append(' ')
        append(enPassantTarget?.toAlgebraic() ?: "-")
    }
}

data class PendingPromotion(
    val from: Square,
    val to: Square,
    val color: PieceColor
)

data class MaterialSummary(
    val capturedByWhite: List<PieceType> = emptyList(),
    val capturedByBlack: List<PieceType> = emptyList(),
    val whiteAdvantage: Int = 0
)

data class ChessUiState(
    val position: BoardPosition = ChessEngine.initialPosition(),
    val status: GameStatus = GameStatus.Playing,
    val selectedSquare: Square? = null,
    val legalTargets: Set<Square> = emptySet(),
    val lastMove: ChessMove? = null,
    val moveHistory: List<MoveRecord> = emptyList(),
    val mode: GameMode = GameMode.VS_AI,
    val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val playerColor: PieceColor = PieceColor.WHITE,
    val isBoardFlipped: Boolean = false,
    val isAiThinking: Boolean = false,
    val pendingPromotion: PendingPromotion? = null,
    val showGameOverDialog: Boolean = false,
    val showNewGameDialog: Boolean = false,
    val showMoveHistorySheet: Boolean = false,
    val materialSummary: MaterialSummary = MaterialSummary(),
    val checkedKingSquare: Square? = null,
    val canUndo: Boolean = false
)
