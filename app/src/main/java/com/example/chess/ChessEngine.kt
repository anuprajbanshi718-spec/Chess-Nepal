package com.example.chess

import kotlin.math.abs

object ChessEngine {

    private val KNIGHT_OFFSETS = arrayOf(
        -2 to -1, -2 to 1, -1 to -2, -1 to 2,
        1 to -2, 1 to 2, 2 to -1, 2 to 1
    )

    private val KING_OFFSETS = arrayOf(
        -1 to -1, -1 to 0, -1 to 1,
        0 to -1, 0 to 1,
        1 to -1, 1 to 0, 1 to 1
    )

    private val BISHOP_DIRS = arrayOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
    private val ROOK_DIRS = arrayOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
    private val QUEEN_DIRS = BISHOP_DIRS + ROOK_DIRS

    private val PROMOTION_TYPES = listOf(
        PieceType.QUEEN,
        PieceType.ROOK,
        PieceType.BISHOP,
        PieceType.KNIGHT
    )

    private val CAPTURE_SORT_ORDER = listOf(
        PieceType.QUEEN,
        PieceType.ROOK,
        PieceType.BISHOP,
        PieceType.KNIGHT,
        PieceType.PAWN
    )

    fun initialPosition(): BoardPosition {
        val board = MutableList<Piece?>(64) { null }
        val backRank = listOf(
            PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
            PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
        )
        for (c in 0..7) {
            board[0 * 8 + c] = Piece(PieceColor.BLACK, backRank[c])
            board[1 * 8 + c] = Piece(PieceColor.BLACK, PieceType.PAWN)
            board[6 * 8 + c] = Piece(PieceColor.WHITE, PieceType.PAWN)
            board[7 * 8 + c] = Piece(PieceColor.WHITE, backRank[c])
        }
        return BoardPosition(squares = board)
    }

    fun findKing(position: BoardPosition, color: PieceColor): Square? {
        for (idx in 0..63) {
            val p = position.squares[idx]
            if (p != null && p.color == color && p.type == PieceType.KING) {
                return Square(idx / 8, idx % 8)
            }
        }
        return null
    }

    fun isSquareAttacked(position: BoardPosition, square: Square, byColor: PieceColor): Boolean {
        val r = square.row
        val c = square.col

        // Pawn attacks
        val pawnRow = if (byColor == PieceColor.WHITE) r + 1 else r - 1
        if (pawnRow in 0..7) {
            for (dc in intArrayOf(-1, 1)) {
                val pc = c + dc
                if (pc in 0..7) {
                    val p = position.pieceAt(pawnRow, pc)
                    if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
                }
            }
        }

        // Knight attacks
        for ((dr, dc) in KNIGHT_OFFSETS) {
            val nr = r + dr
            val nc = c + dc
            val p = position.pieceAt(nr, nc)
            if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
        }

        // King attacks
        for ((dr, dc) in KING_OFFSETS) {
            val nr = r + dr
            val nc = c + dc
            val p = position.pieceAt(nr, nc)
            if (p != null && p.color == byColor && p.type == PieceType.KING) return true
        }

        // Diagonal sliders (Bishop / Queen)
        for ((dr, dc) in BISHOP_DIRS) {
            var nr = r + dr
            var nc = c + dc
            while (nr in 0..7 && nc in 0..7) {
                val p = position.pieceAt(nr, nc)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                nr += dr
                nc += dc
            }
        }

        // Orthogonal sliders (Rook / Queen)
        for ((dr, dc) in ROOK_DIRS) {
            var nr = r + dr
            var nc = c + dc
            while (nr in 0..7 && nc in 0..7) {
                val p = position.pieceAt(nr, nc)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                nr += dr
                nc += dc
            }
        }

        return false
    }

    fun isInCheck(position: BoardPosition, color: PieceColor): Boolean {
        val kingSquare = findKing(position, color) ?: return false
        return isSquareAttacked(position, kingSquare, color.opposite())
    }

