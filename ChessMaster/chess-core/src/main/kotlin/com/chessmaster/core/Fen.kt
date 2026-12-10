package com.chessmaster.core

object Fen {
    const val START = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

    fun parse(fen: String): Position {
        val parts = fen.trim().split(Regex("\\s+"))
        require(parts.size >= 4) { "FEN needs at least 4 fields: $fen" }
        val rows = parts[0].split('/')
        require(rows.size == 8) { "FEN board needs 8 ranks: $fen" }

        val board = MutableList<Piece?>(64) { null }
        for ((i, row) in rows.withIndex()) {
            val rank = 7 - i
            var file = 0
            for (ch in row) {
                if (ch.isDigit()) {
                    file += ch.digitToInt()
                } else {
                    val piece = Piece.fromFen(ch)
                        ?: throw IllegalArgumentException("Invalid FEN piece '$ch' in $fen")
                    require(file < 8) { "Rank too long in $fen" }
                    board[Square.of(file, rank)] = piece
                    file++
                }
            }
            require(file == 8) { "Rank does not have 8 files in $fen" }
        }

        val turn = when (parts[1]) {
            "w" -> Color.WHITE
            "b" -> Color.BLACK
            else -> throw IllegalArgumentException("Invalid side to move in $fen")
        }
        val c = parts[2]
        val castling = CastlingRights('K' in c, 'Q' in c, 'k' in c, 'q' in c)
        val ep = if (parts[3] == "-") -1 else Square.parse(parts[3])
        val half = parts.getOrNull(4)?.toIntOrNull() ?: 0
        val full = parts.getOrNull(5)?.toIntOrNull() ?: 1
        return Position(board, turn, castling, ep, half, full)
    }

    fun toFen(pos: Position): String {
        val sb = StringBuilder()
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = pos.board[Square.of(file, rank)]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) { sb.append(empty); empty = 0 }
                    sb.append(p.fenChar)
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }
        sb.append(' ').append(if (pos.turn == Color.WHITE) 'w' else 'b')
        sb.append(' ').append(pos.castling.toFen())
        sb.append(' ').append(if (pos.enPassant >= 0) Square.name(pos.enPassant) else "-")
        sb.append(' ').append(pos.halfmoveClock)
        sb.append(' ').append(pos.fullmoveNumber)
        return sb.toString()
    }
}
