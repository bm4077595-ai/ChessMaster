package com.chessmaster.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class CrownPuzzleTest {
    @Test
    fun allBundledMateInOnePuzzlesAreLegalCheckmates() {
        val puzzles = listOf(
            "7k/8/5KQ1/8/8/8/8/8 w - - 0 1" to "g6g7",
            "k7/8/1QK5/8/8/8/8/8 w - - 0 1" to "b6b7",
            "8/8/8/8/8/5KQ1/8/7k w - - 0 1" to "g3g2",
        )
        for ((fen, solution) in puzzles) {
            val game = ChessGame.fromFen(fen)
            val move = game.legalMoves().firstOrNull { it.uci == solution }
            assertNotNull(move, "Expected puzzle move $solution to be legal")
            assertEquals(ResultReason.CHECKMATE, game.play(move).result?.reason, "Expected $solution to deliver mate")
        }
    }
    @Test
    fun materialPuzzlesHaveLegalCapturesOfTheAdvertisedPiece() {
        val puzzles = listOf(
            "n6k/8/8/8/8/8/8/R6K w - - 0 1" to "a1a8",
            "q6k/8/8/8/8/8/8/R6K w - - 0 1" to "a1a8",
            "k6n/8/8/8/8/8/8/K6R w - - 0 1" to "h1h8",
            "k6q/8/8/8/8/8/8/K6R w - - 0 1" to "h1h8",
        )
        for ((fen, solution) in puzzles) {
            val game = ChessGame.fromFen(fen)
            val move = game.legalMoves().firstOrNull { it.uci == solution }
            assertNotNull(move, "Expected material puzzle move $solution to be legal")
            assertNotNull(game.position.board[move.to], "Expected a piece to be captured")
        }
    }

    @Test
    fun rankReversedDailyVariantsHaveLegalSolutions() {
        val puzzles = listOf(
            "8/8/8/8/8/5KQ1/8/7k w - - 0 1" to "g3g2",
            "8/8/8/8/8/1QK5/8/k7 w - - 0 1" to "b3b2",
            "7k/8/5KQ1/8/8/8/8/8 w - - 0 1" to "g6g7",
            "R6K/8/8/8/8/8/8/n6k w - - 0 1" to "a8a1",
            "R6K/8/8/8/8/8/8/q6k w - - 0 1" to "a8a1",
            "K6R/8/8/8/8/8/8/k6n w - - 0 1" to "h8h1",
            "K6R/8/8/8/8/8/8/k6q w - - 0 1" to "h8h1",
        )
        for ((fen, solution) in puzzles) {
            val game = ChessGame.fromFen(fen)
            val move = game.legalMoves().firstOrNull { it.uci == solution }
            assertNotNull(move, "Expected rank-reversed puzzle move $solution to be legal")
            val next = game.play(move)
            assertEquals(true, next.isOver || game.position.board[move.to] != null)
        }
    }

}