    fun generateLegalMoves(position: BoardPosition, fromSquare: Square? = null): List<ChessMove> {
        val color = position.turn
        val pseudoMoves = mutableListOf<ChessMove>()

        if (fromSquare != null) {
            val piece = position.pieceAt(fromSquare)
            if (piece != null && piece.color == color) {
                generatePseudoMovesForPiece(position, fromSquare, piece, pseudoMoves)
            }
        } else {
            for (r in 0..7) {
                for (c in 0..7) {
                    val p = position.pieceAt(r, c)
                    if (p != null && p.color == color) {
                        generatePseudoMovesForPiece(position, Square(r, c), p, pseudoMoves)
                    }
                }
            }
        }

        return pseudoMoves.filter { move ->
            val next = applyMoveUnchecked(position, move)
            !isInCheck(next, color)
        }
    }

    private fun generatePseudoMovesForPiece(
        position: BoardPosition,
        from: Square,
        piece: Piece,
        out: MutableList<ChessMove>
    ) {
        when (piece.type) {
            PieceType.PAWN -> generatePawnMoves(position, from, piece.color, out)
            PieceType.KNIGHT -> generateLeaperMoves(position, from, piece.color, KNIGHT_OFFSETS, out)
            PieceType.BISHOP -> generateSliderMoves(position, from, piece.color, BISHOP_DIRS, out)
            PieceType.ROOK -> generateSliderMoves(position, from, piece.color, ROOK_DIRS, out)
            PieceType.QUEEN -> generateSliderMoves(position, from, piece.color, QUEEN_DIRS, out)
            PieceType.KING -> {
                generateLeaperMoves(position, from, piece.color, KING_OFFSETS, out)
                generateCastlingMoves(position, from, piece.color, out)
            }
        }
    }

    private fun generatePawnMoves(
        position: BoardPosition,
        from: Square,
        color: PieceColor,
        out: MutableList<ChessMove>
    ) {
        val dir = if (color == PieceColor.WHITE) -1 else 1
        val startRow = if (color == PieceColor.WHITE) 6 else 1
        val promoRow = if (color == PieceColor.WHITE) 0 else 7

        val oneForward = Square(from.row + dir, from.col)
        if (oneForward.isValid() && position.pieceAt(oneForward) == null) {
            if (oneForward.row == promoRow) {
                for (type in PROMOTION_TYPES) {
                    out.add(ChessMove(from, oneForward, promotion = type))
                }
            } else {
                out.add(ChessMove(from, oneForward))
                if (from.row == startRow) {
                    val twoForward = Square(from.row + dir * 2, from.col)
                    if (position.pieceAt(twoForward) == null) {
                        out.add(ChessMove(from, twoForward))
                    }
                }
            }
        }

        // Captures & en passant
        for (dc in intArrayOf(-1, 1)) {
            val target = Square(from.row + dir, from.col + dc)
            if (!target.isValid()) continue
            val targetPiece = position.pieceAt(target)
            if (targetPiece != null && targetPiece.color != color) {
                if (target.row == promoRow) {
                    for (type in PROMOTION_TYPES) {
                        out.add(ChessMove(from, target, promotion = type))
                    }
                } else {
                    out.add(ChessMove(from, target))
                }
            } else if (position.enPassantTarget == target) {
                val capturedPawn = position.pieceAt(from.row, target.col)
                if (capturedPawn != null &&
                    capturedPawn.type == PieceType.PAWN &&
                    capturedPawn.color != color
                ) {
                    out.add(ChessMove(from, target, isEnPassant = true))
                }
            }
        }
    }

    private fun generateLeaperMoves(
        position: BoardPosition,
        from: Square,
        color: PieceColor,
        offsets: Array<Pair<Int, Int>>,
        out: MutableList<ChessMove>
    ) {
        for ((dr, dc) in offsets) {
            val to = Square(from.row + dr, from.col + dc)
            if (!to.isValid()) continue
            val target = position.pieceAt(to)
            if (target == null || target.color != color) {
                out.add(ChessMove(from, to))
            }
        }
    }

