package com.chessmaster.core

data class CastlingRights(
    val whiteKingSide: Boolean,
    val whiteQueenSide: Boolean,
    val blackKingSide: Boolean,
    val blackQueenSide: Boolean,
) {
    fun toFen(): String {
        val s = buildString {
            if (whiteKingSide) append('K')
            if (whiteQueenSide) append('Q')
            if (blackKingSide) append('k')
            if (blackQueenSide) append('q')
        }
        return s.ifEmpty { "-" }
    }

    companion object {
        val ALL = CastlingRights(true, true, true, true)
        val NONE = CastlingRights(false, false, false, false)
    }
}

/** Immutable snapshot of a chess position. [enPassant] is the capture target square or -1. */
data class Position(
    val board: List<Piece?>,
    val turn: Color,
    val castling: CastlingRights,
    val enPassant: Int,
    val halfmoveClock: Int,
    val fullmoveNumber: Int,
) {
    init {
        require(board.size == 64) { "Board must have 64 squares" }
    }

    fun pieceAt(sq: Int): Piece? = board[sq]

    /** Square of the given side's king, or -1 if absent. */
    fun kingSquare(color: Color): Int =
        board.indexOfFirst { it != null && it.type == PieceType.KING && it.color == color }

    companion object {
        val INITIAL: Position by lazy { Fen.parse(Fen.START) }
    }
}
