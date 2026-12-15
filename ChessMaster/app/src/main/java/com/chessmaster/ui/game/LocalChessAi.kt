package com.chessmaster.ui.game

import com.chessmaster.core.ChessGame
import com.chessmaster.core.Color
import com.chessmaster.core.Move
import com.chessmaster.core.Outcome
import com.chessmaster.core.PieceType
import kotlin.random.Random

/**
 * Small native Kotlin opponent. It searches legal moves with alpha-beta minimax.
 * It is intentionally described as a local/basic engine, not Stockfish.
 */
internal object LocalChessAi {
    fun chooseMove(game: ChessGame, difficulty: Int): Move? {
        val moves = game.legalMoves()
        if (moves.isEmpty()) return null
        val elo = difficulty.coerceIn(100, 2500)
        val depth = when {
            elo < 500 -> 1
            elo < 1100 -> 2
            elo < 1800 -> 3
            else -> 3
        }
        val scored = moves.map { move ->
            val score = -search(game.play(move), depth - 1, -MATE, MATE, 1)
            move to score
        }.sortedByDescending { it.second }
        if (elo < 500 && scored.size > 1) {
            val top = scored.take(minOf(5, scored.size))
            return top[Random.nextInt(top.size)].first
        }
        return scored.first().first
    }

    private fun search(game: ChessGame, depth: Int, alphaStart: Int, beta: Int, ply: Int): Int {
        if (game.isOver) {
            val result = game.result ?: return 0
            if (result.outcome == Outcome.DRAW) return 0
            val winner = if (result.outcome == Outcome.WHITE_WINS) Color.WHITE else Color.BLACK
            return if (winner == game.position.turn) MATE - ply else -MATE + ply
        }
        if (depth <= 0) return evaluate(game)

        var alpha = alphaStart
        var best = -MATE
        val ordered = game.legalMoves().sortedByDescending { move ->
            val target = game.position.board[move.to]
            (target?.type?.value ?: 0) * 10 + if (move.promotion != null) 80 else 0
        }
        for (move in ordered) {
            val score = -search(game.play(move), depth - 1, -beta, -alpha, ply + 1)
            if (score > best) best = score
            if (score > alpha) alpha = score
            if (alpha >= beta) break
        }
        return best
    }

    private fun evaluate(game: ChessGame): Int {
        var score = 0
        for (piece in game.position.board) {
            if (piece == null) continue
            val value = when (piece.type) {
                PieceType.PAWN -> 100
                PieceType.KNIGHT -> 320
                PieceType.BISHOP -> 335
                PieceType.ROOK -> 500
                PieceType.QUEEN -> 900
                PieceType.KING -> 0
            }
            score += if (piece.color == game.position.turn) value else -value
        }
        return score
    }

    private const val MATE = 100_000
}