    private fun generateSliderMoves(
        position: BoardPosition,
        from: Square,
        color: PieceColor,
        dirs: Array<Pair<Int, Int>>,
        out: MutableList<ChessMove>
    ) {
        for ((dr, dc) in dirs) {
            var r = from.row + dr
            var c = from.col + dc
            while (r in 0..7 && c in 0..7) {
                val target = position.pieceAt(r, c)
                if (target == null) {
                    out.add(ChessMove(from, Square(r, c)))
                } else {
                    if (target.color != color) {
                        out.add(ChessMove(from, Square(r, c)))
                    }
                    break
                }
                r += dr
                c += dc
            }
        }
    }

    private fun generateCastlingMoves(
        position: BoardPosition,
        from: Square,
        color: PieceColor,
        out: MutableList<ChessMove>
    ) {
        val homeRow = if (color == PieceColor.WHITE) 7 else 0
        if (from.row != homeRow || from.col != 4) return
        val enemy = color.opposite()
        if (isSquareAttacked(position, from, enemy)) return

        val canKingSide = if (color == PieceColor.WHITE) {
            position.castling.whiteKingSide
        } else {
            position.castling.blackKingSide
        }
        if (canKingSide) {
            val rook = position.pieceAt(homeRow, 7)
            val fEmpty = position.pieceAt(homeRow, 5) == null
            val gEmpty = position.pieceAt(homeRow, 6) == null
            if (rook != null && rook.color == color && rook.type == PieceType.ROOK &&
                fEmpty && gEmpty &&
                !isSquareAttacked(position, Square(homeRow, 5), enemy) &&
                !isSquareAttacked(position, Square(homeRow, 6), enemy)
            ) {
                out.add(ChessMove(from, Square(homeRow, 6), isCastleKingSide = true))
            }
        }

        val canQueenSide = if (color == PieceColor.WHITE) {
            position.castling.whiteQueenSide
        } else {
            position.castling.blackQueenSide
        }
        if (canQueenSide) {
            val rook = position.pieceAt(homeRow, 0)
            val bEmpty = position.pieceAt(homeRow, 1) == null
            val cEmpty = position.pieceAt(homeRow, 2) == null
            val dEmpty = position.pieceAt(homeRow, 3) == null
            if (rook != null && rook.color == color && rook.type == PieceType.ROOK &&
                bEmpty && cEmpty && dEmpty &&
                !isSquareAttacked(position, Square(homeRow, 3), enemy) &&
                !isSquareAttacked(position, Square(homeRow, 2), enemy)
            ) {
                out.add(ChessMove(from, Square(homeRow, 2), isCastleQueenSide = true))
            }
        }
    }

    fun applyMoveUnchecked(position: BoardPosition, move: ChessMove): BoardPosition {
        val board = position.squares.toMutableList()
        val movingPiece = board[move.from.row * 8 + move.from.col]
            ?: error("No piece at ${move.from.toAlgebraic()}")

        val targetPiece = board[move.to.row * 8 + move.to.col]
        board[move.from.row * 8 + move.from.col] = null

        var isCapture = targetPiece != null

        if (move.isEnPassant) {
            board[move.from.row * 8 + move.to.col] = null
            isCapture = true
        }

        val placedPiece = if (move.promotion != null) {
            Piece(movingPiece.color, move.promotion)
        } else {
            movingPiece
        }
        board[move.to.row * 8 + move.to.col] = placedPiece

        if (move.isCastleKingSide) {
            val r = move.from.row
            board[r * 8 + 5] = board[r * 8 + 7]
            board[r * 8 + 7] = null
        } else if (move.isCastleQueenSide) {
            val r = move.from.row
            board[r * 8 + 3] = board[r * 8 + 0]
            board[r * 8 + 0] = null
        }

        var castling = position.castling
        if (movingPiece.type == PieceType.KING) {
            castling = if (movingPiece.color == PieceColor.WHITE) {
                castling.copy(whiteKingSide = false, whiteQueenSide = false)
            } else {
                castling.copy(blackKingSide = false, blackQueenSide = false)
            }
        }
        if (move.from == Square(7, 0) || move.to == Square(7, 0)) {
            castling = castling.copy(whiteQueenSide = false)
        }
        if (move.from == Square(7, 7) || move.to == Square(7, 7)) {
            castling = castling.copy(whiteKingSide = false)
        }
        if (move.from == Square(0, 0) || move.to == Square(0, 0)) {
            castling = castling.copy(blackQueenSide = false)
        }
        if (move.from == Square(0, 7) || move.to == Square(0, 7)) {
            castling = castling.copy(blackKingSide = false)
        }

        val nextEnPassant = if (movingPiece.type == PieceType.PAWN &&
            abs(move.to.row - move.from.row) == 2
        ) {
            Square((move.from.row + move.to.row) / 2, move.from.col)
        } else {
            null
        }

        val nextHalfMove = if (movingPiece.type == PieceType.PAWN || isCapture) {
            0
        } else {
            position.halfMoveClock + 1
        }
        val nextFullMove = if (position.turn == PieceColor.BLACK) {
            position.fullMoveNumber + 1
        } else {
            position.fullMoveNumber
        }

        return BoardPosition(
            squares = board,
            turn = position.turn.opposite(),
            castling = castling,
            enPassantTarget = nextEnPassant,
            halfMoveClock = nextHalfMove,
            fullMoveNumber = nextFullMove
        )
    }

