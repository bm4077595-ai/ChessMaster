package com.chessmaster.core

import kotlin.math.abs

object Notation {
    /** Standard algebraic notation (SAN) for a legal [move] in [pos], e.g. "Nbd7", "exd5", "O-O", "e8=Q#". */
    fun san(pos: Position, move: Move, legal: List<Move> = Rules.legalMoves(pos)): String {
        val piece = pos.board[move.from] ?: throw IllegalArgumentException("No piece on ${Square.name(move.from)}")
        val sb = StringBuilder()
        val isCastle = piece.type == PieceType.KING &&
            abs(Square.file(move.to) - Square.file(move.from)) == 2

        if (isCastle) {
            sb.append(if (Square.file(move.to) == 6) "O-O" else "O-O-O")
        } else {
            val capture = Rules.capturedPiece(pos, move) != null
            if (piece.type == PieceType.PAWN) {
                if (capture) sb.append('a' + Square.file(move.from))
            } else {
                sb.append(piece.type.letter)
                val others = legal.filter {
                    it.to == move.to && it.from != move.from && pos.board[it.from]?.type == piece.type
                }
                if (others.isNotEmpty()) {
                    val sameFile = others.any { Square.file(it.from) == Square.file(move.from) }
                    val sameRank = others.any { Square.rank(it.from) == Square.rank(move.from) }
                    if (!sameFile) {
                        sb.append('a' + Square.file(move.from))
                    } else if (!sameRank) {
                        sb.append('1' + Square.rank(move.from))
                    } else {
                        sb.append(Square.name(move.from))
                    }
                }
            }
            if (capture) sb.append('x')
            sb.append(Square.name(move.to))
            if (move.promotion != null) sb.append('=').append(move.promotion.letter)
        }

        val after = Rules.apply(pos, move)
        if (Rules.isInCheck(after, after.turn)) {
            sb.append(if (Rules.legalMoves(after).isEmpty()) '#' else '+')
        }
        return sb.toString()
    }

    /** Finds the legal move matching a UCI string such as "e2e4" or "a7a8q", or null if none is legal. */
    fun fromUci(pos: Position, uci: String): Move? =
        Rules.legalMoves(pos).firstOrNull { it.uci == uci }
}
