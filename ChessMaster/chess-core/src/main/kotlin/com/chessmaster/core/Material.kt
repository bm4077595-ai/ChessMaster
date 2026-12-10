package com.chessmaster.core

object Material {
    /** Sum of piece values for [color] on the board (kings excluded). */
    fun total(pos: Position, color: Color): Int =
        pos.board.sumOf { if (it != null && it.color == color) it.type.value else 0 }

    /** Positive when White is ahead. */
    fun balance(pos: Position): Int = total(pos, Color.WHITE) - total(pos, Color.BLACK)

    /**
     * True when neither side can possibly deliver checkmate by any sequence of legal moves:
     * K v K, K+minor v K, and any number of bishops that all stand on squares of one colour.
     */
    fun isInsufficient(pos: Position): Boolean {
        val minors = ArrayList<Pair<PieceType, Int>>()
        for (sq in 0 until 64) {
            val p = pos.board[sq] ?: continue
            when (p.type) {
                PieceType.KING -> Unit
                PieceType.PAWN, PieceType.ROOK, PieceType.QUEEN -> return false
                PieceType.KNIGHT, PieceType.BISHOP -> minors.add(p.type to sq)
            }
        }
        if (minors.size <= 1) return true
        if (minors.any { it.first != PieceType.BISHOP }) return false
        return minors.map { Square.isLight(it.second) }.distinct().size == 1
    }
}
