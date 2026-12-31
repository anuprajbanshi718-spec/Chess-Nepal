package com.example

import com.example.chess.AiDifficulty
import com.example.chess.BoardPosition
import com.example.chess.CastlingRights
import com.example.chess.ChessAi
import com.example.chess.ChessEngine
import com.example.chess.ChessMove
import com.example.chess.GameStatus
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChessEngineTest {

    private fun emptyBoard(): MutableList<Piece?> = MutableList(64) { null }

    private fun MutableList<Piece?>.put(row: Int, col: Int, color: PieceColor, type: PieceType) {
        this[row * 8 + col] = Piece(color, type)
    }

    @Test
    fun initialPositionHasTwentyLegalMoves() {
        val pos = ChessEngine.initialPosition()
        val moves = ChessEngine.generateLegalMoves(pos)
        assertEquals(20, moves.size)
        assertEquals(GameStatus.Playing, ChessEngine.evaluateStatus(pos))
    }

    @Test
    fun foolsMateProducesCheckmate() {
        var pos = ChessEngine.initialPosition()
        val counts = mutableMapOf(pos.toPositionKey() to 1)
        val sequence = listOf(
            Square(6, 5) to Square(5, 5), // f3
            Square(1, 4) to Square(3, 4), // e5
            Square(6, 6) to Square(4, 6), // g4
            Square(0, 3) to Square(4, 7)  // Qh4#
        )
        var lastNotation = ""
        for ((from, to) in sequence) {
            val move = ChessEngine.generateLegalMoves(pos, from).first { it.to == to }
            val (next, record) = ChessEngine.executeMove(pos, move, counts)
            pos = next
            counts[pos.toPositionKey()] = (counts[pos.toPositionKey()] ?: 0) + 1
            lastNotation = record.notation
        }
        assertEquals("Qh4#", lastNotation)
        assertEquals(GameStatus.Checkmate(PieceColor.BLACK), ChessEngine.evaluateStatus(pos, counts))
    }

    @Test
    fun castlingAllowedWhenClearAndSafe() {
        val board = emptyBoard()
        board.put(7, 4, PieceColor.WHITE, PieceType.KING)
        board.put(7, 7, PieceColor.WHITE, PieceType.ROOK)
        board.put(0, 4, PieceColor.BLACK, PieceType.KING)
        val pos = BoardPosition(
            squares = board,
            turn = PieceColor.WHITE,
            castling = CastlingRights(whiteKingSide = true, whiteQueenSide = false, blackKingSide = false, blackQueenSide = false)
        )
        val moves = ChessEngine.generateLegalMoves(pos, Square(7, 4))
        val castle = moves.firstOrNull { it.isCastleKingSide }
        assertNotNull(castle)
        val (after, record) = ChessEngine.executeMove(pos, castle!!, emptyMap())
        assertEquals("O-O", record.notation)
        assertEquals(PieceType.KING, after.pieceAt(7, 6)?.type)
        assertEquals(PieceType.ROOK, after.pieceAt(7, 5)?.type)
    }

    @Test
    fun castlingBlockedWhenPassingThroughAttack() {
        val board = emptyBoard()
        board.put(7, 4, PieceColor.WHITE, PieceType.KING)
        board.put(7, 7, PieceColor.WHITE, PieceType.ROOK)
        board.put(0, 5, PieceColor.BLACK, PieceType.ROOK) // Attacks f1
        board.put(0, 4, PieceColor.BLACK, PieceType.KING)
        val pos = BoardPosition(squares = board, turn = PieceColor.WHITE)
        val moves = ChessEngine.generateLegalMoves(pos, Square(7, 4))
        assertTrue(moves.none { it.isCastleKingSide })
    }

    @Test
    fun enPassantCapturesAndChecksHorizontalPin() {
        val board = emptyBoard()
        board.put(3, 4, PieceColor.WHITE, PieceType.PAWN)
        board.put(3, 3, PieceColor.BLACK, PieceType.PAWN)
        board.put(7, 4, PieceColor.WHITE, PieceType.KING)
        board.put(0, 4, PieceColor.BLACK, PieceType.KING)
        val pos = BoardPosition(
            squares = board,
            turn = PieceColor.WHITE,
            enPassantTarget = Square(2, 3)
        )
        val epMove = ChessEngine.generateLegalMoves(pos, Square(3, 4)).firstOrNull { it.isEnPassant }
        assertNotNull(epMove)
        val after = ChessEngine.applyMoveUnchecked(pos, epMove!!)
        assertNull(after.pieceAt(3, 3))
        assertEquals(PieceType.PAWN, after.pieceAt(2, 3)?.type)

        // Now place white king and black rook on same rank so en passant exposes check
        val pinnedBoard = emptyBoard()
        pinnedBoard.put(3, 0, PieceColor.WHITE, PieceType.KING)
        pinnedBoard.put(3, 3, PieceColor.BLACK, PieceType.PAWN)
        pinnedBoard.put(3, 4, PieceColor.WHITE, PieceType.PAWN)
        pinnedBoard.put(3, 7, PieceColor.BLACK, PieceType.ROOK)
        pinnedBoard.put(0, 4, PieceColor.BLACK, PieceType.KING)
        val pinnedPos = BoardPosition(
            squares = pinnedBoard,
            turn = PieceColor.WHITE,
            enPassantTarget = Square(2, 3)
        )
        assertTrue(ChessEngine.generateLegalMoves(pinnedPos, Square(3, 4)).none { it.isEnPassant })
    }

    @Test
    fun pawnPromotionGeneratesAllFourChoices() {
        val board = emptyBoard()
        board.put(1, 0, PieceColor.WHITE, PieceType.PAWN)
        board.put(7, 4, PieceColor.WHITE, PieceType.KING)
        board.put(0, 4, PieceColor.BLACK, PieceType.KING)
        val pos = BoardPosition(squares = board, turn = PieceColor.WHITE)
        val promos = ChessEngine.generateLegalMoves(pos, Square(1, 0)).mapNotNull { it.promotion }.toSet()
        assertEquals(setOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT), promos)
    }

    @Test
    fun stalemateAndInsufficientMaterialDetected() {
        val staleBoard = emptyBoard()
        staleBoard.put(0, 7, PieceColor.BLACK, PieceType.KING)
        staleBoard.put(1, 5, PieceColor.WHITE, PieceType.QUEEN)
        staleBoard.put(2, 6, PieceColor.WHITE, PieceType.KING)
        val stalePos = BoardPosition(squares = staleBoard, turn = PieceColor.BLACK)
        assertEquals(GameStatus.Stalemate, ChessEngine.evaluateStatus(stalePos))

        val insufBoard = emptyBoard()
        insufBoard.put(0, 0, PieceColor.BLACK, PieceType.KING)
        insufBoard.put(7, 7, PieceColor.WHITE, PieceType.KING)
        insufBoard.put(4, 5, PieceColor.WHITE, PieceType.BISHOP)
        val insufPos = BoardPosition(squares = insufBoard, turn = PieceColor.WHITE)
        assertTrue(ChessEngine.isInsufficientMaterial(insufPos))
        assertEquals(GameStatus.DrawInsufficientMaterial, ChessEngine.evaluateStatus(insufPos))
        assertFalse(ChessEngine.isInCheck(insufPos, PieceColor.BLACK))
    }

    @Test
    fun aiReturnsLegalMoveAndCapturesHangingQueen() {
        val board = emptyBoard()
        board.put(0, 4, PieceColor.BLACK, PieceType.KING)
        board.put(7, 4, PieceColor.WHITE, PieceType.KING)
        board.put(4, 4, PieceColor.WHITE, PieceType.QUEEN)
        board.put(2, 4, PieceColor.BLACK, PieceType.ROOK)
        val pos = BoardPosition(squares = board, turn = PieceColor.BLACK)
        val best = ChessAi.chooseMove(pos, AiDifficulty.MEDIUM, Random(42))
        assertNotNull(best)
        assertEquals(Square(2, 4), best!!.from)
        assertEquals(Square(4, 4), best.to)
    }

    @Test
    fun threefoldRepetitionDetected() {
        var pos = ChessEngine.initialPosition()
        val counts = mutableMapOf(pos.toPositionKey() to 1)
        val cycle = listOf(
            ChessMove(Square(7, 6), Square(5, 5)),
            ChessMove(Square(0, 6), Square(2, 5)),
            ChessMove(Square(5, 5), Square(7, 6)),
            ChessMove(Square(2, 5), Square(0, 6))
        )
        repeat(2) {
            for (m in cycle) {
                pos = ChessEngine.applyMoveUnchecked(pos, m)
                val key = pos.toPositionKey()
                counts[key] = (counts[key] ?: 0) + 1
            }
        }
        assertEquals(GameStatus.DrawThreefoldRepetition, ChessEngine.evaluateStatus(pos, counts))
    }
}
