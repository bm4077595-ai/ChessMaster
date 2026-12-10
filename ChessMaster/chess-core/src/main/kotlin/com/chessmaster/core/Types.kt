package com.chessmaster.core

enum class Color {
    WHITE, BLACK;

    val opposite: Color get() = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val letter: Char, val value: Int) {
    PAWN('P', 1),
    KNIGHT('N', 3),
    BISHOP('B', 3),
    ROOK('R', 5),
    QUEEN('Q', 9),
    KING('K', 0),
}

data class Piece(val type: PieceType, val color: Color) {
    val fenChar: Char
        get() = if (color == Color.WHITE) type.letter else type.letter.lowercaseChar()

    companion object {
        fun fromFen(c: Char): Piece? {
            val type = PieceType.values().firstOrNull { it.letter == c.uppercaseChar() } ?: return null
            return Piece(type, if (c.isUpperCase()) Color.WHITE else Color.BLACK)
        }
    }
}

/** Squares are indexed 0..63: a1 = 0, b1 = 1, ... h1 = 7, a2 = 8, ... h8 = 63. */
object Square {
    fun file(sq: Int): Int = sq and 7
    fun rank(sq: Int): Int = sq shr 3
    fun of(file: Int, rank: Int): Int = rank * 8 + file
    fun inBounds(file: Int, rank: Int): Boolean = file in 0..7 && rank in 0..7
    fun isLight(sq: Int): Boolean = (file(sq) + rank(sq)) % 2 == 1
    fun name(sq: Int): String = "${'a' + file(sq)}${rank(sq) + 1}"

    fun parse(name: String): Int {
        require(name.length == 2) { "Invalid square: $name" }
        val f = name[0] - 'a'
        val r = name[1] - '1'
        require(inBounds(f, r)) { "Invalid square: $name" }
        return of(f, r)
    }
}

data class Move(val from: Int, val to: Int, val promotion: PieceType? = null) {
    /** Long algebraic (UCI) notation, e.g. "e2e4" or "e7e8q". */
    val uci: String
        get() = Square.name(from) + Square.name(to) +
            (promotion?.letter?.lowercaseChar()?.toString() ?: "")
}
