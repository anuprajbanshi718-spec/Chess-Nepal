package com.example.chess

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object ChessAi {

    private const val CHECKMATE_SCORE = 100_000

    private val PAWN_TABLE = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0,
        50, 50, 50, 50, 50, 50, 50, 50,
        10, 10, 20, 30, 30, 20, 10, 10,
        5, 5, 10, 27, 27, 10, 5, 5,
        0, 0, 0, 24, 24, 0, 0, 0,
        5, -5, -10, 0, 0, -10, -5, 5,
        5, 10, 10, -20, -20, 10, 10, 5,
        0, 0, 0, 0, 0, 0, 0, 0
    )

    private val KNIGHT_TABLE = intArrayOf(
        -50, -40, -30, -30, -30, -30, -40, -50,
        -40, -20, 0, 0, 0, 0, -20, -40,
        -30, 0, 12, 16, 16, 12, 0, -30,
        -30, 5, 16, 22, 22, 16, 5, -30,
        -30, 0, 16, 22, 22, 16, 0, -30,
        -30, 5, 12, 16, 16, 12, 5, -30,
        -40, -20, 0, 5, 5, 0, -20, -40,
        -50, -40, -30, -30, -30, -30, -40, -50
    )

    private val BISHOP_TABLE = intArrayOf(
        -20, -10, -10, -10, -10, -10, -10, -20,
        -10, 0, 0, 0, 0, 0, 0, -10,
        -10, 0, 8, 12, 12, 8, 0, -10,
        -10, 5, 8, 12, 12, 8, 5, -10,
        -10, 0, 12, 12, 12, 12, 0, -10,
        -10, 10, 10, 10, 10, 10, 10, -10,
        -10, 5, 0, 0, 0, 0, 5, -10,
        -20, -10, -10, -10, -10, -10, -10, -20
    )

    private val ROOK_TABLE = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0,
        5, 10, 10, 10, 10, 10, 10, 5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        0, 0, 0, 5, 5, 0, 0, 0
    )

    private val QUEEN_TABLE = intArrayOf(
        -20, -10, -10, -5, -5, -10, -10, -20,
        -10, 0, 0, 0, 0, 0, 0, -10,
        -10, 0, 5, 5, 5, 5, 0, -10,
        -5, 0, 5, 5, 5, 5, 0, -5,
        0, 0, 5, 5, 5, 5, 0, -5,
        -10, 5, 5, 5, 5, 5, 0, -10,
        -10, 0, 5, 0, 0, 0, 0, -10,
        -20, -10, -10, -5, -5, -10, -10, -20
    )

    private val KING_TABLE = intArrayOf(
        -30, -40, -40, -50, -50, -40, -40, -30,
        -30, -40, -40, -50, -50, -40, -40, -30,
        -30, -40, -40, -50, -50, -40, -40, -30,
        -30, -40, -40, -50, -50, -40, -40, -30,
        -20, -30, -30, -40, -40, -30, -30, -20,
        -10, -20, -20, -20, -20, -20, -20, -10,
        20, 20, 0, 0, 0, 0, 20, 20,
        20, 30, 10, 0, 0, 10, 30, 20
    )

    fun chooseMove(
        position: BoardPosition,
        difficulty: AiDifficulty,
        random: Random = Random.Default
    ): ChessMove? {
        val legalMoves = ChessEngine.generateLegalMoves(position)
        if (legalMoves.isEmpty()) return null
        if (legalMoves.size == 1) return legalMoves.first()

        val maximizing = position.turn == PieceColor.WHITE
        val orderedMoves = orderMoves(position, legalMoves)

        return when (difficulty) {
            AiDifficulty.EASY -> chooseEasyMove(position, orderedMoves, maximizing, random)
            AiDifficulty.MEDIUM -> chooseIterativeMove(position, orderedMoves, maximizing, random)
        }
    }

    private fun chooseEasyMove(
        position: BoardPosition,
        moves: List<ChessMove>,
        maximizing: Boolean,
        random: Random
    ): ChessMove {
        val scored = moves.map { move ->
            val next = ChessEngine.applyMoveUnchecked(position, move)
            val score = evaluate(next)
            val jitter = random.nextInt(-85, 86)
            move to (if (maximizing) score + jitter else -(score + jitter))
        }.sortedByDescending { it.second }

        val topPool = scored.take(min(4, scored.size))
        return topPool[random.nextInt(topPool.size)].first
    }

    private fun chooseIterativeMove(
        position: BoardPosition,
        moves: List<ChessMove>,
        maximizing: Boolean,
        random: Random
    ): ChessMove {
        val deadlineNanos = System.nanoTime() + 450_000_000L
        var bestMove = searchRoot(position, moves, depth = 2, maximizing = maximizing, random = random, deadlineNanos = Long.MAX_VALUE)
        if (System.nanoTime() < deadlineNanos) {
            val deeper = searchRoot(position, moves, depth = 3, maximizing = maximizing, random = random, deadlineNanos = deadlineNanos)
            if (deeper != null) {
                bestMove = deeper
            }
        }
        return bestMove ?: moves.first()
    }

    private fun searchRoot(
        position: BoardPosition,
        moves: List<ChessMove>,
        depth: Int,
        maximizing: Boolean,
        random: Random,
        deadlineNanos: Long
    ): ChessMove? {
        var bestScore = if (maximizing) Int.MIN_VALUE / 2 else Int.MAX_VALUE / 2
        val bestMoves = mutableListOf<ChessMove>()
        var alpha = Int.MIN_VALUE / 2
        var beta = Int.MAX_VALUE / 2

        for (move in moves) {
            if (System.nanoTime() > deadlineNanos) return null
            val next = ChessEngine.applyMoveUnchecked(position, move)
            val score = minimax(
                position = next,
                depth = depth - 1,
                alpha = alpha,
                beta = beta,
                maximizing = !maximizing,
                deadlineNanos = deadlineNanos
            ) ?: return null
            if (maximizing) {
                if (score > bestScore) {
                    bestScore = score
                    bestMoves.clear()
                    bestMoves.add(move)
                } else if (score == bestScore) {
                    bestMoves.add(move)
                }
                alpha = max(alpha, bestScore)
            } else {
                if (score < bestScore) {
                    bestScore = score
                    bestMoves.clear()
                    bestMoves.add(move)
                } else if (score == bestScore) {
                    bestMoves.add(move)
                }
                beta = min(beta, bestScore)
            }
        }

        return if (bestMoves.isEmpty()) null else bestMoves[random.nextInt(bestMoves.size)]
    }

    private fun minimax(
        position: BoardPosition,
        depth: Int,
        alpha: Int,
        beta: Int,
        maximizing: Boolean,
        deadlineNanos: Long
    ): Int? {
        if (System.nanoTime() > deadlineNanos) return null
        val legalMoves = ChessEngine.generateLegalMoves(position)
        if (legalMoves.isEmpty()) {
            return if (ChessEngine.isInCheck(position, position.turn)) {
                if (maximizing) -CHECKMATE_SCORE - depth else CHECKMATE_SCORE + depth
            } else {
                0
            }
        }
        if (ChessEngine.isInsufficientMaterial(position) || position.halfMoveClock >= 100) {
            return 0
        }
        if (depth <= 0) {
            return evaluate(position)
        }

        val ordered = orderMoves(position, legalMoves)
        var a = alpha
        var b = beta

        if (maximizing) {
            var value = Int.MIN_VALUE / 2
            for (move in ordered) {
                val next = ChessEngine.applyMoveUnchecked(position, move)
                val childScore = minimax(next, depth - 1, a, b, maximizing = false, deadlineNanos = deadlineNanos) ?: return null
                value = max(value, childScore)
                a = max(a, value)
                if (b <= a) break
            }
            return value
        } else {
            var value = Int.MAX_VALUE / 2
            for (move in ordered) {
                val next = ChessEngine.applyMoveUnchecked(position, move)
                val childScore = minimax(next, depth - 1, a, b, maximizing = true, deadlineNanos = deadlineNanos) ?: return null
                value = min(value, childScore)
                b = min(b, value)
                if (b <= a) break
            }
            return value
        }
    }

    private fun orderMoves(position: BoardPosition, moves: List<ChessMove>): List<ChessMove> {
        return moves.sortedByDescending { move ->
            val attacker = position.pieceAt(move.from)?.type?.value ?: 0
            val victim = when {
                move.isEnPassant -> PieceType.PAWN.value
                else -> position.pieceAt(move.to)?.type?.value ?: 0
            }
            var score = 0
            if (victim > 0) {
                score += 10 * victim - attacker + 1000
            }
            if (move.promotion != null) {
                score += move.promotion.value + 500
            }
            if (move.isCastleKingSide || move.isCastleQueenSide) {
                score += 120
            }
            score
        }
    }

    internal fun evaluate(position: BoardPosition): Int {
        var score = 0
        for (r in 0..7) {
            for (c in 0..7) {
                val piece = position.pieceAt(r, c) ?: continue
                val tableIndex = if (piece.color == PieceColor.WHITE) {
                    r * 8 + c
                } else {
                    (7 - r) * 8 + c
                }
                val bonus = when (piece.type) {
                    PieceType.PAWN -> PAWN_TABLE[tableIndex]
                    PieceType.KNIGHT -> KNIGHT_TABLE[tableIndex]
                    PieceType.BISHOP -> BISHOP_TABLE[tableIndex]
                    PieceType.ROOK -> ROOK_TABLE[tableIndex]
                    PieceType.QUEEN -> QUEEN_TABLE[tableIndex]
                    PieceType.KING -> KING_TABLE[tableIndex]
                }
                val total = piece.type.value + bonus
                score += if (piece.color == PieceColor.WHITE) total else -total
            }
        }
        return score
    }
}
