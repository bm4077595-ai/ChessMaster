package com.chessmaster.core

import kotlin.math.abs

/** Pure functions implementing the movement rules of chess. */
object Rules {
    private val KNIGHT_DELTAS = arrayOf(
        intArrayOf(1, 2), intArrayOf(2, 1), intArrayOf(2, -1), intArrayOf(1, -2),
        intArrayOf(-1, -2), intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, 2),
    )
    private val KING_DELTAS = arrayOf(
        intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(0, 1), intArrayOf(-1, 1),
        intArrayOf(-1, 0), intArrayOf(-1, -1), intArrayOf(0, -1), intArrayOf(1, -1),
    )
    private val DIAGONALS = arrayOf(
        intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1),
    )
    private val ORTHOGONALS = arrayOf(
        intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1),
    )
    private val PROMOTIONS = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)

    fun isSquareAttacked(pos: Position, sq: Int, by: Color): Boolean {
        val f = Square.file(sq)
        val r = Square.rank(sq)
        val board = pos.board

        // Pawns: a white pawn attacks diagonally upward, so it sits one rank below the target.
        val pawnRank = if (by == Color.WHITE) r - 1 else r + 1
        for (df in intArrayOf(-1, 1)) {
            val pf = f + df
            if (Square.inBounds(pf, pawnRank)) {
                val p = board[Square.of(pf, pawnRank)]
                if (p != null && p.color == by && p.type == PieceType.PAWN) return true
            }
        }
        for (d in KNIGHT_DELTAS) {
            val nf = f + d[0]
            val nr = r + d[1]
            if (Square.inBounds(nf, nr)) {
                val p = board[Square.of(nf, nr)]
                if (p != null && p.color == by && p.type == PieceType.KNIGHT) return true
            }
        }
        for (d in KING_DELTAS) {
            val nf = f + d[0]
            val nr = r + d[1]
            if (Square.inBounds(nf, nr)) {
                val p = board[Square.of(nf, nr)]
                if (p != null && p.color == by && p.type == PieceType.KING) return true
            }
        }
        if (slidingAttack(board, f, r, DIAGONALS, by, PieceType.BISHOP)) return true
        if (slidingAttack(board, f, r, ORTHOGONALS, by, PieceType.ROOK)) return true
        return false
    }

    private fun slidingAttack(
        board: List<Piece?>, f: Int, r: Int, dirs: Array<IntArray>, by: Color, slider: PieceType,
    ): Boolean {
        for (d in dirs) {
            var nf = f + d[0]
            var nr = r + d[1]
            while (Square.inBounds(nf, nr)) {
                val p = board[Square.of(nf, nr)]
                if (p != null) {
                    if (p.color == by && (p.type == slider || p.type == PieceType.QUEEN)) return true
                    break
                }
                nf += d[0]
                nr += d[1]
            }
        }
        return false
    }

    fun isInCheck(pos: Position, color: Color): Boolean {
        val king = pos.kingSquare(color)
        return king >= 0 && isSquareAttacked(pos, king, color.opposite)
    }

    fun legalMoves(pos: Position): List<Move> =
        pseudoLegalMoves(pos).filter { !isInCheck(apply(pos, it), pos.turn) }

    fun pseudoLegalMoves(pos: Position): List<Move> {
        val moves = ArrayList<Move>(64)
        val us = pos.turn
        for (sq in 0 until 64) {
            val p = pos.board[sq] ?: continue
            if (p.color != us) continue
            when (p.type) {
                PieceType.PAWN -> genPawn(pos, sq, us, moves)
                PieceType.KNIGHT -> genSteps(pos, sq, us, KNIGHT_DELTAS, moves)
                PieceType.BISHOP -> genSlides(pos, sq, us, DIAGONALS, moves)
                PieceType.ROOK -> genSlides(pos, sq, us, ORTHOGONALS, moves)
                PieceType.QUEEN -> {
                    genSlides(pos, sq, us, DIAGONALS, moves)
                    genSlides(pos, sq, us, ORTHOGONALS, moves)
                }
                PieceType.KING -> {
                    genSteps(pos, sq, us, KING_DELTAS, moves)
                    genCastling(pos, sq, us, moves)
                }
            }
        }
        return moves
    }

    private fun genSteps(pos: Position, sq: Int, us: Color, deltas: Array<IntArray>, out: MutableList<Move>) {
        val f = Square.file(sq)
        val r = Square.rank(sq)
        for (d in deltas) {
            val nf = f + d[0]
            val nr = r + d[1]
            if (!Square.inBounds(nf, nr)) continue
            val to = Square.of(nf, nr)
            val t = pos.board[to]
            if (t == null || t.color != us) out.add(Move(sq, to))
        }
    }

    private fun genSlides(pos: Position, sq: Int, us: Color, dirs: Array<IntArray>, out: MutableList<Move>) {
        val f = Square.file(sq)
        val r = Square.rank(sq)
        for (d in dirs) {
            var nf = f + d[0]
            var nr = r + d[1]
            while (Square.inBounds(nf, nr)) {
                val to = Square.of(nf, nr)
                val t = pos.board[to]
                if (t == null) {
                    out.add(Move(sq, to))
                } else {
                    if (t.color != us) out.add(Move(sq, to))
                    break
                }
                nf += d[0]
                nr += d[1]
            }
        }
    }

    private fun addPawnMove(from: Int, to: Int, promotes: Boolean, out: MutableList<Move>) {
        if (promotes) {
            for (type in PROMOTIONS) out.add(Move(from, to, type))
        } else {
            out.add(Move(from, to))
        }
    }

    private fun genPawn(pos: Position, sq: Int, us: Color, out: MutableList<Move>) {
        val dir = if (us == Color.WHITE) 1 else -1
        val startRank = if (us == Color.WHITE) 1 else 6
        val lastRank = if (us == Color.WHITE) 7 else 0
        val f = Square.file(sq)
        val r = Square.rank(sq)
        val oneR = r + dir
        if (oneR !in 0..7) return

        val one = Square.of(f, oneR)
        if (pos.board[one] == null) {
            addPawnMove(sq, one, oneR == lastRank, out)
            if (r == startRank) {
                val two = Square.of(f, r + 2 * dir)
                if (pos.board[two] == null) out.add(Move(sq, two))
            }
        }
        for (df in intArrayOf(-1, 1)) {
            val nf = f + df
            if (nf !in 0..7) continue
            val to = Square.of(nf, oneR)
            val t = pos.board[to]
            if (t != null) {
                if (t.color != us) addPawnMove(sq, to, oneR == lastRank, out)
            } else if (to == pos.enPassant) {
                val victim = pos.board[Square.of(nf, r)]
                if (victim != null && victim.type == PieceType.PAWN && victim.color != us) {
                    out.add(Move(sq, to))
                }
            }
        }
    }

    private fun hasRook(pos: Position, sq: Int, color: Color): Boolean {
        val p = pos.board[sq]
        return p != null && p.type == PieceType.ROOK && p.color == color
    }

    private fun genCastling(pos: Position, sq: Int, us: Color, out: MutableList<Move>) {
        val base = if (us == Color.WHITE) 0 else 56
        if (sq != base + 4) return
        val rights = pos.castling
        val kingSide = if (us == Color.WHITE) rights.whiteKingSide else rights.blackKingSide
        val queenSide = if (us == Color.WHITE) rights.whiteQueenSide else rights.blackQueenSide
        if (!kingSide && !queenSide) return
        val enemy = us.opposite
        if (isSquareAttacked(pos, sq, enemy)) return
        val b = pos.board

        if (kingSide && hasRook(pos, base + 7, us) &&
            b[base + 5] == null && b[base + 6] == null &&
            !isSquareAttacked(pos, base + 5, enemy) && !isSquareAttacked(pos, base + 6, enemy)
        ) {
            out.add(Move(sq, base + 6))
        }
        if (queenSide && hasRook(pos, base, us) &&
            b[base + 1] == null && b[base + 2] == null && b[base + 3] == null &&
            !isSquareAttacked(pos, base + 3, enemy) && !isSquareAttacked(pos, base + 2, enemy)
        ) {
            out.add(Move(sq, base + 2))
        }
    }

    /** The piece captured by [m], including en passant victims; null for quiet moves. */
    fun capturedPiece(pos: Position, m: Move): Piece? {
        val target = pos.board[m.to]
        if (target != null) return target
        val mover = pos.board[m.from]
        if (mover != null && mover.type == PieceType.PAWN && m.to == pos.enPassant &&
            Square.file(m.from) != Square.file(m.to)
        ) {
            return pos.board[Square.of(Square.file(m.to), Square.rank(m.from))]
        }
        return null
    }

    /** Applies a move that is assumed to be legal and returns the resulting position. */
    fun apply(pos: Position, m: Move): Position {
        val b = pos.board.toMutableList()
        val piece = b[m.from] ?: throw IllegalArgumentException("No piece on ${Square.name(m.from)}")
        val captured = capturedPiece(pos, m)
        val isEnPassant = piece.type == PieceType.PAWN && m.to == pos.enPassant &&
            Square.file(m.from) != Square.file(m.to) && pos.board[m.to] == null

        b[m.from] = null
        b[m.to] = if (m.promotion != null) Piece(m.promotion, piece.color) else piece
        if (isEnPassant) {
            b[Square.of(Square.file(m.to), Square.rank(m.from))] = null
        }
        if (piece.type == PieceType.KING && abs(Square.file(m.to) - Square.file(m.from)) == 2) {
            val base = Square.rank(m.from) * 8
            if (Square.file(m.to) == 6) {
                b[base + 5] = b[base + 7]
                b[base + 7] = null
            } else {
                b[base + 3] = b[base]
                b[base] = null
            }
        }

        var wk = pos.castling.whiteKingSide
        var wq = pos.castling.whiteQueenSide
        var bk = pos.castling.blackKingSide
        var bq = pos.castling.blackQueenSide
        if (piece.type == PieceType.KING) {
            if (piece.color == Color.WHITE) { wk = false; wq = false } else { bk = false; bq = false }
        }
        for (s in intArrayOf(m.from, m.to)) {
            when (s) {
                0 -> wq = false
                7 -> wk = false
                56 -> bq = false
                63 -> bk = false
            }
        }

        val ep = if (piece.type == PieceType.PAWN && abs(Square.rank(m.to) - Square.rank(m.from)) == 2) {
            (m.from + m.to) / 2
        } else {
            -1
        }
        val resetClock = piece.type == PieceType.PAWN || captured != null
        return Position(
            board = b,
            turn = pos.turn.opposite,
            castling = CastlingRights(wk, wq, bk, bq),
            enPassant = ep,
            halfmoveClock = if (resetClock) 0 else pos.halfmoveClock + 1,
            fullmoveNumber = if (pos.turn == Color.BLACK) pos.fullmoveNumber + 1 else pos.fullmoveNumber,
        )
    }
}