    fun executeMove(
        position: BoardPosition,
        move: ChessMove,
        positionCounts: Map<String, Int>
    ): Pair<BoardPosition, MoveRecord> {
        val movingPiece = position.pieceAt(move.from)
            ?: error("No piece at ${move.from.toAlgebraic()}")
        val capturedPiece = if (move.isEnPassant) {
            position.pieceAt(move.from.row, move.to.col)
        } else {
            position.pieceAt(move.to)
        }

        val legalMovesBefore = generateLegalMoves(position)
        val nextPosition = applyMoveUnchecked(position, move)
        val nextCounts = positionCounts.toMutableMap()
        val nextKey = nextPosition.toPositionKey()
        nextCounts[nextKey] = (nextCounts[nextKey] ?: 0) + 1
        val nextStatus = evaluateStatus(nextPosition, nextCounts)

        val notation = formatSan(
            position = position,
            move = move,
            piece = movingPiece,
            isCapture = capturedPiece != null,
            legalMovesBefore = legalMovesBefore,
            nextStatus = nextStatus
        )

        val record = MoveRecord(
            move = move,
            piece = movingPiece,
            captured = capturedPiece,
            notation = notation,
            moveNumber = position.fullMoveNumber
        )
        return nextPosition to record
    }

    fun evaluateStatus(
        position: BoardPosition,
        positionCounts: Map<String, Int> = emptyMap()
    ): GameStatus {
        val currentTurn = position.turn
        val legalMoves = generateLegalMoves(position)
        val inCheck = isInCheck(position, currentTurn)

        if (legalMoves.isEmpty()) {
            return if (inCheck) {
                GameStatus.Checkmate(currentTurn.opposite())
            } else {
                GameStatus.Stalemate
            }
        }

        if (isInsufficientMaterial(position)) {
            return GameStatus.DrawInsufficientMaterial
        }
        if (position.halfMoveClock >= 100) {
            return GameStatus.DrawFiftyMoveRule
        }
        val currentKey = position.toPositionKey()
        if ((positionCounts[currentKey] ?: 0) >= 3) {
            return GameStatus.DrawThreefoldRepetition
        }

        return if (inCheck) GameStatus.Check(currentTurn) else GameStatus.Playing
    }

