package com.chessmaster.core

fun perft(pos: Position, depth: Int): Long {
    if (depth == 0) return 1L
    val moves = Rules.legalMoves(pos)
    if (depth == 1) return moves.size.toLong()
    return moves.sumOf { perft(Rules.apply(pos, it), depth - 1) }
}

/** Plays UCI moves (e.g. "e2e4") in order, failing if any is illegal. */
fun ChessGame.playUci(vararg ucis: String): ChessGame =
    ucis.fold(this) { g, u ->
        val m = Notation.fromUci(g.position, u) ?: throw AssertionError("Illegal move $u in ${Fen.toFen(g.position)}")
        g.play(m)
    }

fun legalUci(fen: String): Set<String> = Rules.legalMoves(Fen.parse(fen)).map { it.uci }.toSet()
