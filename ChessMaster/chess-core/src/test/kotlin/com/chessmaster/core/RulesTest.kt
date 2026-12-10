package com.chessmaster.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    @Test fun fenRoundTrip() {
        assertEquals(Fen.START, Fen.toFen(Position.INITIAL))
        val fen = "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"
        assertEquals(fen, Fen.toFen(Fen.parse(fen)))
    }

    @Test fun squareNames() {
        assertEquals("a1", Square.name(0))
        assertEquals("h8", Square.name(63))
        assertEquals(Square.parse("e4"), Square.of(4, 3))
    }

    @Test fun initialPositionHasTwentyMoves() = assertEquals(20, Rules.legalMoves(Position.INITIAL).size)

    @Test fun pinnedPieceCannotMove() {
        // White knight on e2 is pinned to the king on e1 by the rook on e8.
        val moves = legalUci("4r2k/8/8/8/8/8/4N3/4K3 w - - 0 1")
        assertTrue(moves.none { it.startsWith("e2") })
    }

    @Test fun mustResolveCheck() {
        // King on e1 checked by the rook on e8: only king moves off the file are legal.
        val moves = legalUci("4r2k/8/8/8/8/8/8/R3K3 w - - 0 1")
        assertEquals(setOf("e1d1", "e1f1", "e1d2", "e1f2"), moves)
    }

    @Test fun castlingBothSides() {
        val moves = legalUci("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        assertTrue("e1g1" in moves)
        assertTrue("e1c1" in moves)
    }

    @Test fun castlingMovesTheRook() {
        val g = ChessGame.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1").playUci("e1g1")
        assertEquals(Piece(PieceType.ROOK, Color.WHITE), g.position.board[Square.parse("f1")])
        assertNull(g.position.board[Square.parse("h1")])
        assertFalse(g.position.castling.whiteKingSide)
        assertFalse(g.position.castling.whiteQueenSide)
        assertEquals("O-O", g.moves.last().san)
        val q = ChessGame.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1").playUci("e1c1")
        assertEquals(Piece(PieceType.ROOK, Color.WHITE), q.position.board[Square.parse("d1")])
        assertEquals("O-O-O", q.moves.last().san)
    }

    @Test fun cannotCastleThroughAttackedSquare() {
        // Black rook on f8 attacks f1: kingside castling is illegal, queenside still fine.
        val moves = legalUci("4kr2/8/8/8/8/8/8/R3K2R w KQ - 0 1")
        assertFalse("e1g1" in moves)
        assertTrue("e1c1" in moves)
    }

    @Test fun cannotCastleOutOfCheck() {
        val moves = legalUci("4r1k1/8/8/8/8/8/8/R3K2R w KQ - 0 1")
        assertFalse("e1g1" in moves)
        assertFalse("e1c1" in moves)
    }

    @Test fun cannotCastleAfterRookMovedAndReturned() {
        val g = ChessGame.fromFen("4k3/8/8/8/8/8/8/R3K2R w KQ - 0 1")
            .playUci("h1h2", "e8e7", "h2h1", "e7e8")
        assertFalse("e1g1" in g.legalMoves().map { it.uci })
        assertTrue("e1c1" in g.legalMoves().map { it.uci })
    }

    @Test fun capturingARookRemovesCastlingRight() {
        val g = ChessGame.fromFen("r3k2r/8/8/8/8/8/6B1/R3K2R w KQkq - 0 1").playUci("g2a8")
        assertFalse(g.position.castling.blackQueenSide)
        assertTrue(g.position.castling.blackKingSide)
    }

    @Test fun enPassantCapture() {
        val g = ChessGame.newGame().playUci("e2e4", "a7a6", "e4e5", "d7d5")
        assertEquals(Square.parse("d6"), g.position.enPassant)
        val after = g.playUci("e5d6")
        assertNull(after.position.board[Square.parse("d5")])
        assertEquals(Piece(PieceType.PAWN, Color.WHITE), after.position.board[Square.parse("d6")])
        assertEquals("exd6", after.moves.last().san)
        assertEquals(Piece(PieceType.PAWN, Color.BLACK), after.moves.last().captured)
    }

    @Test fun enPassantExpiresAfterOneMove() {
        val g = ChessGame.newGame().playUci("e2e4", "a7a6", "e4e5", "d7d5", "h2h3", "h7h6")
        assertFalse("e5d6" in g.legalMoves().map { it.uci })
    }

    @Test fun enPassantIllegalWhenItExposesKing() {
        // Capturing b5xc6 e.p. would remove both pawns from the 5th rank and expose the king to the rook.
        val moves = legalUci("8/8/8/KPp4r/8/8/8/7k w - c6 0 1")
        assertFalse("b5c6" in moves)
    }

    @Test fun promotionOffersFourPieces() {
        val moves = Rules.legalMoves(Fen.parse("8/P6k/8/8/8/8/8/K7 w - - 0 1")).filter { it.from == Square.parse("a7") }
        assertEquals(setOf("a7a8q", "a7a8r", "a7a8b", "a7a8n"), moves.map { it.uci }.toSet())
    }

    @Test fun promotionCreatesChosenPieceAndNotation() {
        val g = ChessGame.fromFen("8/P6k/8/8/8/8/8/K7 w - - 0 1").playUci("a7a8n")
        assertEquals(Piece(PieceType.KNIGHT, Color.WHITE), g.position.board[Square.parse("a8")])
        assertEquals("a8=N", g.moves.last().san)
        val q = ChessGame.fromFen("7k/P7/8/8/8/8/8/K7 w - - 0 1").playUci("a7a8q")
        assertEquals("a8=Q+", q.moves.last().san)
    }

    @Test fun capturePromotion() {
        val g = ChessGame.fromFen("1r5k/P7/8/8/8/8/8/K7 w - - 0 1").playUci("a7b8q")
        assertEquals("axb8=Q+", g.moves.last().san)
    }

    @Test fun sanDisambiguation() {
        val g = ChessGame.fromFen("1k6/8/8/8/8/8/4K3/R6R w - - 0 1")
        assertEquals("Rad1", Notation.san(g.position, Notation.fromUci(g.position, "a1d1")!!))
        assertEquals("Rhd1", Notation.san(g.position, Notation.fromUci(g.position, "h1d1")!!))
        val knights = ChessGame.fromFen("k7/8/8/8/8/1N3N2/8/4K3 w - - 0 1")
        assertEquals("Nbd4", Notation.san(knights.position, Notation.fromUci(knights.position, "b3d4")!!))
        assertEquals("Nfd4", Notation.san(knights.position, Notation.fromUci(knights.position, "f3d4")!!))
    }

    @Test fun sanDisambiguationByRank() {
        val g = ChessGame.fromFen("7k/8/8/R7/8/8/8/R3K3 w - - 0 1")
        assertEquals("R1a3", Notation.san(g.position, Notation.fromUci(g.position, "a1a3")!!))
        assertEquals("R5a3", Notation.san(g.position, Notation.fromUci(g.position, "a5a3")!!))
    }

    @Test fun illegalMoveIsRejected() {
        val g = ChessGame.newGame()
        val illegal = Move(Square.parse("e2"), Square.parse("e5"))
        assertTrue(runCatching { g.play(illegal) }.isFailure)
    }

    @Test fun foolsMateIsCheckmate() {
        val g = ChessGame.newGame().playUci("f2f3", "e7e5", "g2g4", "d8h4")
        assertEquals(GameResult(Outcome.BLACK_WINS, ResultReason.CHECKMATE), g.result)
        assertEquals("Qh4#", g.moves.last().san)
        assertTrue(g.legalMoves().isEmpty())
        assertTrue(g.isCheck)
    }

    @Test fun scholarsMate() {
        val g = ChessGame.newGame().playUci("e2e4", "e7e5", "d1h5", "b8c6", "f1c4", "g8f6", "h5f7")
        assertEquals(GameResult(Outcome.WHITE_WINS, ResultReason.CHECKMATE), g.result)
        assertEquals("Qxf7#", g.moves.last().san)
    }

    @Test fun stalemateIsDraw() {
        val g = ChessGame.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertFalse(g.isCheck)
        assertEquals(GameResult(Outcome.DRAW, ResultReason.STALEMATE), g.result)
    }

    @Test fun insufficientMaterial() {
        fun reason(fen: String) = ChessGame.fromFen(fen).result?.reason
        assertEquals(ResultReason.INSUFFICIENT_MATERIAL, reason("8/8/4k3/8/8/3K4/8/8 w - - 0 1"))
        assertEquals(ResultReason.INSUFFICIENT_MATERIAL, reason("8/8/4k3/8/8/3K4/8/5B2 w - - 0 1"))
        assertEquals(ResultReason.INSUFFICIENT_MATERIAL, reason("8/8/4k3/8/8/3K4/8/5N2 w - - 0 1"))
        // Bishops on same-coloured squares (f1 and c8 are both light).
        assertEquals(ResultReason.INSUFFICIENT_MATERIAL, reason("2b5/8/4k3/8/8/3K4/8/5B2 w - - 0 1"))
        // Opposite-coloured bishops, rook, pawn, and two knights can still mate.
        assertNull(reason("2b5/8/4k3/8/8/3K4/8/2B5 w - - 0 1"))
        assertNull(reason("8/8/4k3/8/8/3K4/8/R7 w - - 0 1"))
        assertNull(reason("8/8/4k3/8/8/3K4/P7/8 w - - 0 1"))
        assertNull(reason("8/8/4k3/8/8/3K4/8/4NN2 w - - 0 1"))
    }

    @Test fun threefoldRepetitionCanBeClaimed() {
        val shuffle = arrayOf("g1f3", "g8f6", "f3g1", "f6g8")
        var g = ChessGame.newGame().playUci(*shuffle)
        assertTrue(g.claimableDraws().isEmpty())
        g = g.playUci(*shuffle)
        assertEquals(listOf(ClaimableDraw.THREEFOLD_REPETITION), g.claimableDraws())
        assertFalse(g.isOver)
        val claimed = g.claimDraw(ClaimableDraw.THREEFOLD_REPETITION)
        assertEquals(GameResult(Outcome.DRAW, ResultReason.THREEFOLD_REPETITION), claimed.result)
    }

    @Test fun fivefoldRepetitionIsAutomatic() {
        val shuffle = arrayOf("g1f3", "g8f6", "f3g1", "f6g8")
        var g = ChessGame.newGame()
        repeat(4) { g = g.playUci(*shuffle) }
        assertEquals(ResultReason.FIVEFOLD_REPETITION, g.result?.reason)
    }

    @Test fun fiftyMoveRuleCanBeClaimed() {
        val g = ChessGame.fromFen("8/8/4k3/8/8/3K4/8/R7 w - - 100 80")
        assertFalse(g.isOver)
        assertEquals(listOf(ClaimableDraw.FIFTY_MOVE_RULE), g.claimableDraws())
        assertEquals(ResultReason.FIFTY_MOVE_RULE, g.claimDraw(ClaimableDraw.FIFTY_MOVE_RULE).result?.reason)
        assertTrue(ChessGame.fromFen("8/8/4k3/8/8/3K4/8/R7 w - - 99 80").claimableDraws().isEmpty())
    }

    @Test fun seventyFiveMoveRuleIsAutomatic() {
        val g = ChessGame.fromFen("8/8/4k3/8/8/3K4/8/R7 w - - 150 100")
        assertEquals(ResultReason.SEVENTY_FIVE_MOVE_RULE, g.result?.reason)
    }

    @Test fun halfmoveClockResetsOnPawnMoveAndCapture() {
        val g = ChessGame.newGame().playUci("g1f3", "g8f6")
        assertEquals(2, g.position.halfmoveClock)
        assertEquals(0, g.playUci("e2e4").position.halfmoveClock)
        val c = ChessGame.fromFen("4k3/8/8/3p4/8/8/8/3RK3 w - - 7 20").playUci("d1d5")
        assertEquals(0, c.position.halfmoveClock)
    }

    @Test fun fullmoveNumberIncrementsAfterBlack() {
        val g = ChessGame.newGame().playUci("e2e4")
        assertEquals(1, g.position.fullmoveNumber)
        assertEquals(2, g.playUci("e7e5").position.fullmoveNumber)
    }

    @Test fun drawByAgreementAndResignation() {
        val agreed = ChessGame.newGame().agreeDraw()
        assertEquals(GameResult(Outcome.DRAW, ResultReason.AGREEMENT), agreed.result)
        val resigned = ChessGame.newGame().resign(Color.WHITE)
        assertEquals(GameResult(Outcome.BLACK_WINS, ResultReason.RESIGNATION), resigned.result)
        assertTrue(runCatching { resigned.play(Move(12, 28)) }.isFailure)
    }

    @Test fun undoRestoresPreviousPosition() {
        val start = ChessGame.newGame()
        val g = start.playUci("e2e4", "e7e5")
        val back = g.undo().undo()
        assertEquals(Fen.toFen(start.position), Fen.toFen(back.position))
        assertTrue(back.moves.isEmpty())
        assertFalse(back.canUndo)
    }

    @Test fun undoWithdrawsResignationBeforeTakingBackMoves() {
        val g = ChessGame.newGame().playUci("e2e4").resign(Color.BLACK)
        val reopened = g.undo()
        assertNull(reopened.result)
        assertEquals(1, reopened.moves.size)
    }

    @Test fun undoAfterCheckmateReopensGame() {
        val mated = ChessGame.newGame().playUci("f2f3", "e7e5", "g2g4", "d8h4")
        val back = mated.undo()
        assertNull(back.result)
        assertTrue(back.legalMoves().isNotEmpty())
    }

    @Test fun capturedPiecesTrackedAndSorted() {
        val g = ChessGame.newGame().playUci("e2e4", "d7d5", "e4d5", "d8d5", "b1c3", "d5d8")
        assertEquals(listOf(Piece(PieceType.PAWN, Color.BLACK)), g.capturedBy(Color.WHITE))
        assertEquals(listOf(Piece(PieceType.PAWN, Color.WHITE)), g.capturedBy(Color.BLACK))
        assertEquals(0, Material.balance(g.position))
    }

    @Test fun fromFenRejectsInvalidPositions() {
        assertTrue(runCatching { ChessGame.fromFen("8/8/8/8/8/8/8/8 w - - 0 1") }.isFailure)
        // Black to move while White's king is already in check is not a reachable position.
        assertTrue(runCatching { ChessGame.fromFen("4k3/8/8/8/8/8/4r3/4K3 b - - 0 1") }.isFailure)
        assertNotNull(Notation.fromUci(Position.INITIAL, "e2e4"))
        assertNull(Notation.fromUci(Position.INITIAL, "e2e5"))
    }
}