    fun isInsufficientMaterial(position: BoardPosition): Boolean {
        val whitePieces = mutableListOf<Pair<PieceType, Square>>()
        val blackPieces = mutableListOf<Pair<PieceType, Square>>()

        for (r in 0..7) {
            for (c in 0..7) {
                val p = position.pieceAt(r, c) ?: continue
                if (p.type == PieceType.KING) continue
                if (p.type == PieceType.PAWN || p.type == PieceType.ROOK || p.type == PieceType.QUEEN) {
                    return false
                }
                if (p.color == PieceColor.WHITE) {
                    whitePieces.add(p.type to Square(r, c))
                } else {
                    blackPieces.add(p.type to Square(r, c))
                }
            }
        }

        if (whitePieces.isEmpty() && blackPieces.isEmpty()) return true
        if (whitePieces.size == 1 && blackPieces.isEmpty()) return true
        if (blackPieces.size == 1 && whitePieces.isEmpty()) return true
        if (whitePieces.size == 1 && blackPieces.size == 1 &&
            whitePieces[0].first == PieceType.BISHOP &&
            blackPieces[0].first == PieceType.BISHOP
        ) {
            val wSq = whitePieces[0].second
            val bSq = blackPieces[0].second
            val wLight = (wSq.row + wSq.col) % 2 == 0
            val bLight = (bSq.row + bSq.col) % 2 == 0
            return wLight == bLight
        }
        return false
    }

    fun computeMaterialSummary(position: BoardPosition): MaterialSummary {
        val startingCounts = mapOf(
            PieceType.QUEEN to 1,
            PieceType.ROOK to 2,
            PieceType.BISHOP to 2,
            PieceType.KNIGHT to 2,
            PieceType.PAWN to 8
        )
        val whiteRemaining = mutableMapOf<PieceType, Int>()
        val blackRemaining = mutableMapOf<PieceType, Int>()

        var whiteMaterial = 0
        var blackMaterial = 0
        for (p in position.squares) {
            if (p == null) continue
            if (p.color == PieceColor.WHITE) {
                whiteRemaining[p.type] = (whiteRemaining[p.type] ?: 0) + 1
                whiteMaterial += p.type.materialValue
            } else {
                blackRemaining[p.type] = (blackRemaining[p.type] ?: 0) + 1
                blackMaterial += p.type.materialValue
            }
        }

        val capturedByWhite = mutableListOf<PieceType>()
        val capturedByBlack = mutableListOf<PieceType>()
        for (type in CAPTURE_SORT_ORDER) {
            val expected = startingCounts[type] ?: 0
            val missingBlack = (expected - (blackRemaining[type] ?: 0)).coerceAtLeast(0)
            val missingWhite = (expected - (whiteRemaining[type] ?: 0)).coerceAtLeast(0)
            repeat(missingBlack) { capturedByWhite.add(type) }
            repeat(missingWhite) { capturedByBlack.add(type) }
        }

        return MaterialSummary(
            capturedByWhite = capturedByWhite,
            capturedByBlack = capturedByBlack,
            whiteAdvantage = whiteMaterial - blackMaterial
        )
    }

    private fun formatSan(
        position: BoardPosition,
        move: ChessMove,
        piece: Piece,
        isCapture: Boolean,
        legalMovesBefore: List<ChessMove>,
        nextStatus: GameStatus
    ): String {
        val suffix = when (nextStatus) {
            is GameStatus.Checkmate -> "#"
            is GameStatus.Check -> "+"
            else -> ""
        }
        if (move.isCastleKingSide) return "O-O$suffix"
        if (move.isCastleQueenSide) return "O-O-O$suffix"

        val sb = StringBuilder()
        if (piece.type == PieceType.PAWN) {
            if (isCapture) {
                sb.append('a' + move.from.col)
                sb.append('x')
            }
        } else {
            sb.append(piece.type.symbol)
            val ambiguous = legalMovesBefore.filter { other ->
                other.from != move.from &&
                    other.to == move.to &&
                    position.pieceAt(other.from)?.let {
                        it.color == piece.color && it.type == piece.type
                    } == true
            }
            if (ambiguous.isNotEmpty()) {
                val sameFile = ambiguous.any { it.from.col == move.from.col }
                val sameRank = ambiguous.any { it.from.row == move.from.row }
                if (!sameFile) {
                    sb.append('a' + move.from.col)
                } else if (!sameRank) {
                    sb.append(8 - move.from.row)
                } else {
                    sb.append(move.from.toAlgebraic())
                }
            }
            if (isCapture) sb.append('x')
        }

        sb.append(move.to.toAlgebraic())
        if (move.promotion != null) {
            sb.append('=')
            sb.append(move.promotion.symbol)
        }
        sb.append(suffix)
        return sb.toString()
    }
}
